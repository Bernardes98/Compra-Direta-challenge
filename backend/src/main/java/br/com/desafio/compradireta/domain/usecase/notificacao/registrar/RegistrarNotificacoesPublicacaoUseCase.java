package br.com.desafio.compradireta.domain.usecase.notificacao.registrar;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import br.com.desafio.compradireta.domain.constant.StatusNotificacao;
import br.com.desafio.compradireta.domain.entity.entities.CompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.Fornecedor;
import br.com.desafio.compradireta.domain.entity.entities.NotificacaoFornecedor;
import br.com.desafio.compradireta.domain.exception.RecursoNaoEncontradoException;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.ICompraDiretaDataProvider;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.INotificacaoFornecedorDataProvider;
import br.com.desafio.compradireta.domain.validation.Validator;
import lombok.Builder;

/**
 * Registra a notificação de publicação para cada fornecedor convidado. É idempotente: reprocessar o mesmo
 * evento não cria notificações duplicadas, pois cada par compra/fornecedor só é gravado uma vez.
 */
@Builder
public class RegistrarNotificacoesPublicacaoUseCase {

    private final ICompraDiretaDataProvider compraDiretaDataProvider;
    private final INotificacaoFornecedorDataProvider notificacaoFornecedorDataProvider;

    /**
     * @return quantidade de notificações efetivamente criadas nesta execução
     */
    public int executar(RegistrarNotificacoesPublicacaoInput input) {
        Validator.notNull(input.getCompraDiretaId(), "O identificador da compra direta é obrigatório");
        Validator.isTrue(input.getFornecedoresIds() != null && !input.getFornecedoresIds().isEmpty(),
                "A publicação deve ter ao menos um fornecedor a ser notificado");

        CompraDireta compraDireta = compraDiretaDataProvider.buscarPorId(input.getCompraDiretaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Compra direta não encontrada"));

        Map<Long, Fornecedor> convidadosPorId = compraDireta.getFornecedoresConvidados().stream()
                .map(convite -> convite.getFornecedor())
                .collect(Collectors.toMap(Fornecedor::getId, Function.identity(), (primeiro, segundo) -> primeiro));

        List<Long> fornecedoresIds = input.getFornecedoresIds().stream().distinct().toList();
        fornecedoresIds.forEach(fornecedorId -> Validator.isTrue(convidadosPorId.containsKey(fornecedorId),
                "O fornecedor " + fornecedorId + " não foi convidado para esta compra direta"));

        int notificacoesCriadas = 0;
        for (Long fornecedorId : fornecedoresIds) {
            if (notificacaoFornecedorDataProvider.existePorCompraDiretaEFornecedor(compraDireta.getId(), fornecedorId)) {
                continue;
            }
            notificacaoFornecedorDataProvider.salvar(NotificacaoFornecedor.builder()
                    .compraDireta(compraDireta)
                    .fornecedor(convidadosPorId.get(fornecedorId))
                    .dataEnvio(LocalDateTime.now())
                    .status(StatusNotificacao.ENVIADA)
                    .build());
            notificacoesCriadas++;
        }
        return notificacoesCriadas;
    }
}
