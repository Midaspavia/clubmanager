package ch.ssgn.clubmanager.backend.security;

import ch.ssgn.clubmanager.backend.entity.Role;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.repository.UserAccountRepository;
import ch.ssgn.clubmanager.backend.service.JWTTokenService;
import java.util.UUID;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Helper class for testing authentication.
 */
@Component
public class TestAuthHelper {

    public static final UUID ADMIN_MEMBER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    public static final UUID TRAINER_MEMBER_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");
    public static final UUID BASIC_MEMBER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID NONE_MEMBER_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");

    private final JWTTokenService tokenService;
    private final UserAccountRepository userAccountRepository;

    /**
     * Constructor for TestAuthHelper.
     * @param tokenService the service for generating JWT tokens
     * @param userAccountRepository the repository for userAccount entities
     */
    public TestAuthHelper(JWTTokenService tokenService, UserAccountRepository userAccountRepository) {
        this.tokenService = tokenService;
        this.userAccountRepository = userAccountRepository;
    }

    /**
     * Creates a request post-processor that adds an Authorization header with a JWT token for a user
     * with the specified role. This can be used to simulate authenticated requests in tests.
     *
     * @param role the role to assign to the user for generating the JWT token
     * @return a RequestPostProcessor that injects the Authorization header with a JWT token
     */
    public RequestPostProcessor authenticatedJwt(Role role) {
        UUID fixedId =
                switch (role) {
                    case ADMIN -> ADMIN_MEMBER_ID;
                    case TRAINER -> TRAINER_MEMBER_ID;
                    case MEMBER -> BASIC_MEMBER_ID;
                    case NONE -> NONE_MEMBER_ID;
                };
        return authenticatedJwt(fixedId, role);
    }

    public RequestPostProcessor authenticatedJwt(UUID userAccountId, Role role) {
        UserAccount userAccount = userAccountRepository.findById(userAccountId).orElseThrow();
        userAccount.setRole(role);
        userAccountRepository.saveAndFlush(userAccount);

        String token = tokenService.generateAccessToken(userAccount);

        return (MockHttpServletRequest request) -> {
            request.addHeader("Authorization", "Bearer " + token);
            return request;
        };
    }
}
