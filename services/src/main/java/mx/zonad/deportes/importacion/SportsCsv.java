package mx.zonad.deportes.importacion;

import mx.zonad.deportes.exception.BusinessException;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.springframework.http.HttpStatus;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class SportsCsv {
    static final int MAX_BYTES = 10 * 1024 * 1024;
    private static final String COMMON = "torneo,deporte,categoria,local,visitante,fecha,hora,";
    record Row(int line, List<String> values) {
        String get(int index) {
            check(index < values.size() && !values.get(index).isEmpty(), "Falta un campo obligatorio.");
            return values.get(index);
        }
        int number(int index, String name, int min) {
            String value = get(index);
            check(value.matches("[0-9]{1,6}") && Integer.parseInt(value) >= min,
                    name + " debe ser un entero de " + min + " a 999999.");
            return Integer.parseInt(value);
        }
    }

    static List<Row> read(InputStream stream, boolean scores) {
        return read(stream,scores?"resultados":"anotadores");
    }
    static List<Row> read(InputStream stream,String type){
        var header=List.of((COMMON+switch(type){
            case "resultados" -> "marcadorLocal,marcadorVisitante";
            case "anotadores" -> "equipo,dorsal,jugador,tipoAnotacion,cantidad";
            case "programacion" -> "sede,jornada,activo";
            default -> throw invalid("Tipo de carga desconocido.");
        }).split(","));
        try {
            byte[] bytes = stream.readNBytes(MAX_BYTES + 1);
            if (bytes.length > MAX_BYTES) throw invalid("El CSV supera 10 MB.");
            String csv = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
            if (csv.startsWith("\uFEFF")) csv = csv.substring(1);
            var rows = new ArrayList<Row>();
            try (var parser = CSVParser.parse(csv, CSVFormat.DEFAULT)) {
                var iterator = parser.iterator();
                if (!iterator.hasNext() || !iterator.next().toList().equals(header))
                    throw invalid("El encabezado no coincide. Exporta la hoja " + (type.equals("programacion")?"Programación":type) + " del XLSM.");
                while (iterator.hasNext()) {
                    var record = iterator.next();
                    if (rows.size() >= 10_000) throw invalid("El máximo es de 10 000 filas.");
                    rows.add(new Row((int)parser.getCurrentLineNumber(),record.toList().stream().map(String::strip).toList()));
                }
            }
            if (rows.isEmpty()) throw invalid("El archivo no contiene registros.");
            return rows;
        } catch (IOException | UncheckedIOException e) {
            throw invalid("Revisa las comillas y la codificación UTF-8 del CSV.");
        }
    }

    static void check(boolean valid, String problem) {
        if (!valid) throw new IllegalArgumentException(problem);
    }
    static BusinessException invalid(String message) {
        return new BusinessException("CSV_INVALIDO", message, HttpStatus.BAD_REQUEST);
    }
}
