package mx.zonad.deportes.repository;

import com.google.cloud.firestore.*;
import mx.zonad.deportes.config.FirestoreConfig;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import mx.zonad.deportes.exception.BusinessException;
import org.springframework.http.HttpStatus;
import com.google.api.gax.rpc.ApiException;
import com.google.api.gax.rpc.StatusCode;
import java.util.*;
import java.util.concurrent.ExecutionException;

@Repository
public class FirestoreRepository {
    private final Firestore firestore;
    private final String prefix;

    private final Transaction transaction;
    // Only set on a callback-scoped repository. Firestore requires all reads before writes.
    private DocumentReference guardedTournament;

    @org.springframework.beans.factory.annotation.Autowired
    public FirestoreRepository(Firestore firestore, Environment environment) {
        this(firestore, null, FirestoreConfig.isolated(environment) ? "zonad/deportes/" : "");
    }

    private FirestoreRepository(Firestore firestore, Transaction transaction, String prefix) {
        this.prefix = prefix;
        this.transaction = transaction;
        this.firestore = firestore;
    }

    public Map<String, Object> create(String collection, String id, Map<String, Object> data) {
        return writeDocument(collection + "/" + id, id, data);
    }

    public Map<String, Object> createAt(String path, String id, Map<String, Object> data) {
        return writeDocument(path + "/" + id, id, data);
    }

    private Map<String, Object> writeDocument(String path, String id, Map<String, Object> data) {
        try {
            requireId(id);
            DocumentReference ref = firestore.document(prefix + path);
            Map<String, Object> copy = new HashMap<>(data);
            copy.putIfAbsent("activo", true);
            copy.put("id", id);
            copy.putIfAbsent("fechaCreacion", Instant.now().toString());
            copy.put("fechaActualizacion", Instant.now().toString());
            copy.put("version", 1L);
            if (transaction == null) ref.create(copy).get();
            else transaction.create(ref,copy);
            return copy;
        } catch (InterruptedException | ExecutionException e) {
            throw failure(e);
        }
    }

    public Optional<Map<String, Object>> findById(String path) {
        try {
            var ref = firestore.document(prefix + path);
            DocumentSnapshot snapshot = (transaction == null ? ref.get() : transaction.get(ref)).get();
            return snapshot.exists() ? Optional.of(data(snapshot)) : Optional.empty();
        } catch (InterruptedException | ExecutionException e) {
            throw failure(e);
        }
    }

    public List<Map<String, Object>> list(String collectionPath) {
        return list(collectionPath, null, null, 100);
    }

    public List<Map<String, Object>> list(String collectionPath, String cursor, String state, int limit) {
        try {
            CollectionReference collection = firestore.collection(prefix + collectionPath);
            Query query = collection.orderBy(FieldPath.documentId()).limit(Math.max(1, Math.min(limit, 500)));
            if (state != null && !state.isBlank()) query = query.whereEqualTo("estado", state);
            if (cursor != null && !cursor.isBlank()) {
                String id = cursor.startsWith(collectionPath + "/") ? cursor.substring(collectionPath.length()+1) : cursor;
                requireId(id);
                query = query.startAfter(id);
            }
            return (transaction == null ? query.get() : transaction.get(query)).get().getDocuments().stream()
                    .map(FirestoreRepository::data).filter(Objects::nonNull).toList();
        } catch (InterruptedException | ExecutionException e) {
            throw failure(e);
        }
    }

    public Map<String, Object> update(String path, Map<String, Object> changes) {
        try {
            DocumentReference ref = firestore.document(prefix + path);
            DocumentSnapshot snapshot = (transaction == null ? ref.get() : transaction.get(ref)).get();
            if (!snapshot.exists()) throw new BusinessException("NO_ENCONTRADO", "Registro inexistente", HttpStatus.NOT_FOUND);
            Map<String,Object> copy = data(snapshot);
            long version = ((Number)copy.getOrDefault("version", 0)).longValue();
            if (changes.containsKey("version") && !Long.toString(version).equals(String.valueOf(changes.get("version"))))
                throw conflict();
            Object created = copy.get("fechaCreacion");
            copy.putAll(changes);
            copy.put("id", ref.getId());
            if (created != null) copy.put("fechaCreacion", created);
            copy.put("fechaActualizacion", Instant.now().toString());
            copy.put("version", version + 1);
            if (transaction != null) transaction.set(ref,copy);
            else firestore.runTransaction(tx -> {
                DocumentSnapshot current = tx.get(ref).get();
                if (!Objects.equals(current.getUpdateTime(), snapshot.getUpdateTime())) throw conflict();
                tx.set(ref, copy);
                return null;
            }).get();
            return copy;
        } catch (InterruptedException | ExecutionException e) {
            throw failure(e);
        }
    }

