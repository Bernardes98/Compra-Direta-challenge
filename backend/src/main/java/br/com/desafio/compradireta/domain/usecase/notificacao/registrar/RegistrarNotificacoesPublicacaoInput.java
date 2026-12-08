package br.com.desafio.compradireta.domain.usecase.notificacao.registrar;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RegistrarNotificacoesPublicacaoInput {

    private Long compraDiretaId;
    private List<Long> fornecedoresIds;
}
