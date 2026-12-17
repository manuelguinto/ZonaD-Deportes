package mx.zonad.deportes.security;

import mx.zonad.deportes.config.FirestoreConfig;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Component
public class FirebaseTokenFilter extends OncePerRequestFilter {
    private final boolean testHeaders;
    private final boolean isolated;
    private final boolean accountsOnly;
    @org.springframework.beans.factory.annotation.Autowired
    private AccountService accounts;

    public FirebaseTokenFilter(Environment environment) {
        isolated = FirestoreConfig.isolated(environment);
        accountsOnly = isolated || environment.getProperty("zonad.accounts.test", Boolean.class, false);
        testHeaders = !accountsOnly && environment.acceptsProfiles(Profiles.of("test & !local & !prod"))
                && environment.getProperty("zonad.security.emulator", Boolean.class, false)
                && environment.getProperty("FIREBASE_AUTH_EMULATOR_HOST", "").isBlank();
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri.equals("/api/v1/cuentas/login") || uri.startsWith("/api/v1/public/")
                || uri.startsWith("/actuator/")
                || uri.startsWith("/swagger")
                || uri.startsWith("/v3/api-docs");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (testHeaders && header == null && request.getHeader("X-Test-Role") != null) {
            authenticate("test-uid", request.getHeader("X-Test-Role"), request.getHeader("X-Test-Torneo"));
            chain.doFilter(request, response);
            return;
        }

        if (header == null || !header.startsWith("Bearer ")) {
            AccessError.send(request, response, 401);
            return;
        }
        if (accountsOnly) {
            AccountService.Profile profile;
            try { profile=accounts.resolve(header.substring(7)); }
            catch (RuntimeException ex) { AccessError.send(request,response,401);return; }
            if(profile==null){AccessError.send(request,response,401);return;}
            authenticate(profile.user(),profile.role(),profile.tournament());
            chain.doFilter(request,response);
            return;
        }
        try {
            FirebaseToken token = FirebaseAuth.getInstance().verifyIdToken(header.substring(7));
            authenticateClaims(token.getUid(), token.getClaims());
        } catch (FirebaseAuthException | IllegalStateException | IllegalArgumentException ex) {
            AccessError.send(request, response, 401);
            return;
        }
        chain.doFilter(request, response);
    }

    void authenticateClaims(String uid, Map<String, Object> claims) {
        if (isolated) {
            authenticate(uid, claims.get("zonadRole"), claims.get("zonadTorneoId"));
            return;
        }
        Object role = Boolean.TRUE.equals(claims.get("super_admin")) ? "SUPER_ADMIN" : claims.get("role");
        authenticate(uid, role, claims.get("torneoId"));
    }

    private static void authenticate(String uid, Object role, Object torneo) {
        String claim = role instanceof String value ? value : "PUBLICO";
        var auth = new UsernamePasswordAuthenticationToken(uid, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + claim)));
        if (torneo instanceof String id) auth.setDetails(id);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