    public Map<String, Object> softDelete(String path) {
        return update(path, Map.of("activo", false));
    }

    public List<Map<String, Object>> queryCollectionGroup(String collectionId) {
        if (!prefix.isEmpty()) throw new IllegalStateException("Consulta global no permitida en base compartida");
        try {
            return firestore.collectionGroup(collectionId).get().get().getDocuments().stream()
                    .map(FirestoreRepository::data).toList();
        } catch (InterruptedException | ExecutionException e) {
            throw failure(e);
        }
    }

    /** Commit the block and its resume position together, rejecting stale snapshots. */
    public void importBlock(String history, int offset, Map<String,Object> summary,
                            Map<String,Map<String,Object>> rows, Map<String,Map<String,Object>> originals,
                            java.util.function.Consumer<FirestoreRepository> validate) {
        try {
            firestore.runTransaction(tx -> {
                var log = firestore.document(prefix + history);
                var checkpoint = tx.get(log).get();
                if (offset == 0 ? checkpoint.exists() : !checkpoint.exists()
                        || !Objects.equals(summary.get("hashContenido"), checkpoint.getString("hashContenido"))
                        || !Objects.equals((long)offset, checkpoint.getLong("procesados"))
                        || !"EN_PROCESO".equals(checkpoint.getString("estado"))) throw conflict();
                for (var path : rows.keySet()) {
                    var current = tx.get(firestore.document(prefix + path)).get();
                    if (!Objects.equals(current.exists() ? data(current) : null, originals.get(path))) throw conflict();
                }
                var scoped = new FirestoreRepository(firestore, tx, prefix);
                validate.accept(scoped);
                scoped.finishGuard();
                rows.forEach((path, row) -> tx.set(firestore.document(prefix + path), row));
                tx.set(log, summary);
                return null;
            }).get();
        } catch (InterruptedException | ExecutionException e) {
            throw failure(e);
        }
    }

    public static void requireId(String id) {
        if (id == null || id.isBlank() || id.contains("/") || id.equals(".") || id.equals("..")
                || id.matches("__.*__") || id.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 1500)
            throw new BusinessException("ID_INVALIDO", "Identificador inválido", HttpStatus.BAD_REQUEST);
    }

    private static Map<String,Object> data(DocumentSnapshot snapshot) {
        Map<String,Object> row = new HashMap<>(Objects.requireNonNull(snapshot.getData()));
        row.put("id", snapshot.getId());
        return row;
    }

    private static BusinessException conflict() {
        return new BusinessException("CONFLICTO_VERSION", "Registro existente o modificado", HttpStatus.CONFLICT);
    }

    private static RuntimeException failure(Exception e) {
        if (e instanceof InterruptedException) Thread.currentThread().interrupt();
        for (Throwable cause = e; cause != null; cause = cause.getCause()) {
            if (cause instanceof BusinessException business) return business;
            if (cause instanceof ApiException api && Set.of(StatusCode.Code.ALREADY_EXISTS,
                    StatusCode.Code.ABORTED, StatusCode.Code.FAILED_PRECONDITION).contains(api.getStatusCode().getCode()))
                return conflict();
        }
        Throwable root = e;
        while (root.getCause()!=null) root = root.getCause();
        String code = root instanceof io.grpc.StatusRuntimeException cause
                ? cause.getStatus().getCode().name() : root.getClass().getSimpleName();
        return new IllegalStateException("Error de persistencia " + code, e);
    }

    public List<Map<String,Object>> matchEvents(String base, String match) {
        requireId(match);
        try {
            return firestore.collection(prefix + base + "/anotaciones").whereEqualTo("partidoId",match)
                    .get().get().getDocuments().stream().map(FirestoreRepository::data).toList();
        } catch (InterruptedException | ExecutionException e) {
            throw failure(e);
        }
    }

