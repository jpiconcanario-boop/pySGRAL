package negocio;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class MoraDiariaLinealStrategy implements CalculoMoraStrategy {

    @Override
    public BigDecimal calcular(long diasRetraso, BigDecimal tarifaDiaria) {
        if (diasRetraso <= 0 || tarifaDiaria == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return tarifaDiaria.multiply(BigDecimal.valueOf(diasRetraso))
                .setScale(2, RoundingMode.HALF_UP);
    }
}
