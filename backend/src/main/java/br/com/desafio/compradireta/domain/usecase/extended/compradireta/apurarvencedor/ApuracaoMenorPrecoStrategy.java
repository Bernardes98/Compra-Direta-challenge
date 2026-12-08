package br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor;

import java.math.BigDecimal;
import java.util.function.Function;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import lombok.Builder;

@Builder
public class ApuracaoMenorPrecoStrategy extends ApuracaoPorComparacaoStrategy {

    @Override
    public CriterioJulgamento getCriterioJulgamento() {
        return CriterioJulgamento.MENOR_PRECO;
    }

    @Override
    protected Function<Proposta, BigDecimal> valorComparado() {
        return Proposta::getValorProposto;
    }

    @Override
    protected boolean menorValorVence() {
        return true;
    }

    @Override
    protected String descricaoValorComparado() {
        return "valor proposto";
    }
}
