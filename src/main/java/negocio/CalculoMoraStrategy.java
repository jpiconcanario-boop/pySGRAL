package negocio;

import java.math.BigDecimal;

public interface CalculoMoraStrategy {

    BigDecimal calcular(long diasRetraso, BigDecimal tarifaDiaria);
}
