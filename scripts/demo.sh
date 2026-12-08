#!/usr/bin/env bash
#
# Prepara a demonstração das duas features: cria três compras diretas (uma por critério de julgamento),
# publica cada uma (disparando a notificação via RabbitMQ) e registra as propostas dos fornecedores.
#
# Ao final as compras ficam PUBLICADAS e prontas para o "Apurar Vencedor" na tela de detalhe.
# Use --apurar para também apurar o vencedor de todas pelo script.
#
# Pré-requisitos: backend rodando (padrão http://localhost:8080/api) e curl instalado.
# Usa os fornecedores da carga inicial (ids 1 a 8).

set -euo pipefail

API_URL="${API_URL:-http://localhost:8080/api}"
APURAR=false
[[ "${1:-}" == "--apurar" ]] && APURAR=true

hoje() { date +%F; }
daqui_a_dias() { date -v+"$1"d +%F 2>/dev/null || date -d "+$1 days" +%F; }

post() {
  local caminho="$1" corpo="${2:-}"
  local resposta status
  resposta=$(curl -sS -w $'\n%{http_code}' -X POST "$API_URL$caminho" -H 'Content-Type: application/json' \
    ${corpo:+-d "$corpo"})
  status=$(tail -n1 <<<"$resposta")
  resposta=$(sed '$d' <<<"$resposta")
  if [[ "$status" -ge 400 ]]; then
    echo "Erro $status em POST $caminho: $resposta" >&2
    exit 1
  fi
  echo "$resposta"
}

extrair_id() { sed -E 's/^\{"id":([0-9]+).*/\1/'; }

criar_compra() {
  local objeto="$1" modalidade="$2" criterio="$3" fornecedores="$4" valor_unitario="$5"
  post "/compras-diretas" "{
    \"objeto\": \"$objeto\",
    \"justificativa\": \"Demonstração do critério $criterio\",
    \"modalidade\": \"$modalidade\",
    \"criterioJulgamento\": \"$criterio\",
    \"unidadeCompradoraId\": 1,
    \"categoriaCompraId\": 3,
    \"dataAbertura\": \"$(hoje)\",
    \"dataLimitePropostas\": \"$(daqui_a_dias 30)\",
    \"itens\": [{
      \"descricao\": \"$objeto\",
      \"unidadeMedida\": \"UN\",
      \"quantidade\": 10,
      \"valorUnitarioEstimado\": $valor_unitario
    }],
    \"fornecedoresConvidadosIds\": [$fornecedores]
  }" | extrair_id
}

proposta() {
  local compra_id="$1" fornecedor_id="$2" valor="$3" desconto="$4" prazo="$5"
  post "/compras-diretas/$compra_id/propostas" "{
    \"fornecedorId\": $fornecedor_id,
    \"valorProposto\": $valor,
    \"percentualDesconto\": $desconto,
    \"prazoEntregaDias\": $prazo
  }" > /dev/null
}

echo "==> MENOR_PRECO (dispensa, 3 fornecedores)"
menor_preco=$(criar_compra "Notebooks para laboratório" DISPENSA_DE_LICITACAO MENOR_PRECO "1, 2, 3" 4500)
post "/compras-diretas/$menor_preco/publicar" > /dev/null
proposta "$menor_preco" 1 44000.00 null 15
proposta "$menor_preco" 2 41990.50 null 20   # vencedor esperado: Beta
proposta "$menor_preco" 3 43200.00 null 10
echo "    compra $menor_preco publicada com 3 propostas"

echo "==> MAIOR_DESCONTO (dispensa, 3 fornecedores)"
maior_desconto=$(criar_compra "Manutenção de impressoras" DISPENSA_DE_LICITACAO MAIOR_DESCONTO "4, 5, 6" 800)
post "/compras-diretas/$maior_desconto/publicar" > /dev/null
proposta "$maior_desconto" 4 null 8.00 30
proposta "$maior_desconto" 5 null 12.50 30   # vencedor esperado: Maria Oliveira
proposta "$maior_desconto" 6 null 10.00 30
echo "    compra $maior_desconto publicada com 3 propostas"

echo "==> NAO_SE_APLICA (inexigibilidade, fornecedor exclusivo)"
inexigibilidade=$(criar_compra "Licença de software exclusivo" INEXIGIBILIDADE NAO_SE_APLICA "7" 12000)
post "/compras-diretas/$inexigibilidade/publicar" > /dev/null
proposta "$inexigibilidade" 7 null null 45   # vencedor esperado: Ana Costa (única proposta)
echo "    compra $inexigibilidade publicada com 1 proposta"

sleep 2
echo
echo "==> Notificações registradas pelo consumidor RabbitMQ"
for id in "$menor_preco" "$maior_desconto" "$inexigibilidade"; do
  total=$(curl -sS "$API_URL/compras-diretas/$id/notificacoes" | grep -o '"fornecedorId"' | wc -l | tr -d ' ')
  echo "    compra $id: $total notificação(ões)"
done

if [[ "$APURAR" == true ]]; then
  echo
  echo "==> Apurando vencedores"
  for id in "$menor_preco" "$maior_desconto" "$inexigibilidade"; do
    post "/compras-diretas/$id/apurar-vencedor" > /dev/null
    vencedor=$(curl -sS "$API_URL/compras-diretas/$id" | sed -E 's/.*"fornecedorVencedor":\{[^}]*"razaoSocial":"([^"]*)".*/\1/')
    echo "    compra $id: HOMOLOGADA, vencedor $vencedor"
  done
fi

echo
echo "Pronto. Compras criadas: $menor_preco (MENOR_PRECO), $maior_desconto (MAIOR_DESCONTO), $inexigibilidade (NAO_SE_APLICA)."
