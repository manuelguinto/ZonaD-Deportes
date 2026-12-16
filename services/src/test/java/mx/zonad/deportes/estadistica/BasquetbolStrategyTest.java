package mx.zonad.deportes.estadistica;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class BasquetbolStrategyTest {
    @Test
    void calculatesBasketballTableAndIgnoresUnconfirmed() {
        Map<String, Object> victoria = Map.of("resultadoConfirmado", true, "marcadorLocal", 82, "marcadorVisitante", 77);
        Map<String, Object> derrota = Map.of("resultadoConfirmado", true, "marcadorLocal", 65, "marcadorVisitante", 70);
        Map<String, Object> cancelado = Map.of("resultadoConfirmado", true, "estadoPartido", "CANCELADO", "marcadorLocal", 100, "marcadorVisitante", 0);
        Map<String,Object> result = new BasquetbolStrategy().recalcularClasificacion(List.of(victoria, derrota, cancelado));
        assertEquals(2, result.get("partidosJugados"));
        assertEquals(1, result.get("partidosGanados"));
        assertEquals(1, result.get("partidosPerdidos"));
        assertEquals(147, result.get("puntosFavor"));
        assertEquals(147, result.get("puntosContra"));
        assertEquals(3, result.get("puntosClasificacion"));
    }
}
