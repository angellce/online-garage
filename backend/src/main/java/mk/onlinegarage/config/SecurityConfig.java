package mk.onlinegarage.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.http.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.*;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    public static final String AUTH_COOKIE = "og_auth";

    @Bean
    SecurityFilterChain security(HttpSecurity http, JwtDecoder decoder) throws Exception {
        var roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("role");
        roles.setAuthorityPrefix("ROLE_");
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return http
            .csrf(AbstractHttpConfigurer::disable)
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/api/admin/**").hasRole("MANAGER")
                .requestMatchers("/api/profile/**").authenticated()
                .anyRequest().permitAll())
            .oauth2ResourceServer(o -> o
                .bearerTokenResolver(request -> validToken(request, decoder))
                .authenticationEntryPoint((req, res, e) -> fail(res, HttpStatus.UNAUTHORIZED, "Прво најави се."))
                .accessDeniedHandler((req, res, e) -> fail(res, HttpStatus.FORBIDDEN, "Немаш пристап до оваа страница."))
                .jwt(j -> j.jwtAuthenticationConverter(converter)))
            .build();
    }

    private static String validToken(HttpServletRequest request, JwtDecoder decoder) {
        if (request.getCookies() == null) return null;
        return Arrays.stream(request.getCookies()).filter(c -> c.getName().equals(AUTH_COOKIE)).map(Cookie::getValue).filter(t -> {
            try { decoder.decode(t); return true; } catch (JwtException e) { return false; }
        }).findFirst().orElse(null);
    }

    private static void fail(HttpServletResponse res, HttpStatus status, String message) throws java.io.IOException {
        res.setStatus(status.value());
        res.setContentType("application/json;charset=UTF-8");
        res.getWriter().write("{\"message\":\"" + message + "\"}");
    }

    private static SecretKey key(AppProperties app) { return new SecretKeySpec(app.jwtSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"); }
    @Bean JwtDecoder jwtDecoder(AppProperties app) { return NimbusJwtDecoder.withSecretKey(key(app)).macAlgorithm(MacAlgorithm.HS256).build(); }
    @Bean JwtEncoder jwtEncoder(AppProperties app) { return new NimbusJwtEncoder(new ImmutableSecret<>(key(app))); }
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
}