    public List<Map<String,Object>> listAll(String path) {
        List<Map<String,Object>> rows = new ArrayList<>();
        String after = null;
        while (true) {
            var page = list(path, after, null, 500);
            rows.addAll(page);
            if (page.size() < 500) return rows;
            after = (String) page.get(page.size()-1).get("id");
        }
    }

    public void markDetailIncomplete(String path) {
        if (transaction == null) throw new IllegalStateException("Se requiere transaccion");
        transaction.update(firestore.document(prefix + path), "detalleAnotacionesCompleto", false,
                "version", FieldValue.increment(1), "fechaActualizacion", Instant.now().toString());
    }

    public Map<String,String> catalogNames(String collection, Set<String> ids) {
        if (!Set.of("equipos","jugadores","sedes").contains(collection)) throw new IllegalArgumentException();
        var names = new HashMap<String,String>();
        if (ids.isEmpty()) return names;
        var refs = ids.stream().map(id -> {
            requireId(id);
            return firestore.document(prefix + collection + "/" + id);
        }).toArray(DocumentReference[]::new);
        try {
            for (var doc : firestore.getAll(refs,FieldMask.of("activo","nombre")).get())
                if (doc.exists() && ("sedes".equals(collection) || !Boolean.FALSE.equals(doc.get("activo"))) && doc.get("nombre") instanceof String name)
                    names.put(doc.getId(), name);
            return names;
        } catch (InterruptedException | ExecutionException e) {
            throw failure(e);
        }
    }

    public void guardTournament(String path) {
        if (transaction == null) throw new IllegalStateException("Se requiere transaccion");
        findById(path).orElseThrow(() ->
                new BusinessException("NO_ENCONTRADO", "Torneo inexistente", HttpStatus.NOT_FOUND));
        guardedTournament = firestore.document(prefix + path);
    }

    private void finishGuard() {
        if (guardedTournament != null)
            transaction.update(guardedTournament, "id", guardedTournament.getId());
    }

    public <T> T atomic(java.util.function.Function<FirestoreRepository,T> operation) {
        if (transaction != null) return operation.apply(this);
        try {
            return firestore.runTransaction(tx -> {
                var scoped = new FirestoreRepository(firestore, tx, prefix);
                T result = operation.apply(scoped);
                scoped.finishGuard();
                return result;
            }).get();
        } catch (InterruptedException | ExecutionException e) {
            throw failure(e);
        }
    }

    /** Los documentos existentes se leyeron al resolver el calendario dentro de esta transacción. */
    public void saveSportsImport(String root, Map<String,Map<String,Object>> writes, Set<String> created) {
        Objects.requireNonNull(transaction, "Se requiere transaccion");
        String timestamp = Instant.now().toString();
        writes.forEach((path, row) -> {
            if (!(path.startsWith(root + "/divisiones/") || path.startsWith("jugadores/")))
                throw new IllegalArgumentException("Destino CSV inválido");
            var ref = firestore.document(prefix + path);
            var copy = new HashMap<>(row);
            copy.put("version", ((Number)row.getOrDefault("version", 0)).longValue()+1);
            copy.put("fechaActualizacion", timestamp);
            copy.putIfAbsent("activo", true);
            if (created.contains(path)) {
                copy.put("fechaCreacion", timestamp);
                transaction.create(ref,copy);
            } else transaction.set(ref,copy);
        });
    }

    public void replaceStatistics(String base, Map<String,Map<String,Object>> writes) {
        Objects.requireNonNull(transaction, "Requiere lectura y escritura en una transaccion");
        List<DocumentReference> stale = new ArrayList<>();
        for (String name : List.of("posiciones", "lideres")) {
            String path = base + "/" + name;
            for (var doc : listAll(path)) {
                String key = path + "/" + doc.get("id");
                if (!writes.containsKey(key)) stale.add(firestore.document(prefix + key));
            }
        }
        stale.forEach(transaction::delete);
        writes.forEach((path, row) -> {
            var ref = firestore.document(prefix + path);
            if (!Set.of(prefix + base + "/posiciones", prefix + base + "/lideres").contains(ref.getParent().getPath()))
                throw new IllegalArgumentException("Ruta estadistica invalida");
            transaction.set(ref, row);
        });
    }
}
