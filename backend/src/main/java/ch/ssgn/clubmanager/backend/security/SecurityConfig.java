package ch.ssgn.clubmanager.backend.security;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Security configuration class.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger(SecurityConfig.class);
    private static final int MIN_LENGTH = 10;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String ROLE_PREFIX = "ROLE_";
    private final List<String> corsAllowedOrigins;
    private final List<String> corsAllowedMethods;
    private final List<String> corsAllowedHeaders;
    private final boolean corsAllowCredentials;
    private final long corsMaxAgeSeconds;

    public SecurityConfig(
            @Value("${app.security.cors.allowed-origins}") List<String> corsAllowedOrigins,
            @Value("${app.security.cors.allowed-methods}") List<String> corsAllowedMethods,
            @Value("${app.security.cors.allowed-headers}") List<String> corsAllowedHeaders,
            @Value("${app.security.cors.allow-credentials}") boolean corsAllowCredentials,
            @Value("${app.security.cors.max-age-seconds}") long corsMaxAgeSeconds) {
        this.corsAllowedOrigins = List.copyOf(corsAllowedOrigins);
        this.corsAllowedMethods = List.copyOf(corsAllowedMethods);
        this.corsAllowedHeaders = List.copyOf(corsAllowedHeaders);
        this.corsAllowCredentials = corsAllowCredentials;
        this.corsMaxAgeSeconds = corsMaxAgeSeconds;
    }

    /**
     * Configures the security filter chain.
     * Route-level authentication requirements are declared here, while concrete
     * role checks are enforced with method security annotations.
     *
     * @param http The HttpSecurity object to configure.
     * @return The configured SecurityFilterChain.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) {
        http.csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(auth -> auth.requestMatchers("/login/**")
                        .permitAll()
                        .requestMatchers("/first-admin/**")
                        .permitAll()
                        .requestMatchers("/refresh/**")
                        .permitAll()
                        .requestMatchers("/logout/**")
                        .permitAll()
                        .requestMatchers("/password/change/{userId}")
                        .authenticated()
                        .requestMatchers("/password/change/")
                        .permitAll()
                        .requestMatchers("/password/reset/**")
                        .permitAll()
                        .requestMatchers("/email/change/confirm/**")
                        .permitAll()
                        .anyRequest()
                        .authenticated())
                .oauth2ResourceServer(
                        oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())));
        return http.build();
    }

    /**
     * Configures the JWT authentication converter to extract roles from the "role" claim
     * in the JWT and convert them to Spring Security authorities.
     * @return JwtAuthenticationConverter
     */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter((Jwt jwt) -> {
            String role = jwt.getClaimAsString(JwtClaimNames.ROLE);
            return role == null || role.isBlank() ? List.of() : List.of(new SimpleGrantedAuthority(ROLE_PREFIX + role));
        });

        return converter;
    }

    /**
     * Configures CORS policy for the API.
     *
     * @return The CORS configuration source.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(normalizeValues(corsAllowedOrigins));
        configuration.setAllowedMethods(normalizeValues(corsAllowedMethods));
        configuration.setAllowedHeaders(normalizeValues(corsAllowedHeaders));
        configuration.setAllowCredentials(corsAllowCredentials);
        configuration.setMaxAge(Duration.ofSeconds(corsMaxAgeSeconds));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    private static List<String> normalizeValues(List<String> values) {
        return values.stream()
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .toList();
    }

    /**
     * Bean for the password encoder.
     *
     * @return The password encoder.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    }

    /**
     * Checks if a password is secure enough.
     *
     * @param password the password to check
     * @return true if the password is secure, false otherwise
     */
    public static boolean isSecurePassword(String password) {
        if (password == null || password.length() < MIN_LENGTH) return false;

        return password.matches(".*[A-Z].*")
                && // upper
                password.matches(".*[a-z].*")
                && // lower
                password.matches(".*\\d.*")
                && // digit
                password.matches(".*[^A-Za-z0-9].*")
                && // special
                !password.matches(".*\\s.*"); // no whitespace
    }

    /**
     * Generates a secure random token of the given length.
     *
     * @param length the length of the token
     * @return the generated token
     */
    public static String getRawSecureToken(int length) {
        byte[] bytes = new byte[length];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * Generates an SHA-256 hash of the input string and encodes it in URL-safe Base64 format without padding.
     *
     * @param input the input string to hash
     * @return the hashed and encoded string
     */
    public static String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            LOGGER.error("SHA-256 algorithm not available: {}", e.getMessage());
            throw new ApiException(ErrorCode.NO_ALGORITHM_EXCEPTION);
        }
    }
}
