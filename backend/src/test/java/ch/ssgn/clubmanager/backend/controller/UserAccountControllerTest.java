package ch.ssgn.clubmanager.backend.controller;

import static ch.ssgn.clubmanager.backend.security.SecurityConfig.sha256;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.ssgn.clubmanager.backend.entity.PasswordResetToken;
import ch.ssgn.clubmanager.backend.entity.Role;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import ch.ssgn.clubmanager.backend.repository.FailedLoginRepository;
import ch.ssgn.clubmanager.backend.repository.PasswordResetTokenRepository;
import ch.ssgn.clubmanager.backend.repository.UserAccountRepository;
import ch.ssgn.clubmanager.backend.security.TestAuthHelper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UserAccountControllerTest {

    private static final String LOGIN_URL = "/login/";
    private static final String FIRST_ADMIN_URL = "/first-admin/";
    private static final String REFRESH_URL = "/refresh/";
    private static final String LOGOUT_URL = "/logout/";
    private static final String VALID_EMAIL = "john.basic@example.com";
    private static final String VALID_PASSWORD = "test";
    private static final String JWT_PATTERN = "^[^.]+\\.[^.]+\\.[^.]+$";
    private static final String PASSWORD_CHANGE_URL = "/password/change/";
    private static final String PASSWORD_RESET_URL = "/password/reset/";
    private static final Instant THIRTY_MINUTES_AGO = Instant.now().minus(Duration.ofMinutes(30));

    @Autowired
    private TestAuthHelper testAuthHelper;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private FailedLoginRepository failedLoginRepository;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @PersistenceContext
    private EntityManager entityManager;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void ensureKnownLoginPasswordIsEncoded() {
        userAccountRepository.findByEmail(VALID_EMAIL).ifPresent((UserAccount user) -> {
            user.setPasswordHash(passwordEncoder.encode(VALID_PASSWORD));
            userAccountRepository.save(user);
        });
    }

    @Test
    void login_returnsTwoJwtTokens_whenUserExists() throws Exception {
        mockMvc.perform(post(LOGIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload(VALID_EMAIL, VALID_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.accessToken").value(org.hamcrest.Matchers.matchesPattern(JWT_PATTERN)))
                .andExpect(jsonPath("$.refreshToken").value(org.hamcrest.Matchers.matchesPattern(JWT_PATTERN)));
    }

    @Test
    void login_returnsUnauthorized_whenUserDoesNotExist() throws Exception {
        mockMvc.perform(post(LOGIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload("unknown@example.com", "password")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void login_returnsUnauthorizedWithNoUserInSystemError_whenNoUsersExist() throws Exception {
        jdbcTemplate.execute("TRUNCATE TABLE member, user_account CASCADE");
        entityManager.clear();

        mockMvc.perform(post(LOGIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload("nobody@example.com", "password")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.NO_USER_IN_SYSTEM.code()))
                .andExpect(jsonPath("$.message").value(ErrorCode.NO_USER_IN_SYSTEM.message()));
    }

    @Test
    void checkFirstAdminExists_returnsFalse_whenNoAdminExists() throws Exception {
        userAccountRepository.findAll().stream()
                .filter((UserAccount userAccount) -> userAccount.getRole() == Role.ADMIN)
                .forEach((UserAccount userAccount) -> userAccount.setRole(Role.MEMBER));
        userAccountRepository.flush();
        entityManager.clear();

        mockMvc.perform(get(FIRST_ADMIN_URL))
                .andExpect(status().isOk())
                .andExpect(content().string("false"));
    }

    @Test
    void checkFirstAdminExists_returnsTrue_whenAdminExists() throws Exception {
        mockMvc.perform(get(FIRST_ADMIN_URL))
                .andExpect(status().isOk())
                .andExpect(content().string("true"));
    }

    @Test
    void createFirstAdmin_throwsException_whenPasswortTooWeak() throws Exception {
        userAccountRepository.findAll().stream()
                .filter((UserAccount userAccount) -> userAccount.getRole() == Role.ADMIN)
                .forEach((UserAccount userAccount) -> userAccount.setRole(Role.MEMBER));
        userAccountRepository.flush();
        entityManager.clear();
        assertFalse(userAccountRepository.existsByRole(Role.ADMIN));

        String payload = """
            {
              "member": {
                "firstName": "Ada",
                "lastName": "Admin",
                "email": "weak.password@example.com"
              },
              "password": "1234"
            }
            """;

        mockMvc.perform(post(FIRST_ADMIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value(ErrorCode.WEAK_PASSWORD.code()))
                .andExpect(jsonPath("$.message").value(ErrorCode.WEAK_PASSWORD.message()));

        assertFalse(userAccountRepository.existsByEmail("weak.password@example.com"));
    }

    @Test
    void createFirstAdmin_returnsCreated_whenNoAdminExists() throws Exception {
        userAccountRepository.findAll().stream()
                .filter((UserAccount userAccount) -> userAccount.getRole() == Role.ADMIN)
                .forEach((UserAccount userAccount) -> userAccount.setRole(Role.MEMBER));
        userAccountRepository.flush();
        entityManager.clear();
        assertFalse(userAccountRepository.existsByRole(Role.ADMIN));

        mockMvc.perform(post(FIRST_ADMIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(firstAdminPayload("first.admin@example.com")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.firstName").value("Ada"))
                .andExpect(jsonPath("$.lastName").value("Admin"))
                .andExpect(jsonPath("$.email").value("first.admin@example.com"));

        UserAccount createdAdmin =
                userAccountRepository.findByEmail("first.admin@example.com").orElseThrow();
        assertEquals(Role.ADMIN, createdAdmin.getRole());
    }

    @Test
    void createFirstAdmin_returnsConflict_whenAdminAlreadyExists() throws Exception {
        mockMvc.perform(post(FIRST_ADMIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(firstAdminPayload("another.admin@example.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.ADMIN_ALREADY_CREATED.code()))
                .andExpect(jsonPath("$.message").value(ErrorCode.ADMIN_ALREADY_CREATED.message()));
    }

    @Test
    void refresh_returnsNewTokenPair_whenRefreshTokenIsValid() throws Exception {
        TokenResponse tokenResponse = loginAndExtractTokens();

        MvcResult refreshResult = mockMvc.perform(post(REFRESH_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshPayload(tokenResponse.refreshToken())))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andReturn();

        JsonNode refreshBody = objectMapper.readTree(refreshResult.getResponse().getContentAsString());
        String newRefreshToken = refreshBody.get("refreshToken").asText();

        assertFalse(newRefreshToken.isBlank(), "Refresh token should not be blank");
        assertNotEquals(tokenResponse.refreshToken(), newRefreshToken, "Refresh token should be rotated");
    }

    @Test
    void refresh_returnsUnauthorized_whenRefreshTokenWasRevoked() throws Exception {
        TokenResponse tokenResponse = loginAndExtractTokens();

        mockMvc.perform(post(LOGOUT_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshPayload(tokenResponse.refreshToken())))
                .andExpect(status().isNoContent());

        mockMvc.perform(post(REFRESH_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshPayload(tokenResponse.refreshToken())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refresh_returnsUnauthorized_whenRefreshTokenIsInvalid() throws Exception {
        String refreshPayload = """
            {
              "refreshToken": "invalid-refresh-token"
            }
            """;

        MvcResult result = mockMvc.perform(
                        post(REFRESH_URL).content(refreshPayload).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized())
                .andReturn();

        String responseBody = result.getResponse().getContentAsString();
        if (!responseBody.isBlank()) {
            JsonNode responseJson = objectMapper.readTree(responseBody);
            assertFalse(responseJson.has("accessToken"), "accessToken should not be present");
            assertFalse(responseJson.has("refreshToken"), "refreshToken should not be present");
        }
    }

    @Test
    void logout_returnsNoContent_whenRefreshTokenProvided() throws Exception {
        TokenResponse tokenResponse = loginAndExtractTokens();

        mockMvc.perform(post(LOGOUT_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(refreshPayload(tokenResponse.refreshToken())))
                .andExpect(status().isNoContent());
    }

    @Test
    void resetPassword_returnsNoContent_whenEmailExists() throws Exception {
        String payload = """
            {
              "email": "%s"
            }
            """.formatted(VALID_EMAIL);

        mockMvc.perform(post(PASSWORD_RESET_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isNoContent());
    }

    @Test
    void resetPassword_returnsNoContent_whenEmailDoesNotExist() throws Exception {
        String payload = """
            {
              "email": "nonexistent@example.com"
            }
            """;

        mockMvc.perform(post(PASSWORD_RESET_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isNoContent());
    }

    @Test
    void changePasswordOldPassword_returnsNoContent_whenOldPasswordIsCorrect() throws Exception {
        UUID userId = userAccountRepository.findByEmail(VALID_EMAIL).get().getId();

        String payload = """
            {
              "old_password": "%s",
              "new_password": "Aa1!newValidPass123"
            }
            """.formatted(VALID_PASSWORD);

        mockMvc.perform(post(PASSWORD_CHANGE_URL + userId)
                        .with(testAuthHelper.authenticatedJwt(userId, Role.MEMBER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isNoContent());

        userAccountRepository.findByEmail(VALID_EMAIL).ifPresent((UserAccount user) -> {
            user.setPasswordHash(passwordEncoder.encode(VALID_PASSWORD));
            userAccountRepository.save(user);
        });
    }

    @Test
    void changePasswordOldPassword_returnsUnauthorized_whenUserIsNotAuthenticated() throws Exception {
        String payload = """
            {
              "old_password": "OldPass123!",
              "new_password": "Aa1!newValidPass123"
            }
            """;

        mockMvc.perform(post(PASSWORD_CHANGE_URL + UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void changePasswordOldPassword_returnsUnauthorized_whenOldPasswordIsWrong() throws Exception {
        UUID userId = userAccountRepository.findByEmail(VALID_EMAIL).get().getId();

        String payload = """
            {
              "old_password": "WrongPassword123!",
              "new_password": "Aa1!newValidPass123"
            }
            """;

        mockMvc.perform(post(PASSWORD_CHANGE_URL + userId)
                        .with(testAuthHelper.authenticatedJwt(userId, Role.MEMBER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void changePasswordOldPassword_returnsException_whenChangingPasswordForOtherUser() throws Exception {
        String payload = """
            {
              "old_password": "OldPass123!",
              "new_password": "Aa1!newValidPass123"
            }
            """;

        mockMvc.perform(post(PASSWORD_CHANGE_URL + TestAuthHelper.BASIC_MEMBER_ID)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden());
    }

    @Test
    void login_logsFailedAttemptsUserAccount() throws Exception {
        long initialElements = failedLoginRepository.countByUserAccountAndTimestampAfter(null, THIRTY_MINUTES_AGO);
        mockMvc.perform(post(LOGIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload("unknown@example.com", "password")))
                .andExpect(status().isUnauthorized());

        long currentElements = failedLoginRepository.countByUserAccountAndTimestampAfter(null, THIRTY_MINUTES_AGO);
        assertNotEquals(initialElements, currentElements, "Failed login attempt should be logged");
        assertEquals(1, currentElements, "Exactly one failed login attempt should be logged");
    }

    @Test
    void login_logsFailedAttemptsIPAddress() throws Exception {
        String remoteAddress = "192.168.1.1";

        long initialElements =
                failedLoginRepository.countByIpAddressAndTimestampAfter(remoteAddress, THIRTY_MINUTES_AGO);
        mockMvc.perform(post(LOGIN_URL)
                        .with((MockHttpServletRequest request) -> {
                            request.setRemoteAddr(remoteAddress);
                            return request;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload("unknown@example.com", "password")))
                .andExpect(status().isUnauthorized());

        long currentElements =
                failedLoginRepository.countByIpAddressAndTimestampAfter(remoteAddress, THIRTY_MINUTES_AGO);
        assertEquals(1, currentElements, "Exactly one failed login attempt should be logged");
        assertNotEquals(initialElements, currentElements, "Failed login attempt should be logged");
    }

    @Test
    void login_failsOnTooManyRequests() throws Exception {
        String localhost = "127.0.0.1";

        for (int i = 0; i < 7; i++) {
            mockMvc.perform(post(LOGIN_URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginPayload("unknown@example.com", "password")))
                    .andExpect(status().isUnauthorized());
        }
        // We reached the request limit, the next request should be blocked
        mockMvc.perform(post(LOGIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload("unknown@example.com", "password")))
                .andExpect(status().isTooManyRequests());

        // Another IP should still work
        mockMvc.perform(post(LOGIN_URL)
                        .with((MockHttpServletRequest request) -> {
                            request.setRemoteAddr("192.168.1.1");
                            return request;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload("unknown@example.com", "password")))
                .andExpect(status().isUnauthorized());

        long currentElements = failedLoginRepository.countByIpAddressAndTimestampAfter(localhost, THIRTY_MINUTES_AGO);
        assertEquals(7, currentElements, "All failed login attempts should be logged");
    }

    private TokenResponse loginAndExtractTokens() throws Exception {
        MvcResult loginResult = mockMvc.perform(post(LOGIN_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginPayload(VALID_EMAIL, VALID_PASSWORD)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode loginBody = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        return new TokenResponse(
                loginBody.get("accessToken").asText(),
                loginBody.get("refreshToken").asText());
    }

    @Test
    void changePasswordResetToken_returnsOk_whenTokenIsValid() throws Exception {
        UserAccount user = userAccountRepository.findByEmail(VALID_EMAIL).orElseThrow();

        String rawToken = "valid-reset-token-" + UUID.randomUUID();
        String tokenHash = sha256(rawToken);
        PasswordResetToken passwordResetToken =
                new PasswordResetToken(user, Instant.now().plusSeconds(3600), tokenHash);
        passwordResetTokenRepository.save(passwordResetToken);
        String payload = """
            {
              "password_reset_token": "%s",
              "new_password": "Aa1!newValidPass123"
            }
            """.formatted(rawToken); // IMPORTANT: raw token here
        mockMvc.perform(post(PASSWORD_CHANGE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk());
    }

    @Test
    void changePasswordResetToken_returnsUnauthorized_whenTokenIsInvalid() throws Exception {
        String payload = """
            {
              "password_reset_token": "invalid-token-12345",
              "new_password": "Aa1!newValidPass123"
            }
            """;

        mockMvc.perform(post(PASSWORD_CHANGE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void revokeResetPassword_returnsNotFound_whenUserIdDoesNotExist() throws Exception {
        UUID nonExistentUserId = UUID.fromString("00000000-0000-0000-0000-000000000000");

        mockMvc.perform(post(PASSWORD_RESET_URL + nonExistentUserId).with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isNotFound());
    }

    @Test
    void revokeResetPassword_returnsForbidden_whenUserIsNotAdmin() throws Exception {
        UUID userId = userAccountRepository.findByEmail(VALID_EMAIL).get().getId();

        mockMvc.perform(post(PASSWORD_RESET_URL + userId).with(testAuthHelper.authenticatedJwt(Role.TRAINER)))
                .andExpect(status().isForbidden());
    }

    @Test
    void revokeResetPassword_asAdmin_clearsPasswordAndInitiatesReset() throws Exception {
        UserAccount user = userAccountRepository.findByEmail(VALID_EMAIL).orElseThrow();
        UUID userId = user.getId();

        mockMvc.perform(post(PASSWORD_RESET_URL + userId).with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isNoContent());

        UserAccount reloaded = userAccountRepository.findById(userId).orElseThrow();
        assertEquals("", reloaded.getPasswordHash(), "Password hash should be cleared");
    }

    @Test
    void requestEmailChange_returnsNoContent_forOwnAccount() throws Exception {
        String payload = """
            {
              "newEmail": "newemail@example.com"
            }
            """;

        mockMvc.perform(post("/email/change/request/{id}", TestAuthHelper.ADMIN_MEMBER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN))
                        .content(payload))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/email/change/request/{id}", TestAuthHelper.TRAINER_MEMBER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.TRAINER))
                        .content(payload))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/email/change/request/{id}", TestAuthHelper.BASIC_MEMBER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.MEMBER))
                        .content(payload))
                .andExpect(status().isNoContent());
    }

    @Test
    void requestEmailChange_returnsForbidden_whenNotOwnAccount() throws Exception {
        String payload = """
            {
              "newEmail": "newemail@example.com"
            }
            """;

        mockMvc.perform(post("/email/change/request/{id}", TestAuthHelper.ADMIN_MEMBER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.MEMBER))
                        .content(payload))
                .andExpect(status().isForbidden());
    }

    private static String loginPayload(String email, String password) {
        return String.format("{\"email\":\"%s\",\"password\":\"%s\"}", email, password);
    }

    private static String refreshPayload(String refreshToken) {
        return String.format("{\"refreshToken\":\"%s\"}", refreshToken);
    }

    private static String firstAdminPayload(String email) {
        return """
            {
              "member": {
                "firstName": "Ada",
                "lastName": "Admin",
                "email": "%s"
              },
              "password": "Aa1!validPass123"
            }
            """.formatted(email);
    }

    private record TokenResponse(String accessToken, String refreshToken) {}
}
