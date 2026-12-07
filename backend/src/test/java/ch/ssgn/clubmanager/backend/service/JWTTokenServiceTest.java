package ch.ssgn.clubmanager.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.ssgn.clubmanager.backend.entity.JWTRefreshToken;
import ch.ssgn.clubmanager.backend.entity.Member;
import ch.ssgn.clubmanager.backend.entity.Role;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.repository.JWTRefreshTokenRepository;
import ch.ssgn.clubmanager.backend.repository.MemberRepository;
import ch.ssgn.clubmanager.backend.repository.UserAccountRepository;
import ch.ssgn.clubmanager.backend.security.JwtClaimNames;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class JWTTokenServiceTest {

    @Mock
    private JwtEncoder encoder;

    @Mock
    private JwtDecoder decoder;

    @Mock
    private JWTRefreshTokenRepository refreshTokenRepository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private UserAccountRepository userAccountRepository;

    private JWTTokenService jwtTokenService;
    private UserAccount userAccount;
    private Member member;

    @BeforeEach
    void setUp() {
        jwtTokenService = new JWTTokenService(encoder, decoder, refreshTokenRepository, memberRepository);
        ReflectionTestUtils.setField(jwtTokenService, "accessExpirationTime", 300L);
        ReflectionTestUtils.setField(jwtTokenService, "refreshExpirationTime", 1800L);

        userAccount = new UserAccount("firstName@lastName.com");
        userAccount.generateId();
        userAccount.setRole(Role.ADMIN);
        member = new Member("Test", "User", "test@user.com");
    }

    /**
     * Verifies that generating an access token returns the encoded JWT token value.
     */
    @Test
    void testGenerateAccessToken() {
        Jwt encodedJwt = createJwt("encoded-access-token", Map.of("type", "access"));
        when(encoder.encode(any(JwtEncoderParameters.class))).thenReturn(encodedJwt);
        when(memberRepository.findByUserAccount(userAccount)).thenReturn(Optional.of(member));
        String token = jwtTokenService.generateAccessToken(userAccount);

        assertEquals("encoded-access-token", token, "Access token should match encoded JWT value");
        verify(encoder).encode(any(JwtEncoderParameters.class));
    }

    /**
     * Verifies that generating a refresh token persists a token entity and returns the encoded JWT token value.
     */
    @Test
    void testGenerateRefreshToken() {
        UUID refreshTokenId = UUID.fromString("019cec37-23c5-7576-bcb4-23733a57763f");
        JWTRefreshToken persistedRefreshToken = org.mockito.Mockito.mock(JWTRefreshToken.class);
        when(persistedRefreshToken.getId()).thenReturn(refreshTokenId);
        when(refreshTokenRepository.save(any(JWTRefreshToken.class))).thenReturn(persistedRefreshToken);
        when(encoder.encode(any(JwtEncoderParameters.class)))
                .thenReturn(createJwt("encoded-refresh-token", Map.of("type", "refresh")));

        String token = jwtTokenService.generateRefreshToken(userAccount);

        assertEquals("encoded-refresh-token", token, "Refresh token should match encoded JWT value");
        verify(refreshTokenRepository).save(any(JWTRefreshToken.class));
        verify(encoder).encode(any(JwtEncoderParameters.class));
    }

    /**
     * Verifies that a valid JWT with jti claim resolves to the persisted refresh token.
     */
    @Test
    void testGetRefreshToken() {
        UUID refreshTokenId = UUID.fromString("019cec37-23c5-7576-bcb4-23733a57763f");
        JWTRefreshToken refreshToken =
                new JWTRefreshToken(userAccount, Instant.now().plusSeconds(100));
        Jwt decodedJwt = createJwt("decoded-refresh-token", Map.of(JwtClaimNames.JTI, refreshTokenId.toString()));

        when(decoder.decode("valid-refresh-token")).thenReturn(decodedJwt);
        when(refreshTokenRepository.findById(refreshTokenId)).thenReturn(Optional.of(refreshToken));

        Optional<JWTRefreshToken> result = jwtTokenService.getRefreshToken("valid-refresh-token");

        assertTrue(result.isPresent(), "Refresh token should be present");
        assertEquals(refreshToken, result.get(), "Resolved refresh token should match repository value");
        verify(decoder).decode("valid-refresh-token");
        verify(refreshTokenRepository).findById(refreshTokenId);
    }

    /**
     * Verifies that an invalid refresh token string returns an empty optional.
     */
    @Test
    void testGetRefreshTokenInvalid() {
        when(decoder.decode("invalid-refresh-token")).thenThrow(new IllegalArgumentException("Invalid token"));

        Optional<JWTRefreshToken> result = jwtTokenService.getRefreshToken("invalid-refresh-token");

        assertTrue(result.isEmpty(), "Refresh token should be empty for invalid token input");
        verify(decoder).decode("invalid-refresh-token");
        verify(refreshTokenRepository, never()).findById(any());
    }

    /**
     * Verifies that revoking a valid refresh token marks it revoked and persists the update.
     */
    @Test
    void testRevokeRefreshToken() {
        UUID refreshTokenId = UUID.fromString("019cec37-23c5-7576-bcb4-23733a57763f");
        JWTRefreshToken refreshToken =
                new JWTRefreshToken(userAccount, Instant.now().plusSeconds(100));
        Jwt decodedJwt = createJwt("decoded-refresh-token", Map.of(JwtClaimNames.JTI, refreshTokenId.toString()));

        when(decoder.decode("refresh-token")).thenReturn(decodedJwt);
        when(refreshTokenRepository.findById(refreshTokenId)).thenReturn(Optional.of(refreshToken));

        jwtTokenService.revokeRefreshToken("refresh-token");

        assertTrue(refreshToken.isRevoked(), "Refresh token should be revoked");
        verify(refreshTokenRepository).save(refreshToken);
    }

    /**
     * Verifies that revoking a non-existing refresh token does not persist any update.
     */
    @Test
    void testRevokeRefreshTokenNotFound() {
        UUID refreshTokenId = UUID.fromString("019cec37-23c5-7576-bcb4-23733a57763f");
        Jwt decodedJwt = createJwt("decoded-refresh-token", Map.of(JwtClaimNames.JTI, refreshTokenId.toString()));

        when(decoder.decode("missing-refresh-token")).thenReturn(decodedJwt);
        when(refreshTokenRepository.findById(refreshTokenId)).thenReturn(Optional.empty());

        jwtTokenService.revokeRefreshToken("missing-refresh-token");

        verify(refreshTokenRepository, never()).save(any(JWTRefreshToken.class));
    }

    private Jwt createJwt(String tokenValue, Map<String, Object> claims) {
        return new Jwt(tokenValue, Instant.now(), Instant.now().plusSeconds(300), Map.of("alg", "HS256"), claims);
    }
}
