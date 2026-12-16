package mx.zonad.deportes.estadistica;

import org.springframework.stereotype.Component;
import java.util.Map;

@Component
public class FutbolStrategy implements DeporteStrategy {
    @Override public String codigo() { return "FUTBOL"; }
    @Override public String unidad() { return "goles"; }
    @Override public int victoria() { return 3; }
    @Override public int empate() { return 1; }
    @Override public int derrota() { return 0; }
    @Override public int valor(String tipo) {
        return switch (tipo) {
            case "GOL", "GOL_PENAL", "AUTOGOL" -> 1;
            case "PENAL_DESEMPATE" -> 0;
            default -> -1;
        };
    }
}
