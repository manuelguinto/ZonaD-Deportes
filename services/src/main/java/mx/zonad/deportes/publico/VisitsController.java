package mx.zonad.deportes.publico;

import jakarta.servlet.http.HttpServletRequest;
import mx.zonad.deportes.common.ApiResponse;
import mx.zonad.deportes.exception.BusinessException;
import mx.zonad.deportes.repository.FirestoreRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import java.util.regex.Pattern;

@RestController
public class VisitsController {
    private static final Pattern UUID = Pattern.compile("[a-f0-9]{8}-[a-f0-9]{4}-4[a-f0-9]{3}-[89ab][a-f0-9]{3}-[a-f0-9]{12}");
    private static final String COLLECTION = "visitasPortal";
    private final FirestoreRepository repository;
    private long window;
    private int requests;

    public VisitsController(FirestoreRepository repository) {
        this.repository = repository;
    }

    // Límite por instancia para acotar operaciones públicas sobre el contador.
    private synchronized boolean available() {
        long second = System.nanoTime() / 1_000_000_000L;
        if (second != window) {
            window = second;
            requests = 0;
        }
        return ++requests <= 20;
    }

    private static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public record Counts(long number, long visitors, long visits) {}

    @PostMapping("/api/v1/public/visitas")
    public ResponseEntity<ApiResponse<Counts>> register(
            @RequestHeader(value="X-Browser", defaultValue="") String browser,
            @RequestHeader(value="X-Visit", defaultValue="") String visit, HttpServletRequest request) {
        if (!UUID.matcher(browser).matches() || !UUID.matcher(visit).matches())
            throw new BusinessException("VISITA_INVALIDA", "Visita inválida", HttpStatus.BAD_REQUEST);
        if (!available()) return ResponseEntity.status(429).build();
        String key = hash(browser);
        String session = hash(browser + visit);
        Counts counts = repository.atomic(tx -> {
            var previous = tx.findById(COLLECTION + "/" + key);
            boolean fresh = tx.findById(COLLECTION + "/" + session).isEmpty();
            var total = tx.findById(COLLECTION + "/total");
            var data = total.orElse(Map.of());
            long visitors = ((Number)data.getOrDefault("visitors", 0)).longValue() + (previous.isEmpty() ? 1 : 0);
            long visits = ((Number)data.getOrDefault("visits", 0)).longValue() + (fresh ? 1 : 0);
            if (fresh || previous.isEmpty()) {
                Map<String,Object> changes = Map.of("visitors", visitors, "visits", visits);
                if (total.isEmpty()) tx.createAt(COLLECTION, "total", changes);
                else tx.update(COLLECTION + "/total", changes);
                if (previous.isEmpty()) tx.createAt(COLLECTION, key, Map.of("number", visitors));
                if (fresh) tx.createAt(COLLECTION, session, Map.of());
            }
            return new Counts(previous.map(row -> ((Number)row.get("number")).longValue()).orElse(visitors), visitors, visits);
        });
        return ResponseEntity.ok().header("Cache-Control","no-store")
                .body(ApiResponse.ok("Visita registrada", counts, (String)request.getAttribute("traceId")));
    }
}
