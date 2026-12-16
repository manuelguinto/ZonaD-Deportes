package mx.zonad.deportes.common;

import java.time.Instant;
import java.util.Map;

public record Anuncio(String id, String titulo, String mensaje, String fechaPublicacion) {
    public static Anuncio from(Map<String, Object> row) {
        return new Anuncio((String) row.get("id"), (String) row.get("titulo"),
                (String) row.get("mensaje"), (String) row.get("fechaPublicacion"));
    }

    public Instant fecha() {
        return Instant.parse(fechaPublicacion);
    }
}
