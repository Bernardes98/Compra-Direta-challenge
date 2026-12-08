package br.com.desafio.compradireta.domain.usecase.extended.compradireta.apurarvencedor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

import br.com.desafio.compradireta.domain.entity.entities.Proposta;
import br.com.desafio.compradireta.domain.validation.Validator;

/**
 * Base para os critérios em que há disputa: todas as propostas são comparadas por um valor e vence a melhor.
 * Em caso de empate, vence a proposta enviada primeiro.
 */
public abstract class ApuracaoPorComparacaoStrategy implements IApuracaoVencedorStrategy {

    @Override
    public Proposta apurar(List<Proposta> propostas) {
        Validator.isTrue(propostas != null && !propostas.isEmpty(),
                "Não é possível apurar o vencedor sem propostas registradas");
        propostas.forEach(proposta -> Validator.notNull(valorComparado().apply(proposta),
                "A proposta do fornecedor " + proposta.getFornecedor().getRazaoSocial()
                        + " não possui " + descricaoValorComparado()));

        return propostas.stream()
                .min(comparador())
                .orElseThrow();
    }

    private Comparator<Proposta> comparador() {
        Comparator<Proposta> porValor = Comparator.comparing(valorComparado());
        if (!menorValorVence()) {
            porValor = porValor.reversed();
        }
        return porValor.thenComparing(Proposta::getDataEnvio, Comparator.nullsLast(Comparator.<LocalDateTime>naturalOrder()));
    }

    protected abstract Function<Proposta, BigDecimal> valorComparado();

    protected abstract boolean menorValorVence();

    protected abstract String descricaoValorComparado();
}
