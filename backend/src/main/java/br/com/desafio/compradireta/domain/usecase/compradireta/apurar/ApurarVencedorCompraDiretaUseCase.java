package br.com.desafio.compradireta.domain.usecase.compradireta.apurar;

import java.time.LocalDateTime;
import java.util.List;

import br.com.desafio.compradireta.domain.constant.StatusCompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.CompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import br.com.desafio.compradireta.domain.exception.RecursoNaoEncontradoException;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.ICompraDiretaDataProvider;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.IPropostaDataProvider;
import br.com.desafio.compradireta.domain.usecase.compradireta.dto.CompraDiretaResumoOutput;
import br.com.desafio.compradireta.domain.usecase.compradireta.dto.CompraDiretaResumoOutputConverter;
import br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor.ApuracaoVencedorStrategyResolver;
import br.com.desafio.compradireta.domain.validation.Validator;
import lombok.Builder;

@Builder
public class ApurarVencedorCompraDiretaUseCase {

    private final ICompraDiretaDataProvider compraDiretaDataProvider;
    private final IPropostaDataProvider propostaDataProvider;
    private final ApuracaoVencedorStrategyResolver apuracaoVencedorStrategyResolver;

    public CompraDiretaResumoOutput executar(Long id) {
        CompraDireta compraDireta = compraDiretaDataProvider.buscarPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Compra direta não encontrada"));

        Validator.isTrue(compraDireta.getStatus() == StatusCompraDireta.PUBLICADA
                        || compraDireta.getStatus() == StatusCompraDireta.EM_JULGAMENTO,
                "Somente compras diretas publicadas podem ter o vencedor apurado");

        List<Proposta> propostas = propostaDataProvider.listarPorCompraDireta(id);
        Validator.isTrue(!propostas.isEmpty(), "Não é possível apurar o vencedor sem propostas registradas");

        Proposta propostaVencedora = apuracaoVencedorStrategyResolver
                .resolver(compraDireta.getCriterioJulgamento())
                .apurar(propostas);

        compraDireta.setFornecedorVencedor(propostaVencedora.getFornecedor());
        compraDireta.setDataHomologacao(LocalDateTime.now());
        compraDireta.setStatus(StatusCompraDireta.HOMOLOGADA);
        CompraDireta compraDiretaSalva = compraDiretaDataProvider.salvar(compraDireta);

        return CompraDiretaResumoOutputConverter.converter(compraDiretaSalva);
    }
}
