package br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor;

import java.util.List;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import br.com.desafio.compradireta.domain.validation.Validator;
import lombok.Builder;

/**
 * Inexigibilidade: não há disputa. A regra é validar a exclusividade (exatamente uma proposta), e essa proposta
 * é a vencedora.
 */
@Builder
public class ApuracaoNaoSeAplicaStrategy implements IApuracaoVencedorStrategy {

    private static final int QUANTIDADE_PROPOSTAS_INEXIGIBILIDADE = 1;

    @Override
    public CriterioJulgamento getCriterioJulgamento() {
        return CriterioJulgamento.NAO_SE_APLICA;
    }

    @Override
    public Proposta apurar(List<Proposta> propostas) {
        Validator.isTrue(propostas != null && propostas.size() == QUANTIDADE_PROPOSTAS_INEXIGIBILIDADE,
                "Para o critério NAO_SE_APLICA (inexigibilidade) deve existir exatamente "
                        + QUANTIDADE_PROPOSTAS_INEXIGIBILIDADE + " proposta");
        return propostas.get(0);
    }
}
