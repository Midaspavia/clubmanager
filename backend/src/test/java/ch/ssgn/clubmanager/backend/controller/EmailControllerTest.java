package ch.ssgn.clubmanager.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.ssgn.clubmanager.backend.entity.Member;
import ch.ssgn.clubmanager.backend.entity.Role;
import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import ch.ssgn.clubmanager.backend.model.EmailDto;
import ch.ssgn.clubmanager.backend.security.TestAuthHelper;
import ch.ssgn.clubmanager.backend.service.EmailService;
import jakarta.transaction.Transactional;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentMatchers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EmailControllerTest {

    private static final String EMAIL_ENDPOINT = "/communication/email";
    private static final UUID RECEIVER_MEMBER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final String VALID_PAYLOAD = """
        {
          "receiver_members": ["11111111-1111-1111-1111-111111111111"],
          "receiver_groups": [],
          "receiver_events": [],
          "reply_to_email": "reply@example.com",
          "subject": "Club update",
          "body": "Hello team!"
        }
        """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EmailService emailService;

    @Autowired
    private TestAuthHelper testAuthHelper;

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "TRAINER"})
    @Transactional
    void sendEmail_returnsOkAndDelegates_whenAuthenticatedWithAllowedRole(String role) throws Exception {
        mockMvc.perform(post(EMAIL_ENDPOINT)
                        .with(testAuthHelper.authenticatedJwt(Role.valueOf(role)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_PAYLOAD))
                .andExpect(status().isOk());

        verify(emailService).createEmail(any(EmailDto.class), any(Member.class), anyBoolean());
    }

    @Test
    @Transactional
    void sendEmail_returnsForbidden_whenRoleIsNotAllowed() throws Exception {
        mockMvc.perform(post(EMAIL_ENDPOINT)
                        .with(testAuthHelper.authenticatedJwt(Role.MEMBER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_PAYLOAD))
                .andExpect(status().isForbidden());
    }

    @Test
    @Transactional
    void sendEmail_returnsUnauthorized_whenNoJwtIsProvided() throws Exception {
        mockMvc.perform(post(EMAIL_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_PAYLOAD))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Transactional
    void sendEmail_returnsBadRequest_whenEmailServiceRejectsRequest() throws Exception {
        doThrow(new ApiException(ErrorCode.EMAIL_SUBJECT_NULL))
                .when(emailService)
                .createEmail(any(EmailDto.class), any(Member.class), eq(true));

        mockMvc.perform(post(EMAIL_ENDPOINT)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_PAYLOAD))
                .andExpect(status().isBadRequest());
    }

    @Test
    @Transactional
    void sendEmail_passesMappedPayloadToService_whenRequestIsValid() throws Exception {
        mockMvc.perform(post(EMAIL_ENDPOINT)
                        .with(testAuthHelper.authenticatedJwt(Role.TRAINER))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_PAYLOAD))
                .andExpect(status().isOk());

        verify(emailService)
                .createEmail(
                        ArgumentMatchers.argThat(dto -> dto != null
                                && dto.getReplyToEmail().equals("reply@example.com")
                                && dto.getSubject().equals("Club update")
                                && dto.getBody().equals("Hello team!")
                                && dto.getReceiverMembers().equals(List.of(RECEIVER_MEMBER_ID))
                                && dto.getReceiverGroups().isEmpty()
                                && dto.getReceiverEvents().isEmpty()),
                        any(Member.class),
                        eq(false));
    }
}
