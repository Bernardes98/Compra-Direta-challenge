package br.com.desafio.compradireta.domain.interfaces.integration.dto;

import java.time.LocalDateTime;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class CompraDiretaPublicadaEvento {

    private Long compraDiretaId;
    private String numero;
    private List<Long> fornecedoresConvidadosIds;
    private LocalDateTime dataPublicacao;
}
