package ch.ssgn.clubmanager.backend.service;

import ch.ssgn.clubmanager.backend.entity.JWTRefreshToken;
import ch.ssgn.clubmanager.backend.entity.Member;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.repository.JWTRefreshTokenRepository;
import ch.ssgn.clubmanager.backend.repository.MemberRepository;
import ch.ssgn.clubmanager.backend.security.JwtClaimNames;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service responsible for generating JSON Web Tokens (JWTs) for authentication and authorization purposes.
 * It provides methods to create access and refresh tokens with specified user details.
 */
@Service
@Transactional(readOnly = true)
public class JWTTokenService {

    private static final Logger LOGGER = LoggerFactory.getLogger(JWTTokenService.class);
    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final JWTRefreshTokenRepository refreshTokenRepository;
    private final MemberRepository memberRepository;

    @Value("${app.security.jwt.access-expiration-time}")
    private long accessExpirationTime;

    @Value("${app.security.jwt.refresh-expiration-time}")
    private long refreshExpirationTime;

    /**
     * Constructs a TokenService instance with the specified JWT encoder.
     *
     * @param encoder the {@link JwtEncoder} used for encoding JWT tokens
     * @param decoder the {@link JwtDecoder} used for decoding JWT tokens
     * @param refreshTokenRepository the repository for storing refresh tokens
     */
    public JWTTokenService(
            JwtEncoder encoder,
            JwtDecoder decoder,
            JWTRefreshTokenRepository refreshTokenRepository,
            MemberRepository memberRepository) {
        this.encoder = encoder;
        this.decoder = decoder;
        this.refreshTokenRepository = refreshTokenRepository;
        this.memberRepository = memberRepository;
    }

    /**
     * Generates an access token containing the specified user's details.
     *
     * @param user the user for whom the access token is being generated
     * @return a JWT string representing the access token
     */
    public String generateAccessToken(UserAccount user) {
        Instant now = Instant.now();
        Member member = memberRepository.findByUserAccount(user).orElseThrow();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(user.getEmail())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(accessExpirationTime))
                .claim(JwtClaimNames.TYPE, "access")
                .claim(JwtClaimNames.USER_ID, user.getId())
                .claim(JwtClaimNames.ROLE, user.getRole())
                .claim(JwtClaimNames.USER_FULL_NAME, member.formatFullName())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        LOGGER.info("Generating access token for user {}", user.getEmail());
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    /**
     * Generates a refresh token containing the specified user's details.
     *
     * @param user   the user
     * @return a JWT string representing the refresh token
     */
    @Transactional
    public String generateRefreshToken(UserAccount user) {
        Instant now = Instant.now();
        Instant expiryDate = now.plusSeconds(refreshExpirationTime);
        JWTRefreshToken jwtrt = new JWTRefreshToken(user, expiryDate);
        jwtrt = refreshTokenRepository.save(jwtrt);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(user.getEmail())
                .issuedAt(now)
                .claim(JwtClaimNames.TYPE, "refresh")
                .claim(JwtClaimNames.USER_ID, user.getId())
                .claim(JwtClaimNames.JTI, jwtrt.getId())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        LOGGER.info("Generating refresh token for user {} with expiration {}", user.getEmail(), expiryDate);
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    /**
     * Retrieves a refresh token entity from a JWT string.
     *
     * @param token the refresh token to retrieve
     * @return an {@link Optional} containing the {@link JWTRefreshToken} if found, or empty otherwise
     */
    public Optional<JWTRefreshToken> getRefreshToken(String token) {
        try {
            Jwt jwt = decoder.decode(token);
            String jtiString = jwt.getClaimAsString(JwtClaimNames.JTI);
            UUID jti = UUID.fromString(jtiString);
            return refreshTokenRepository.findById(jti);
        } catch (IllegalArgumentException | BadJwtException error) {
            LOGGER.warn("Invalid refresh token {}, error: {}", token, error.getMessage());
        }
        return Optional.empty();
    }

    /**
     * Revokes a refresh token.
     *
     * @param token the refresh token to revoke
     */
    @Transactional
    public void revokeRefreshToken(String token) {
        LOGGER.info("Revoking refresh token {}", token);
        getRefreshToken(token).ifPresent((JWTRefreshToken jwtrt) -> {
            jwtrt.revoke();
            refreshTokenRepository.save(jwtrt);
        });
    }
}
