package mx.zonad.deportes.estadistica;

import mx.zonad.deportes.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DeporteStrategyFactory {
    private final List<DeporteStrategy> strategies;
    public DeporteStrategyFactory(List<DeporteStrategy> strategies) { this.strategies = strategies; }
    public DeporteStrategy get(String codigo) {
        return strategies.stream().filter(s -> s.codigo().equalsIgnoreCase(codigo)).findFirst()
                .orElseThrow(() -> new BusinessException("DEPORTE_NO_SOPORTADO",
                        "El deporte no tiene una estrategia estadística", HttpStatus.UNPROCESSABLE_ENTITY));
    }
}
