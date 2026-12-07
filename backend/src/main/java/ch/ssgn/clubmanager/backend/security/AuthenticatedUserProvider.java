package ch.ssgn.clubmanager.backend.security;

import ch.ssgn.clubmanager.backend.entity.Role;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import ch.ssgn.clubmanager.backend.repository.UserAccountRepository;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Provides methods to access the currently authenticated user and their roles.
 */
@Component
public class AuthenticatedUserProvider {

    private static final Logger LOGGER = LoggerFactory.getLogger(AuthenticatedUserProvider.class);
    private final UserAccountRepository userAccountRepository;

    public AuthenticatedUserProvider(UserAccountRepository userAccountRepository) {
        this.userAccountRepository = userAccountRepository;
    }

    /**
     * Returns true if the current user has the given role.
     */
    public boolean hasRole(Role role) {
        Authentication auth = getAuthentication();

        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_" + role.name()));
    }

    /**
     * Returns the UserAccount of the current JWT.
     */
    public UserAccount getCurrentUserAccount() {
        Jwt jwt = getJwt();
        UUID userId = extractUserId(jwt);
        return userAccountRepository
                .findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_ACCOUNT_NOT_FOUND));
    }

    /**
     * Returns the current authentication.
     *
     * @return the current authentication
     */
    private Authentication getAuthentication() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken)) {
            throw new ApiException(ErrorCode.AUTHENTICATION_REQUIRED);
        }
        return authentication;
    }

    /**
     * Returns the JWT from the current authentication.
     *
     * @return the JWT
     */
    private Jwt getJwt() {
        return ((JwtAuthenticationToken) getAuthentication()).getToken();
    }

    /**
     * Extracts the user ID from the JWT.
     *
     * @param jwt the JWT
     * @return the user ID
     */
    private UUID extractUserId(Jwt jwt) {
        String claim = jwt.getClaimAsString(JwtClaimNames.USER_ID);
        if (claim == null || claim.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_ACCESS_TOKEN);
        }
        try {
            return UUID.fromString(claim);
        } catch (IllegalArgumentException ex) {
            LOGGER.error("Invalid user ID in JWT: {}", claim, ex);
            throw new ApiException(ErrorCode.INVALID_ACCESS_TOKEN);
        }
    }
}
