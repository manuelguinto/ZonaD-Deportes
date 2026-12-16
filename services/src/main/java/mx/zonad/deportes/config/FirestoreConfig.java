package mx.zonad.deportes.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.FirestoreOptions;

import org.springframework.core.env.Environment;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

@Configuration
public class FirestoreConfig {
    public static boolean isolated(Environment env) {
        String[] profiles = env.getActiveProfiles();
        return profiles.length != 1 || !Set.of("local", "test").contains(profiles[0]);
    }

    record Target(boolean production, String project, String firestore, String auth) {}

    @Bean
    Target target(Environment env) {
        return validate(env, System.getenv());
    }

    static Target validate(Environment env, Map<String, String> variables) {
        String[] profiles = env.getActiveProfiles();
        if (profiles.length != 1 || !Set.of("local", "test", "staging", "prod").contains(profiles[0])) {
            throw new IllegalStateException("Selecciona un único perfil explícito local, test, staging o prod");
        }
        boolean simulated = env.getProperty("zonad.security.emulator", Boolean.class, false);
        if (simulated && !"test".equals(profiles[0])) {
            throw new IllegalStateException("Autenticación simulada exclusiva de test");
        }
        String project = env.getProperty("GCLOUD_PROJECT", "");
        String firestore = endpoint(env, variables, "FIRESTORE_EMULATOR_HOST");
        String auth = endpoint(env, variables, "FIREBASE_AUTH_EMULATOR_HOST");
        if ("staging".equals(profiles[0])) {
            if (!"zonad-deportes".equals(project) || firestore != null || auth != null) {
                throw new IllegalStateException("Staging exige zonad-deportes sin emuladores");
            }
            return new Target(true, project, null, null);
        }
        if ("prod".equals(profiles[0])) {
            if (firestore != null || auth != null || project.isBlank() || project.startsWith("demo-")) {
                throw new IllegalStateException("Prod exige proyecto explícito sin emuladores");
            }
            return new Target(true, project, null, null);
        }
        if (!project.matches("demo-[a-z0-9](?:[a-z0-9-]{0,23}[a-z0-9])?") || firestore == null) {
            throw new IllegalStateException("Local y test requieren GCLOUD_PROJECT demo-* y FIRESTORE_EMULATOR_HOST");
        }
        if (auth != null && simulated) {
            throw new IllegalStateException("Desactiva zonad.security.emulator para probar Firebase Auth");
        }
        return new Target(false, project, firestore, auth);
    }

    // Los SDK leen el entorno directamente, incluso si Spring recibe una sobrescritura.
    private static String endpoint(Environment env, Map<String, String> variables, String name) {
        String value = variables.get(name);
        String configured = env.getProperty(name);
        if (configured != null && !configured.equals(value)) {
            throw new IllegalStateException(name + " debe coincidir con la variable del proceso");
        }
        if (value != null && (!value.matches("(127\\.0\\.0\\.1|\\[::1\\]):[1-9][0-9]{0,4}")
                || Integer.parseInt(value.substring(value.lastIndexOf(':') + 1)) > 65535)) {
            throw new IllegalStateException(name + " requiere loopback numérico y puerto válido");
        }
        return value;
    }

    @Bean
    public Firestore firestore(Target target) throws IOException {
        FirestoreOptions.Builder builder = FirestoreOptions.newBuilder().setProjectId(target.project());
        if (target.production()) {
            builder.setCredentials(GoogleCredentials.getApplicationDefault());
        } else {
            // SDK installs its fixed emulator credentials when building the channel.
            builder.setEmulatorHost(target.firestore());
        }
        return builder.build().getService();
    }
}
