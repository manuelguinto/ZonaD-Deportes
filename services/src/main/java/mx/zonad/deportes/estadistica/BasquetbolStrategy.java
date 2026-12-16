package mx.zonad.deportes.estadistica;

import org.springframework.stereotype.Component;
import java.util.Map;

@Component
public class BasquetbolStrategy implements DeporteStrategy {
    @Override public String codigo() { return "BASQUETBOL"; }
    @Override public String unidad() { return "puntos"; }
    @Override public int victoria() { return 2; }
    @Override public int empate() { return 0; }
    @Override public int derrota() { return 1; }
    @Override public int valor(String tipo) {
        return switch (tipo) {
            case "TIRO_LIBRE" -> 1;
            case "DOBLE" -> 2;
            case "TRIPLE" -> 3;
            default -> -1;
        };
    }
    @Override public Map<String, Object> nuevaFila() {
        var fila = DeporteStrategy.super.nuevaFila();
        fila.put("canastasFavor", 0);
        fila.put("canastasContra", 0);
        fila.put("diferenciaCanastas", 0);
        return fila;
    }
}
