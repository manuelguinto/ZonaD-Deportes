package mx.zonad.deportes.security;

import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Transaction;
import com.google.api.core.ApiFutures;
import mx.zonad.deportes.repository.FirestoreRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SharedProjectTest {
    @AfterEach void cleanup() { SecurityContextHolder.clearContext(); }

    @ParameterizedTest
    @ValueSource(strings = {"prod", ""})
    void claims(String profile) {
        var env = new MockEnvironment();
        env.setActiveProfiles(profile.isEmpty() ? new String[0] : new String[]{profile});
        var filter = new FirebaseTokenFilter(env);
        var context = SecurityContextHolder.getContext();
        var path = Map.of("torneoId", "a");
        filter.authenticateClaims("demo", Map.of("role","SUPER_ADMIN","super_admin",true,"torneoId","a"));
        assertFalse(TournamentAccess.allowed(context.getAuthentication(), path, "", "GET"));
        filter.authenticateClaims("demo", Map.of("zonadRole","ADMIN_TORNEO","torneoId","a"));
        assertFalse(TournamentAccess.allowed(context.getAuthentication(), path, "", "GET"));
        filter.authenticateClaims("demo", Map.of("zonadRole","ADMIN_TORNEO","zonadTorneoId","a","super_admin",true));
        assertTrue(TournamentAccess.allowed(context.getAuthentication(), path, "", "GET"));
        assertFalse(TournamentAccess.allowed(context.getAuthentication(), Map.of("torneoId","b"), "", "GET"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"prod","test","local",""})
    void paths(String profile) throws Exception {
        var env = new MockEnvironment();
        env.setActiveProfiles(profile.isEmpty() ? new String[0] : new String[]{profile});
        var db = mock(Firestore.class, RETURNS_DEEP_STUBS);
        var repo = new FirestoreRepository(db, env);
        boolean shared = profile.isEmpty() || profile.equals("prod");
        String prefix = shared ? "zonad/deportes/" : "";
        if (shared) {
            assertThrows(IllegalStateException.class, () -> repo.queryCollectionGroup("torneos"));
            verify(db, never()).collectionGroup(anyString());
        }
        var tx = mock(Transaction.class);
        doAnswer(inv -> ApiFutures.immediateFuture(inv.<Transaction.Function<String>>getArgument(0).updateCallback(tx)))
                .when(db).runTransaction(org.mockito.ArgumentMatchers.<Transaction.Function<String>>any());
        repo.atomic(scoped -> {
            scoped.create("torneos", "a", Map.of());
            return "ok";
        });
        verify(db).document(prefix + "torneos/a");
        var collection = db.collection(prefix + "torneos");
        var snapshot = mock(com.google.cloud.firestore.QuerySnapshot.class);
        when(snapshot.getDocuments()).thenReturn(java.util.List.of());
        when(collection.orderBy(com.google.cloud.firestore.FieldPath.documentId()).limit(100)
                .get()).thenReturn(ApiFutures.immediateFuture(snapshot));
        assertTrue(repo.list("torneos").isEmpty());
        verify(db, times(2)).collection(prefix + "torneos");
    }
}

