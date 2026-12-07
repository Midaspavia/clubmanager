package ch.ssgn.clubmanager.backend.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import ch.ssgn.clubmanager.backend.entity.Role;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import ch.ssgn.clubmanager.backend.repository.UserAccountRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

@ExtendWith(MockitoExtension.class)
class AuthenticatedUserProviderTest {

    @Mock
    private UserAccountRepository userAccountRepository;

    @InjectMocks
    private AuthenticatedUserProvider authenticatedUserProvider;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void hasRole_returnsTrue_whenRoleMatches() {
        setAuthentication(jwtAuth(Role.ADMIN));

        assertThat(authenticatedUserProvider.hasRole(Role.ADMIN)).isTrue();
    }

    @Test
    void hasRole_returnsFalse_whenRoleDoesNotMatch() {
        setAuthentication(jwtAuth(Role.TRAINER));

        assertThat(authenticatedUserProvider.hasRole(Role.ADMIN)).isFalse();
    }

    @Test
    void hasRole_throwsUnauthorized_whenNoJwtAuthenticationIsPresent() {
        setAuthentication(new UsernamePasswordAuthenticationToken("user", "pass"));

        assertThatThrownBy(() -> authenticatedUserProvider.hasRole(Role.ADMIN))
                .isInstanceOf(ApiException.class)
                .satisfies((Throwable ex) ->
                        assertThat(((ApiException) ex).getErrorCode()).isEqualTo(ErrorCode.AUTHENTICATION_REQUIRED));
    }

    @Test
    void getCurrentUserAccount_returnsUserAccount_whenTokenContainsValidUserId() {
        UUID userId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UserAccount userAccount = new UserAccount();
        setAuthentication(jwtAuth(Role.ADMIN, userId));

        when(userAccountRepository.findById(userId)).thenReturn(Optional.of(userAccount));

        assertThat(authenticatedUserProvider.getCurrentUserAccount()).isSameAs(userAccount);
    }

    @Test
    void getCurrentUserAccount_throwsUnauthorized_whenUserAccountIsMissing() {
        UUID userId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        setAuthentication(jwtAuth(Role.ADMIN, userId));

        when(userAccountRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authenticatedUserProvider.getCurrentUserAccount())
                .isInstanceOf(ApiException.class)
                .satisfies((Throwable ex) ->
                        assertThat(((ApiException) ex).getErrorCode()).isEqualTo(ErrorCode.USER_ACCOUNT_NOT_FOUND));
    }

    @Test
    void getCurrentUserAccount_throwsUnauthorized_whenUserIdClaimIsBlank() {
        setAuthentication(jwtAuthWithClaim(JwtClaimNames.USER_ID, "   "));

        assertThatThrownBy(() -> authenticatedUserProvider.getCurrentUserAccount())
                .isInstanceOf(ApiException.class)
                .satisfies((Throwable ex) ->
                        assertThat(((ApiException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_ACCESS_TOKEN));
    }

    @Test
    void getCurrentUserAccount_throwsUnauthorizedAndPreservesCause_whenUserIdClaimIsInvalid() {
        setAuthentication(jwtAuthWithClaim(JwtClaimNames.USER_ID, "not-a-uuid"));

        assertThatThrownBy(() -> authenticatedUserProvider.getCurrentUserAccount())
                .isInstanceOf(ApiException.class)
                .satisfies((Throwable ex) ->
                        assertThat(((ApiException) ex).getErrorCode()).isEqualTo(ErrorCode.INVALID_ACCESS_TOKEN));
    }

    @Test
    void getCurrentUserAccount_throwsUnauthorized_whenAuthenticationIsNotJwt() {
        setAuthentication(new UsernamePasswordAuthenticationToken("user", "pass"));

        assertThatThrownBy(() -> authenticatedUserProvider.getCurrentUserAccount())
                .isInstanceOf(ApiException.class)
                .satisfies(ex ->
                        assertThat(((ApiException) ex).getErrorCode()).isEqualTo(ErrorCode.AUTHENTICATION_REQUIRED));
    }

    @Test
    void getCurrentUserAccount_throwsUnauthorized_whenUserIdClaimIsMissing() {
        setAuthentication(new JwtAuthenticationToken(
                jwtWithClaims(Map.of("sub", "test-user")), List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
        ApiException exception =
                assertThrows(ApiException.class, () -> authenticatedUserProvider.getCurrentUserAccount());
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INVALID_ACCESS_TOKEN);
    }

    private void setAuthentication(Authentication authentication) {
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private JwtAuthenticationToken jwtAuth(Role role) {
        return jwtAuth(role, UUID.fromString("11111111-1111-1111-1111-111111111111"));
    }

    private JwtAuthenticationToken jwtAuth(Role role, UUID userId) {
        return new JwtAuthenticationToken(
                jwtWithClaims(Map.of(JwtClaimNames.USER_ID, userId.toString())),
                List.of(new SimpleGrantedAuthority("ROLE_" + role.name())));
    }

    private JwtAuthenticationToken jwtAuthWithClaim(String claimName, String claimValue) {
        return new JwtAuthenticationToken(
                jwtWithClaims(Map.of(claimName, claimValue)), List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    private Jwt jwtWithClaims(Map<String, Object> claims) {
        Instant now = Instant.now();
        return new Jwt("token", now, now.plusSeconds(300), Map.of("alg", "none"), claims);
    }
}
