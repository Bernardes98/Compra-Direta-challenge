package br.com.desafio.compradireta.domain.usecase.compradireta.publicar;

import java.time.LocalDateTime;
import java.util.List;

import br.com.desafio.compradireta.domain.constant.StatusCompraDireta;
import br.com.desafio.compradireta.domain.entity.entities.CompraDireta;
import br.com.desafio.compradireta.domain.exception.RecursoNaoEncontradoException;
import br.com.desafio.compradireta.domain.interfaces.dataprovider.ICompraDiretaDataProvider;
import br.com.desafio.compradireta.domain.interfaces.integration.ICompraDiretaPublicadaIntegration;
import br.com.desafio.compradireta.domain.interfaces.integration.dto.CompraDiretaPublicadaEvento;
import br.com.desafio.compradireta.domain.usecase.compradireta.dto.CompraDiretaResumoOutput;
import br.com.desafio.compradireta.domain.usecase.compradireta.dto.CompraDiretaResumoOutputConverter;
import br.com.desafio.compradireta.domain.validation.Validator;
import lombok.Builder;

@Builder
public class PublicarCompraDiretaUseCase {

    private final ICompraDiretaDataProvider compraDiretaDataProvider;
    private final ICompraDiretaPublicadaIntegration compraDiretaPublicadaIntegration;

    public CompraDiretaResumoOutput executar(Long id) {
        CompraDireta compraDireta = compraDiretaDataProvider.buscarPorId(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Compra direta não encontrada"));

        Validator.isTrue(compraDireta.getStatus() == StatusCompraDireta.RASCUNHO,
                "Somente compras diretas em RASCUNHO podem ser publicadas");

        compraDireta.setStatus(StatusCompraDireta.PUBLICADA);
        CompraDireta compraDiretaSalva = compraDiretaDataProvider.salvar(compraDireta);

        compraDiretaPublicadaIntegration.notificarPublicacao(criarEvento(compraDiretaSalva));

        return CompraDiretaResumoOutputConverter.converter(compraDiretaSalva);
    }

    private CompraDiretaPublicadaEvento criarEvento(CompraDireta compraDireta) {
        List<Long> fornecedoresConvidadosIds = compraDireta.getFornecedoresConvidados().stream()
                .map(convite -> convite.getFornecedor().getId())
                .toList();

        return CompraDiretaPublicadaEvento.builder()
                .compraDiretaId(compraDireta.getId())
                .numero(compraDireta.getNumero())
                .fornecedoresConvidadosIds(fornecedoresConvidadosIds)
                .dataPublicacao(LocalDateTime.now())
                .build();
    }
}
