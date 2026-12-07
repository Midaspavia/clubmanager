package ch.ssgn.clubmanager.backend.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

class SecurityConfigTest {

    private SecurityConfig securityConfig;

    @BeforeEach
    void setUp() {
        securityConfig = new SecurityConfig(
                List.of(" http://localhost:5173 ", "", " https://example.org "),
                List.of(" GET ", "POST", " "),
                List.of(" Authorization ", " Content-Type ", ""),
                true,
                7200);
    }

    @Test
    void isSecurePassword_null_returns_false() {
        assertFalse(SecurityConfig.isSecurePassword(null));
    }

    @Test
    void isSecurePassword_too_short_returns_false() {
        assertFalse(SecurityConfig.isSecurePassword("Aa1!abcd"));
    }

    @Test
    void isSecurePassword_with_whitespace_returns_false() {
        assertFalse(SecurityConfig.isSecurePassword("Aa1!abcd e"));
    }

    @Test
    void isSecurePassword_missing_required_char_type_returns_false() {
        assertFalse(SecurityConfig.isSecurePassword("aa11!!aaaa"));
        assertFalse(SecurityConfig.isSecurePassword("AA11!!AAAA"));
        assertFalse(SecurityConfig.isSecurePassword("Aa!!aaaaaa"));
        assertFalse(SecurityConfig.isSecurePassword("Aa11aaaaaa"));
    }

    @Test
    void isSecurePassword_valid_minimum_returns_true() {
        assertTrue(SecurityConfig.isSecurePassword("Aa1!aaaaaa"));
    }

    @Test
    void passwordEncoder_not_null_and_matches_encoded_password() {
        PasswordEncoder passwordEncoder = securityConfig.passwordEncoder();
        assertNotNull(passwordEncoder);

        String rawPassword = "Aa1!validPass";
        String encodedPassword = passwordEncoder.encode(rawPassword);

        assertNotNull(encodedPassword);
        assertTrue(passwordEncoder.matches(rawPassword, encodedPassword));
    }

    @Test
    void corsConfigurationSource_normalizes_values_and_applies_flags() {
        CorsConfigurationSource corsConfigurationSource = securityConfig.corsConfigurationSource();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/members");
        CorsConfiguration corsConfiguration = corsConfigurationSource.getCorsConfiguration(request);

        assertNotNull(corsConfiguration);
        assertEquals(List.of("http://localhost:5173", "https://example.org"), corsConfiguration.getAllowedOrigins());
        assertEquals(List.of("GET", "POST"), corsConfiguration.getAllowedMethods());
        assertEquals(List.of("Authorization", "Content-Type"), corsConfiguration.getAllowedHeaders());
        assertEquals(Boolean.TRUE, corsConfiguration.getAllowCredentials());
    }

    @Test
    void jwtAuthenticationConverter_with_role_claim_returns_authority() {
        JwtAuthenticationConverter converter = securityConfig.jwtAuthenticationConverter();

        Jwt jwt = new Jwt(
                "token",
                Instant.now(),
                Instant.now().plusSeconds(3600),
                Map.of("alg", "none"),
                Map.of(JwtClaimNames.ROLE, "ADMIN"));

        var auth = converter.convert(jwt);
        assertNotNull(auth);
        assertTrue(auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())));
    }
}
