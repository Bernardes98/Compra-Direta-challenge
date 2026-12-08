# Compra Direta

Sistema de cadastro de compras públicas por dispensa ou inexigibilidade de licitação (Java 17 + Spring Boot 3,
Vue 2 + Vuetify, PostgreSQL e RabbitMQ).

O enunciado do desafio está em [`DESAFIO.md`](./DESAFIO.md) e as instruções originais da base em
[`GUIDELINE.md`](./GUIDELINE.md). Este documento resume como rodar o projeto, como demonstrar as features e as
decisões de design.

## Como rodar

```bash
# 1. Infraestrutura (PostgreSQL + RabbitMQ)
docker compose up -d

# 2. Backend (http://localhost:8080, Swagger em /swagger-ui.html)
cd backend
mvn spring-boot:run

# 3. Frontend (http://localhost:8081)
cd frontend
npm install
npm run serve
```

Testes unitários: `cd backend && mvn test`.

Painel do RabbitMQ: http://localhost:15672 (guest/guest). Ao subir o backend são criadas a exchange
`compra-direta.events`, a fila `compra-direta.publicada.notificar-fornecedores` e a DLQ
`compra-direta.publicada.notificar-fornecedores.dlq`.

## Roteiro de demonstração

Com o backend no ar:

```bash
./scripts/demo.sh            # cria, publica e registra propostas nas 3 compras
./scripts/demo.sh --apurar   # idem, e já apura o vencedor de cada uma
```

O script cria uma compra para cada critério de julgamento:

| Compra | Modalidade | Critério | Propostas | Vencedor esperado |
|---|---|---|---|---|
| Notebooks para laboratório | Dispensa | `MENOR_PRECO` | Alpha R$ 44.000,00 · Beta R$ 41.990,50 · Gamma R$ 43.200,00 | Beta |
| Manutenção de impressoras | Dispensa | `MAIOR_DESCONTO` | João 8% · Maria 12,5% · Pedro 10% | Maria Oliveira |
| Licença de software exclusivo | Inexigibilidade | `NAO_SE_APLICA` | Ana Costa (única) | Ana Costa |

Sem `--apurar`, as três ficam `PUBLICADA` e a apuração pode ser feita ao vivo pelo botão **Apurar Vencedor** na tela
de detalhe. As notificações de cada compra aparecem em `GET /api/compras-diretas/{id}/notificacoes`.

## Feature 1 · Notificação da publicação via RabbitMQ

```
PublicarCompraDiretaUseCase
  └─ ICompraDiretaPublicadaIntegration (porta do domínio)
       └─ CompraDiretaPublicadaRabbitIntegrationImpl ──► compra-direta.events (topic)
                                                             │ routing key compra-direta.publicada
                                                             ▼
                                         compra-direta.publicada.notificar-fornecedores
                                                             │
                              CompraDiretaPublicadaListener ◄┘   (falha definitiva ──► DLX ──► DLQ)
                                └─ RegistrarNotificacoesPublicacaoUseCase
                                     └─ INotificacaoFornecedorDataProvider
```

- **Porta no domínio.** O use case de publicação depende só de `ICompraDiretaPublicadaIntegration`
  (`domain/interfaces/integration`), no mesmo padrão dos data providers. O domínio emite um
  `CompraDiretaPublicadaEvento` e não conhece RabbitMQ.
- **Contrato de mensagem separado do domínio.** O adapter converte o evento em `CompraDiretaPublicadaMessage`
  (JSON). Assim, mudar o formato no broker não afeta o domínio. A mensagem é persistente e leva um `messageId`
  determinístico (`compra-direta-publicada-{id}`), o que facilita o rastreio no painel.
- **Consumo como use case.** O listener (`adapter/entrypoint/listener`) só traduz a mensagem e delega para
  `RegistrarNotificacoesPublicacaoUseCase`. A regra de negócio fica testável sem infraestrutura.
- **Idempotência em duas camadas.**
  1. O use case verifica `existePorCompraDiretaEFornecedor` antes de gravar e ignora IDs repetidos na mensagem.
  2. A migration `changelog-003` cria uma unique constraint em `(compra_direta_id, fornecedor_id)`. Ela cobre
     entregas concorrentes da mesma mensagem: se duas gravações correrem juntas, uma falha, a mensagem é
     retentada e na nova tentativa a notificação já existe.
- **Erro e reprocessamento.** Um container factory próprio (`RabbitMQConfig`) aplica retry com backoff
  exponencial (3 tentativas, 1 s → 2 s, configurável em `app.rabbitmq.retry`). Erros de negócio
  (`NegocioException`, `RecursoNaoEncontradoException`) e mensagens que não deserializam não são retentados,
  porque repetir não muda o resultado. Esgotadas as tentativas, a mensagem é rejeitada sem requeue e cai na DLQ
  via dead-letter exchange. Lá ela pode ser inspecionada e reenviada para a fila principal (ex.: *Move
  messages* no painel), o que é seguro por causa da idempotência.
