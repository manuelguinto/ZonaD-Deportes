package mx.zonad.deportes.config;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.*;

class ProfileIsolationTest {
    private static final String DB = "FIRESTORE_EMULATOR_HOST";
    private static final String AUTH = "FIREBASE_AUTH_EMULATOR_HOST";
    private static final String SIM = "zonad.security.emulator";
    private static final String LOCAL = "127.0.0.1:18081";

    private MockEnvironment profile(String... names) {
        MockEnvironment env = new MockEnvironment().withProperty("GCLOUD_PROJECT", "demo-zonad");
        env.setActiveProfiles(names);
        return env;
    }

    @ParameterizedTest
    @ValueSource(strings = {"local", "test"})
    void requiresDemoAndLocalFirestore(String name) {
        var env = profile(name);
        assertThrows(IllegalStateException.class, () -> FirestoreConfig.validate(env, Map.of()));
        var target = FirestoreConfig.validate(env, Map.of(DB, LOCAL));
        assertFalse(target.production());
        assertEquals(LOCAL, target.firestore());
        env.setProperty("GCLOUD_PROJECT", "fictional-project");
        assertThrows(IllegalStateException.class, () -> FirestoreConfig.validate(env, Map.of(DB, LOCAL)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "0.0.0.0:80", "127.0.0.1:0", "127.0.0.1:65536",
            "127.0.0.1.example:80", "127.0.0.1:80@host", "http://127.0.0.1:80"})
    void rejectsInvalidHosts(String invalid) {
        var env = profile("test");
        assertThrows(IllegalStateException.class, () -> FirestoreConfig.validate(env, Map.of(DB, invalid)));
        assertThrows(IllegalStateException.class, () -> FirestoreConfig.validate(env, Map.of(DB, LOCAL, AUTH, invalid)));
    }

    @Test
    void stagingOnlyUsesZonaDWithoutEmulators() {
        var env = profile("staging");
        assertThrows(IllegalStateException.class, () -> FirestoreConfig.validate(env, Map.of()));
        env.setProperty("GCLOUD_PROJECT", "zonad-deportes");
        assertEquals("zonad-deportes", FirestoreConfig.validate(env, Map.of()).project());
        assertTrue(FirestoreConfig.isolated(env));
        assertThrows(IllegalStateException.class, () -> FirestoreConfig.validate(env, Map.of(DB, LOCAL)));
        assertThrows(IllegalStateException.class, () -> FirestoreConfig.validate(env, Map.of(AUTH, LOCAL)));
        env.setProperty(SIM, "true");
        assertThrows(IllegalStateException.class, () -> FirestoreConfig.validate(env, Map.of()));
    }

    @Test
    void rejectsImplicitMixedAndSimulatedLocalProfiles() {
        for (var env : new MockEnvironment[]{profile(), profile("prod", "test"),
                profile("local").withProperty(SIM, "true"), profile("other")}) {
            assertThrows(IllegalStateException.class, () -> FirestoreConfig.validate(env, Map.of(DB, LOCAL)));
        }
    }

    @Test
    void prodRejectsEitherEmulatorOrSimulationBeforeAdc() {
        var env = profile("prod").withProperty("GCLOUD_PROJECT", "fictional-project");
        assertThrows(IllegalStateException.class, () -> FirestoreConfig.validate(env, Map.of(DB, LOCAL)));
        assertThrows(IllegalStateException.class, () -> FirestoreConfig.validate(env, Map.of(AUTH, LOCAL)));
        env.setProperty(SIM, "true");
        assertThrows(IllegalStateException.class, () -> FirestoreConfig.validate(env, Map.of()));
    }

    @Test
    void simulationAndAuthAreExclusive() {
        var env = profile("test").withProperty(SIM, "true");
        var endpoints = Map.of(DB, LOCAL, AUTH, "127.0.0.1:19099");
        assertNull(FirestoreConfig.validate(env, Map.of(DB, LOCAL)).auth());
        assertThrows(IllegalStateException.class, () -> FirestoreConfig.validate(env, endpoints));
        env.setProperty(SIM, "false");
        assertEquals(endpoints.get(AUTH), FirestoreConfig.validate(env, endpoints).auth());
    }
}
