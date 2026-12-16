package mx.zonad.deportes.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Bean;
import com.google.auth.oauth2.AccessToken;

import java.io.IOException;

@Configuration
public class FirebaseConfig {
    @Bean(destroyMethod = "delete")
    FirebaseApp firebaseApp(FirestoreConfig.Target target) throws IOException {
        if (!target.production() && target.auth() == null) return null;
        GoogleCredentials credentials = target.production()
                ? GoogleCredentials.getApplicationDefault()
                : GoogleCredentials.create(new AccessToken("owner", null));
        return FirebaseApp.initializeApp(FirebaseOptions.builder()
                .setProjectId(target.project())
                .setCredentials(credentials)
                .build());
    }
}
