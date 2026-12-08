package br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor;

import java.math.BigDecimal;
import java.util.function.Function;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import lombok.Builder;

@Builder
public class ApuracaoMaiorDescontoStrategy extends ApuracaoPorComparacaoStrategy {

    @Override
    public CriterioJulgamento getCriterioJulgamento() {
        return CriterioJulgamento.MAIOR_DESCONTO;
    }

    @Override
    protected Function<Proposta, BigDecimal> valorComparado() {
        return Proposta::getPercentualDesconto;
    }

    @Override
    protected boolean menorValorVence() {
        return false;
    }

    @Override
    protected String descricaoValorComparado() {
        return "percentual de desconto";
    }
}
