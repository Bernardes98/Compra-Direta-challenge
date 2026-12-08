package br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor;

import java.util.List;

import br.com.desafio.compradireta.domain.constant.CriterioJulgamento;
import br.com.desafio.compradireta.domain.entity.entities.Proposta;

/**
 * Estratégia de apuração do vencedor de uma compra direta.
 * <p>
 * Cada implementação é responsável por um único {@link CriterioJulgamento} e recebe o conjunto completo de
 * propostas, o que permite tanto regras comparativas (escolher a melhor entre várias) quanto regras de
 * validação (ex.: inexigibilidade, em que deve existir exatamente uma proposta).
 */
public interface IApuracaoVencedorStrategy {

    CriterioJulgamento getCriterioJulgamento();

    Proposta apurar(List<Proposta> propostas);
}
