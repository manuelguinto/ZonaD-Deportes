package mx.zonad.deportes.estadistica;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class FutbolStrategyTest {
    @Test
    void calculatesFutbolTable() {
        Map<String, Object> victoria = Map.of("resultadoConfirmado", true, "marcadorLocal", 3, "marcadorVisitante", 1);
        Map<String, Object> empate = Map.of("resultadoConfirmado", true, "marcadorLocal", 2, "marcadorVisitante", 2);
        Map<String, Object> programado = Map.of("resultadoConfirmado", false, "marcadorLocal", 9, "marcadorVisitante", 0);
        Map<String, Object> result = new FutbolStrategy().recalcularClasificacion(List.of(victoria, empate, programado));
        assertEquals(2, result.get("partidosJugados"));
        assertEquals(1, result.get("partidosGanados"));
        assertEquals(1, result.get("partidosEmpatados"));
        assertEquals(5, result.get("golesFavor"));
        assertEquals(3, result.get("golesContra"));
        assertEquals(4, result.get("puntosClasificacion"));
    }
}