- **Configuração externalizada.** Os nomes da topologia ficam em `application.yml` (`app.rabbitmq.*`) e são
  lidos por `RabbitMQProperties`.
- **Injeção via factories.** O produtor é montado em `IntegrationFactory`, o listener em `ListenerFactory` e o novo
  use case em `DominioUseCaseFactory`. Nenhuma classe de domínio tem anotação de framework.

## Feature 2 · Apuração do vencedor com Strategy

```
IApuracaoVencedorStrategy
  ├─ ApuracaoPorComparacaoStrategy (abstrata: "escolhe a melhor proposta")
  │    ├─ ApuracaoMenorPrecoStrategy      menor valorProposto
  │    └─ ApuracaoMaiorDescontoStrategy   maior percentualDesconto
  └─ ApuracaoNaoSeAplicaStrategy          valida exclusividade (exatamente 1 proposta)

ApuracaoVencedorStrategyResolver: Map<CriterioJulgamento, IApuracaoVencedorStrategy>
```

- **Uma interface para as duas naturezas.** A estratégia recebe a lista completa de propostas e devolve a
  vencedora. Para os critérios competitivos isso significa comparar. Para `NAO_SE_APLICA` significa validar que
  existe exatamente uma proposta. Nenhuma estratégia precisa de um método que não usa.
- **Template para os critérios competitivos.** `ApuracaoPorComparacaoStrategy` concentra o que é comum: validar
  que toda proposta tem o valor exigido e desempatar pela proposta enviada primeiro. As subclasses dizem só qual
  campo comparar e se vence o menor ou o maior.
- **Resolução polimórfica, sem `if`/`switch`.** Cada estratégia declara o critério que atende
  (`getCriterioJulgamento()`). O resolver indexa as estratégias num `EnumMap`. Se um critério não tiver estratégia,
  ou tiver duas, o erro aparece na subida da aplicação, e não durante a apuração.
- **Aberto para extensão.** As estratégias são beans em `ApuracaoVencedorStrategyFactory`, e o resolver recebe
  `List<IApuracaoVencedorStrategy>` do contexto. Para um quarto critério basta criar a implementação e declarar o
  bean. Nem o use case nem o resolver mudam.
- **Localização.** As estratégias ficam em `domain/usecase/extended/compradireta/apurarvencedor`, junto das outras
  regras de domínio reutilizáveis e sem efeito colateral.
- O use case passou a homologar a compra: define `fornecedorVencedor`, `dataHomologacao` e o status `HOMOLOGADA`.

## Testes

Novos testes unitários (JUnit 5 + Mockito, AAA, `deve...Quando...Test`):

- `ApuracaoMenorPrecoStrategyTest`, `ApuracaoMaiorDescontoStrategyTest`, `ApuracaoNaoSeAplicaStrategyTest`,
  `ApuracaoVencedorStrategyResolverTest`, `ApurarVencedorCompraDiretaUseCaseTest`
- `PublicarCompraDiretaUseCaseTest` (atualizado: verifica o evento enviado e que nada é enviado em caso de erro)
- `RegistrarNotificacoesPublicacaoUseCaseTest` (inclusive reprocessamento sem duplicar)
- `CompraDiretaPublicadaRabbitIntegrationImplTest`, `CompraDiretaPublicadaListenerTest`

## Oportunidades de melhoria

- **Atomicidade entre publicar e notificar.** Hoje a compra é salva e depois a mensagem é enviada. Se o broker
  estiver fora no meio do caminho, a compra fica `PUBLICADA` sem notificação. A solução robusta é um
  *transactional outbox*: gravar o evento na mesma transação da compra e um relay publicar no RabbitMQ.
  *Publisher confirms* ajudariam a detectar a falha, mas não a resolver.
- **Status `FALHA` da notificação.** O enum `StatusNotificacao` já prevê `FALHA`. Um consumidor da DLQ poderia
  registrar esse status para os fornecedores afetados, deixando a falha visível na própria API.
- **Envio real.** O consumidor registra a notificação. O disparo de e-mail para `fornecedor.email` caberia numa
  nova porta (`INotificadorFornecedorIntegration`) chamada pelo mesmo use case.
- **Critério de desempate.** O desempate atual é cronológico. A Lei 14.133/2021 (art. 60) prevê critérios
  próprios, que poderiam virar uma estratégia de desempate injetável.
- **Prazo de propostas na apuração.** A apuração não verifica se `dataLimitePropostas` já passou. Pode fazer
  sentido bloquear a apuração antes do fim do prazo.
- **Transações.** Os use cases dependem de cada `save` do repositório. Uma fronteira transacional explícita
  (ex.: decorator na camada de aplicação) deixaria operações com várias gravações atômicas.
- **Teste de integração.** Um teste com Testcontainers (PostgreSQL + RabbitMQ) cobriria a topologia, o retry e a
  DLQ ponta a ponta.
