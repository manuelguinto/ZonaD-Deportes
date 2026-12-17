package mx.zonad.deportes.estadistica;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public interface DeporteStrategy {
    String codigo();
    int victoria();
    int empate();

    default boolean admiteEmpate(Map<String, Object> division) {
        // Las categorías de básquetbol anteriores se crearon con permiteEmpate=false.
        return "BASQUETBOL".equals(codigo()) || !Boolean.FALSE.equals(division.get("permiteEmpate"));
    }
    int derrota();
    String unidad();
    int valor(String tipo);

    /** Vista local para clientes del calculo individual. La tabla completa procesa ambos lados. */
    default Map<String, Object> recalcularClasificacion(List<Map<String, Object>> partidos) {
        var fila = nuevaFila();
        for (var partido : partidos) {
            if (!Boolean.TRUE.equals(partido.get("resultadoConfirmado"))
                    || !Boolean.TRUE.equals(partido.getOrDefault("activo", true))
                    || !"FINALIZADO".equals(partido.getOrDefault("estadoPartido", "FINALIZADO"))
                    || !TablaPosicionesService.faseRegular(partido)
                    || partido.get("marcadorLocal") == null || partido.get("marcadorVisitante") == null) continue;
            int a = entero(partido.get("marcadorLocal"));
            int b = entero(partido.get("marcadorVisitante"));
            acumular(fila, a, b, Map.of());
        }
        return fila;
    }

    default Map<String, Object> nuevaFila() {
        Map<String, Object> fila = new LinkedHashMap<>();
        for (String campo : List.of("partidosJugados", "partidosGanados", "partidosEmpatados",
                "partidosPerdidos", "puntosClasificacion", unidad() + "Favor", unidad() + "Contra", diferencia()))
            fila.put(campo, 0);
        return fila;
    }

    default String diferencia() {
        return "diferencia" + Character.toUpperCase(unidad().charAt(0)) + unidad().substring(1);
    }

    default void acumular(Map<String, Object> fila, int favor, int contra, Map<String, Object> division) {
        sumar(fila, "partidosJugados", 1);
        sumar(fila, unidad() + "Favor", favor);
        sumar(fila, unidad() + "Contra", contra);
        sumar(fila, diferencia(), favor - contra);
        String resultado = favor > contra ? "Victoria" : favor == contra ? "Empate" : "Derrota";
        int defecto = favor > contra ? victoria() : favor == contra ? empate() : derrota();
        sumar(fila, favor > contra ? "partidosGanados" : favor == contra ? "partidosEmpatados" : "partidosPerdidos", 1);
        sumar(fila, "puntosClasificacion", entero(division.getOrDefault("puntos" + resultado, defecto)));
    }

    static int entero(Object valor) {
        if (valor instanceof Number n && n.doubleValue() == n.intValue() && n.intValue() >= 0) return n.intValue();
        throw new IllegalArgumentException("Se requiere un entero no negativo");
    }

    static void sumar(Map<String, Object> fila, String campo, int cantidad) {
        fila.put(campo, Math.addExact((int) fila.getOrDefault(campo, 0), cantidad));
    }
}
