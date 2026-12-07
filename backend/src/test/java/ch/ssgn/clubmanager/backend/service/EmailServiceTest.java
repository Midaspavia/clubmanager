package ch.ssgn.clubmanager.backend.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.ssgn.clubmanager.backend.entity.Email;
import ch.ssgn.clubmanager.backend.entity.EmailAttachment;
import ch.ssgn.clubmanager.backend.entity.Event;
import ch.ssgn.clubmanager.backend.entity.EventEntry;
import ch.ssgn.clubmanager.backend.entity.EventParticipationStatus;
import ch.ssgn.clubmanager.backend.entity.Group;
import ch.ssgn.clubmanager.backend.entity.GroupMember;
import ch.ssgn.clubmanager.backend.entity.Member;
import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import ch.ssgn.clubmanager.backend.model.AttachmentDto;
import ch.ssgn.clubmanager.backend.model.CalendarInviteDto;
import ch.ssgn.clubmanager.backend.model.EmailDto;
import ch.ssgn.clubmanager.backend.repository.EmailAttachmentRepository;
import ch.ssgn.clubmanager.backend.repository.EmailRepository;
import ch.ssgn.clubmanager.backend.repository.EventRepository;
import ch.ssgn.clubmanager.backend.repository.GroupRepository;
import ch.ssgn.clubmanager.backend.repository.MemberRepository;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.io.UnsupportedEncodingException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.invocation.InvocationOnMock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.test.util.ReflectionTestUtils;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EmailServiceTest {
    private static final String CLUB_NAME = "Verein";
    private static final String TEST_DOMAIN = "https://test.ch";

    @Mock
    private JavaMailSender javaMailSender;

    @Mock
    private EmailRepository emailRepository;

    @Mock
    private EmailAttachmentRepository emailAttachmentRepository;

    @Mock
    private MimeMessage mimeMessage;

    private final ResourceBundleMessageSource messageSource = createMessageSource();

    private TemplateEngine templateEngine = createTemplateEngine("templates/");

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private GroupRepository groupRepository;

    @Mock
    private EmailService asyncSelf;

    @Mock
    private EventRepository eventRepository;

    private EmailService emailService;

    private Member sendMember;
    private Member tmpMember;

    private Email email;
    private UUID emailId;

    private Member sender;
    private Member recipient;
    private Member guardian;
    private Member child;

    @BeforeEach
    void setup() {
        emailService = new EmailService(
                emailRepository,
                emailAttachmentRepository,
                javaMailSender,
                "test@clubmanager.local",
                CLUB_NAME,
                TEST_DOMAIN,
                messageSource,
                templateEngine,
                memberRepository,
                groupRepository,
                eventRepository,
                asyncSelf);
        sender = new Member("FirstName", "LastName", "sender@test.com");
        recipient = new Member("FirstName", "LastName", "recipient@test.com");
        guardian = new Member("Parent", "Doe", "parent@test.com");
        child = new Member("John", "Doe", "child@test.com");
        email = new Email(recipient, sender, "Test Subject", "<b>html</b>", "text body", null);
        emailId = UUID.randomUUID();
        ReflectionTestUtils.setField(email, "id", emailId);

        // Ensure javaMailSender.createMimeMessage() returns the mocked mimeMessage to avoid NPE
        when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);

        // Default behaviour: when saving an Email, make findById(email.getId()) return it
        // Use lenient stub to avoid unnecessary stubbing errors from Mockito extension
        // and make the answer null-safe in case save(null) is invoked by tests.
        org.mockito.Mockito.lenient().when(emailRepository.save(any())).thenAnswer((InvocationOnMock inv) -> {
            Email saved = inv.getArgument(0);
            if (saved == null) return null;
            if (saved.getId() == null) {
                ReflectionTestUtils.setField(saved, "id", UUID.randomUUID());
            }
            when(emailRepository.findById(saved.getId())).thenReturn(Optional.of(saved));
            return saved;
        });

        org.mockito.Mockito.lenient()
                .when(asyncSelf.saveEmail(any(Email.class)))
                .thenAnswer((InvocationOnMock inv) -> {
                    Email saved = inv.getArgument(0);
                    return emailService.saveEmail(saved);
                });
    }

    private void setupMembers() {
        sendMember = mock(Member.class);
        GroupMember senderGroupMember = mock(GroupMember.class);
        Group senderGroup = mock(Group.class);
        when(senderGroupMember.isGroupLeader()).thenReturn(true);
        when(senderGroupMember.getGroup()).thenReturn(senderGroup);
        when(sendMember.getGroupMemberships()).thenReturn(List.of(senderGroupMember));
        // Ensure mocked members have an email to avoid MimeMessageHelper.setTo(null)
        when(sendMember.getEmail()).thenReturn("sender@mock.local");

        tmpMember = mock(Member.class);
        GroupMember tmpGroupMember = mock(GroupMember.class);
        when(tmpGroupMember.getGroup()).thenReturn(senderGroup);
        when(tmpMember.getGroupMemberships()).thenReturn(List.of(tmpGroupMember));
        when(tmpMember.getEmail()).thenReturn("tmp@mock.local");
    }

    private void ensureMemberHasEmail(Member m) {
        if (m == null) {
            return;
        }
        try {
            when(m.getEmail()).thenReturn("mock-" + UUID.randomUUID() + "@mock.local");
        } catch (Exception ignored) {
            // ignore if not a mock
        }
    }

    private static ResourceBundleMessageSource createMessageSource() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("messages");
        source.setDefaultEncoding("UTF-8");
        return source;
    }

    private TemplateEngine createTemplateEngine(String prefix) {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix(prefix);
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");
        resolver.setCacheable(false);

        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);
        engine.setTemplateEngineMessageSource(messageSource);
        return engine;
    }

    /**
     * Verify successful email sending.
     */
    @Test
    void testSendEmailSuccess() {
        LocalDateTime before = LocalDateTime.now();
        when(emailRepository.findById(emailId)).thenReturn(Optional.of(email));
        when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);
        emailService.sendEmail(emailId);
        verify(javaMailSender).send(mimeMessage);
        verify(emailRepository).save(email);
        assertTrue(
                before.isBefore(email.getSentDate()) || before.isEqual(email.getSentDate()),
                "Sent Date should be after before timestamp.");
    }

    /**
     * Verify behavior when email does not exist.
     */
    @Test
    void testSendEmailEmailNotFound() {
        when(emailRepository.findById(emailId)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> emailService.sendEmail(emailId));
    }

    /**
     * Verify that attachments are deleted after sending.
     */
    @Test
    void testSendEmailAttachment() {
        EmailAttachment attachment = new EmailAttachment("test.txt", "text/plain", "test".getBytes(), email);
        when(emailRepository.findById(emailId)).thenReturn(Optional.of(email));
        when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);
        Email emailSpy = spy(email);
        when(emailRepository.findById(emailId)).thenReturn(Optional.of(emailSpy));
        when(emailSpy.getAttachments()).thenReturn(List.of(attachment));
        emailService.sendEmail(emailId);
        verify(emailAttachmentRepository).save(attachment);
        assertNull(attachment.getData(), "Data should be deleted after sending.");
    }

    /**
     * Verify that the error message is set when the email building fails.
     */
    @Test
    void testSendEmailMessagingException() {
        when(emailRepository.findById(emailId)).thenReturn(Optional.of(email));
        try (MockedConstruction<MimeMessageHelper> ignored = mockConstruction(
                MimeMessageHelper.class, (MimeMessageHelper mock, MockedConstruction.Context context) -> doThrow(
                                new MessagingException("MessagingException"))
                        .when(mock)
                        .setSubject(any()))) {
            emailService.sendEmail(emailId);
        }
        verify(javaMailSender, never()).send((MimeMessage) any());
        assertEquals("MessagingException", email.getErrorMessage());
    }

    /**
     * Verify that the email is not sent when the email address encoding fails.
     */
    @Test
    void testSendEmailUnsupportedEncodingException() {
        when(emailRepository.findById(emailId)).thenReturn(Optional.of(email));
        try (MockedConstruction<MimeMessageHelper> ignored = mockConstruction(
                MimeMessageHelper.class, (MimeMessageHelper mock, MockedConstruction.Context context) -> doThrow(
                                new UnsupportedEncodingException("EncodingError"))
                        .when(mock)
                        .setFrom(anyString(), anyString()))) {
            emailService.sendEmail(emailId);
        }
        verify(javaMailSender, never()).send((MimeMessage) any());
        assertEquals("EncodingError", email.getErrorMessage());
    }

    @Test
    void saveEmail_validInput() {
        when(emailRepository.save(any(Email.class))).thenReturn(email);
        when(emailAttachmentRepository.saveAll(any())).thenReturn(List.of());

        Email savedEmail = emailService.saveEmail(email);

        assertEquals(email, savedEmail);
        verify(emailRepository).save(email);
        verify(emailAttachmentRepository).saveAll(email.getAttachments());
    }

    @Test
    void saveEmail_nullEmail_throwException() {
        assertThrows(ApiException.class, () -> emailService.saveEmail(null));
        verify(emailRepository, never()).save(any(Email.class));
        verify(emailAttachmentRepository, never()).saveAll(any());
    }

    @Test
    void create_withGuardian_createsNotificationEmailContainingPortalLinkAndNames() {

        emailService.createGuardianNotificationEmail(child, guardian);

        ArgumentCaptor<Email> captor = ArgumentCaptor.forClass(Email.class);
        verify(emailRepository, times(1)).save(captor.capture());
        Email created = captor.getValue();

        assertNotNull(created);
        assertEquals(guardian.getEmail(), created.getRecipientEmailAddress());
        assertEquals(child, created.getSender());
        assertTrue(created.getSubject().contains("Vormund"), "Message should mention guardian assignment");
        assertTrue(created.getHtmlBody().contains("Parent Doe"), "Rendered HTML should contain guardian name");
        assertTrue(created.getHtmlBody().contains("John Doe"), "Rendered HTML should contain member name");
        assertTrue(created.getHtmlBody().contains(CLUB_NAME), "Rendered HTML should contain club name");
        assertFalse(created.getHtmlBody().contains("th:text"), "Rendered HTML must not contain Thymeleaf attributes");
    }

    @Test
    void create_withGuardianAndMissingTemplate_throwsMeaningfulException() {
        templateEngine = createTemplateEngine("templates/missing/"); // Point to a non-existing template directory
        EmailService serviceWithMissingTemplate = new EmailService(
                emailRepository,
                emailAttachmentRepository,
                javaMailSender,
                "dontcare@test.com",
                CLUB_NAME,
                TEST_DOMAIN,
                messageSource,
                templateEngine,
                memberRepository,
                groupRepository,
                eventRepository,
                null);

        ApiException ex = assertThrows(
                ApiException.class, () -> serviceWithMissingTemplate.createGuardianNotificationEmail(child, guardian));
        assertEquals(ErrorCode.TEMPLATE_RENDERING_EXCEPTION, ex.getErrorCode());
    }

    @Test
    void create_createsNotificationEmailContainingMemberNameAndClub() {
        emailService.createMemberCreatedNotification(recipient, sender, "test-token");

        ArgumentCaptor<Email> captor = ArgumentCaptor.forClass(Email.class);
        verify(emailRepository, times(1)).save(captor.capture());
        Email created = captor.getValue();

        assertNotNull(created);
        // For member-created notification the recipient and sender are the created member
        assertEquals(recipient.getEmail(), created.getRecipientEmailAddress());
        assertEquals(sender, created.getSender());
        assertTrue(created.getSubject().contains("Nutzeraccount"), "Subject should contain account mention");
        assertTrue(created.getHtmlBody().contains("Passwort"), "Message should mention password");
        assertTrue(created.getHtmlBody().contains("FirstName LastName"), "Rendered HTML should contain member name");
        assertTrue(created.getHtmlBody().contains(CLUB_NAME), "Rendered HTML should contain club name");
        assertFalse(created.getHtmlBody().contains("th:text"), "Rendered HTML must not contain Thymeleaf attributes");
    }

    @Test
    void createEventDeletionNotificationEmail_createsTemplatedNotificationContainingEventNameAndClub() {
        Event event = new Event("Fruehlingsshow", "Generalprobe", LocalDateTime.of(2026, 5, 1, 8, 0));
        event.setEndTime(LocalDateTime.of(2026, 5, 1, 10, 0));

        emailService.createEventDeletionNotificationEmail(recipient, sender, event);

        ArgumentCaptor<Email> captor = ArgumentCaptor.forClass(Email.class);
        verify(emailRepository).save(captor.capture());
        Email created = captor.getValue();

        assertEquals(recipient.getEmail(), created.getRecipientEmailAddress());
        assertEquals(sender, created.getSender());
        assertTrue(created.getSubject().contains("Fruehlingsshow"));
        assertTrue(created.getHtmlBody().contains("FirstName LastName"));
        assertTrue(created.getHtmlBody().contains("Fruehlingsshow"));
        assertTrue(created.getHtmlBody().contains(CLUB_NAME));
        assertTrue(created.getMsgBody().contains("Fruehlingsshow"));
        assertFalse(created.getHtmlBody().contains("th:text"));
    }

    @Test
    void notifyParticipantsAboutEventDeletion_savesAndSchedulesOneMailPerParticipant() {
        stubPersistedEmailIds();
        Event event = new Event("Fruehlingsshow", "Generalprobe", LocalDateTime.of(2026, 5, 1, 8, 0));
        event.setEndTime(LocalDateTime.of(2026, 5, 1, 10, 0));
        Member secondRecipient = new Member("Alice", "Artist", "alice.artist@example.com");

        emailService.notifyParticipantsAboutEventDeletion(event, sender, List.of(recipient, secondRecipient));

        verify(emailRepository, times(2)).save(any(Email.class));
        verify(asyncSelf, times(2)).sendEmail(any(UUID.class));
    }

    @Test
    void createEmailChangeEmail_createsEmailContainingChangeLinkAndNewEmail() {
        Member member = new Member("Max", "Muster", "old@email.com");
        String changeLink = "http://localhost:5173/change-email?token=abc123";
        String newEmail = "new@email.com";

        Email savedEmail = emailService.createEmailChangeEmail(member, changeLink, newEmail);

        assertNotNull(savedEmail);
        assertEquals(newEmail, savedEmail.getRecipientEmailAddress());
        assertEquals(member, savedEmail.getSender());
        assertTrue(savedEmail.getSubject().contains("E-Mail"), "Subject should mention email change");
        assertTrue(savedEmail.getHtmlBody().contains("Max Muster"), "Rendered HTML should contain member name");
        assertTrue(savedEmail.getHtmlBody().contains(changeLink), "Rendered HTML should contain change link");
        assertTrue(savedEmail.getHtmlBody().contains(newEmail), "Rendered HTML should contain new email");
        assertTrue(savedEmail.getHtmlBody().contains(CLUB_NAME), "Rendered HTML should contain club name");
        assertFalse(
                savedEmail.getHtmlBody().contains("th:text"), "Rendered HTML must not contain Thymeleaf attributes");
    }

    @Test
    void createEmailChangedNotificationEmail_createsNotificationForRecipient() {
        Member member = new Member("Max", "Muster", "new@email.com");
        String oldEmail = "old@email.com";
        String newEmail = "new@email.com";

        Email savedEmail = emailService.createEmailChangedNotificationEmail(oldEmail, member, oldEmail, newEmail);

        assertNotNull(savedEmail);
        assertEquals(oldEmail, savedEmail.getRecipientEmailAddress());
        assertEquals(member, savedEmail.getSender());
        assertTrue(savedEmail.getSubject().contains("geändert"), "Subject should mention change");
        assertTrue(savedEmail.getHtmlBody().contains("Max Muster"), "Rendered HTML should contain member name");
        assertTrue(savedEmail.getHtmlBody().contains(oldEmail), "Rendered HTML should contain old email");
        assertTrue(savedEmail.getHtmlBody().contains(newEmail), "Rendered HTML should contain new email");
        assertTrue(savedEmail.getHtmlBody().contains(CLUB_NAME), "Rendered HTML should contain club name");
        assertFalse(
                savedEmail.getHtmlBody().contains("th:text"), "Rendered HTML must not contain Thymeleaf attributes");
    }

    @Test
    void createEmailChangedNotificationEmail_withMissingTemplate_throwsMeaningfulException() {
        TemplateEngine brokenEngine = createTemplateEngine("templates/missing/");
        EmailService brokenService = new EmailService(
                emailRepository,
                emailAttachmentRepository,
                javaMailSender,
                "dontcare@test.com",
                CLUB_NAME,
                TEST_DOMAIN,
                messageSource,
                brokenEngine,
                memberRepository,
                groupRepository,
                eventRepository,
                null);

        Member member = new Member("Max", "Muster", "new@email.com");
        ApiException ex = assertThrows(
                ApiException.class,
                () -> brokenService.createEmailChangedNotificationEmail(
                        "old@email.com", member, "old@email.com", "new@email.com"));
        assertEquals(ErrorCode.TEMPLATE_RENDERING_EXCEPTION, ex.getErrorCode());
    }

    @Test
    void createEmailChangeEmail_withMissingTemplate_throwsMeaningfulException() {
        TemplateEngine brokenEngine = createTemplateEngine("templates/missing/");
        EmailService brokenService = new EmailService(
                emailRepository,
                emailAttachmentRepository,
                javaMailSender,
                "dontcare@test.com",
                CLUB_NAME,
                TEST_DOMAIN,
                messageSource,
                brokenEngine,
                memberRepository,
                groupRepository,
                eventRepository,
                null);

        Member member = new Member("Max", "Muster", "old@email.com");
        ApiException ex = assertThrows(
                ApiException.class, () -> brokenService.createEmailChangeEmail(member, "http://link", "new@email.com"));
        assertEquals(ErrorCode.TEMPLATE_RENDERING_EXCEPTION, ex.getErrorCode());
    }

    @Test
    void createEmail_nullDto_throwsIllegalArgumentException() {
        Member sendingMember = new Member("First", "Last", "sendingMember@x.com");
        ApiException ex = assertThrows(ApiException.class, () -> emailService.createEmail(null, sendingMember, false));
        assertEquals(ErrorCode.EMAIL_DTO_NULL, ex.getErrorCode());
    }

    @Test
    void createEmail_missingSubject_throwsIllegalArgumentException() {
        EmailDto dto = mock(EmailDto.class);
        when(dto.getSubject()).thenReturn("");

        Member sendingMember = new Member("First", "Last", "sendingMember@x.com");
        ApiException ex = assertThrows(ApiException.class, () -> emailService.createEmail(dto, sendingMember, false));
        assertEquals(ErrorCode.EMAIL_SUBJECT_NULL, ex.getErrorCode());
    }

    @Test
    void createEmail_missingBody_throwsIllegalArgumentException() {
        EmailDto dto = mock(EmailDto.class);
        when(dto.getSubject()).thenReturn("subj");
        when(dto.getBody()).thenReturn("");

        Member sendingMember = new Member("First", "Last", "sendingMember@x.com");
        ApiException ex = assertThrows(ApiException.class, () -> emailService.createEmail(dto, sendingMember, false));
        assertEquals(ErrorCode.EMAIL_BODY_NULL, ex.getErrorCode());
    }

    @Test
    void createEmail_missingReplyTo_throwsIllegalArgumentException() {
        EmailDto dto = mock(EmailDto.class);
        when(dto.getSubject()).thenReturn("subj");
        when(dto.getBody()).thenReturn("body");
        when(dto.getReplyToEmail()).thenReturn("");

        Member sendingMember = new Member("First", "Last", "sendingMember@x.com");
        ApiException ex = assertThrows(ApiException.class, () -> emailService.createEmail(dto, sendingMember, false));
        assertEquals(ErrorCode.EMAIL_REPLYTO_NULL, ex.getErrorCode());
    }

    @Test
    void createEmail_memberNotFound_throwsIllegalArgumentException() {
        UUID memberId = UUID.randomUUID();
        EmailDto dto = mock(EmailDto.class);
        when(dto.getSubject()).thenReturn("s");
        when(dto.getBody()).thenReturn("b");
        when(dto.getReplyToEmail()).thenReturn("r@x.com");
        when(dto.getReceiverMembers()).thenReturn(List.of(memberId));

        when(memberRepository.findById(memberId)).thenReturn(Optional.empty());

        Member sendingMember = new Member("First", "Last", "sendingMember@x.com");
        ApiException ex = assertThrows(ApiException.class, () -> emailService.createEmail(dto, sendingMember, false));
        assertEquals(ErrorCode.MEMBER_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void createEmail_memberNotInSendersGroups_throwsAccessDenied() {
        UUID memberId = UUID.randomUUID();
        EmailDto dto = mock(EmailDto.class);
        when(dto.getSubject()).thenReturn("s");
        when(dto.getBody()).thenReturn("b");
        when(dto.getReplyToEmail()).thenReturn("r@x.com");
        when(dto.getReceiverMembers()).thenReturn(List.of(memberId));

        // Sender leads groupA
        Member sendingMember = mock(Member.class);
        GroupMember senderGroupMember = mock(GroupMember.class);
        Group senderGroup = mock(Group.class);
        when(senderGroupMember.isGroupLeader()).thenReturn(true);
        when(senderGroupMember.getGroup()).thenReturn(senderGroup);
        when(sendingMember.getGroupMemberships()).thenReturn(List.of(senderGroupMember));

        // tmpMember belongs to different groupB
        Member tmp = mock(Member.class);
        GroupMember tmpGroupMember = mock(GroupMember.class);
        Group tmpGroup = mock(Group.class);
        when(tmpGroupMember.getGroup()).thenReturn(tmpGroup);
        when(tmp.getGroupMemberships()).thenReturn(List.of(tmpGroupMember));

        when(memberRepository.findById(memberId)).thenReturn(Optional.of(tmp));
        ApiException ex = assertThrows(ApiException.class, () -> emailService.createEmail(dto, sendingMember, false));
        assertEquals(ErrorCode.NOT_TRAINER_OF_MEMBER, ex.getErrorCode());
    }

    @Test
    void createEmail_groupNotFound_throwsIllegalArgumentException() {
        UUID groupId = UUID.randomUUID();
        EmailDto dto = mock(EmailDto.class);
        when(dto.getSubject()).thenReturn("s");
        when(dto.getBody()).thenReturn("b");
        when(dto.getReplyToEmail()).thenReturn("r@x.com");
        when(dto.getReceiverMembers()).thenReturn(Collections.emptyList());
        when(dto.getReceiverGroups()).thenReturn(List.of(groupId));

        when(groupRepository.findById(groupId)).thenReturn(Optional.empty());

        Member sendingMember = new Member("First", "Last", "sendingMember@x.com");
        ApiException ex = assertThrows(ApiException.class, () -> emailService.createEmail(dto, sendingMember, false));
        assertEquals(ErrorCode.GROUP_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void createEmail_senderNotLeaderOfGroup_throwsAccessDenied() {
        UUID groupId = UUID.randomUUID();
        EmailDto dto = mock(EmailDto.class);
        when(dto.getSubject()).thenReturn("s");
        when(dto.getBody()).thenReturn("b");
        when(dto.getReplyToEmail()).thenReturn("r@x.com");
        when(dto.getReceiverMembers()).thenReturn(Collections.emptyList());
        when(dto.getReceiverGroups()).thenReturn(List.of(groupId));

        Group group = mock(Group.class);
        when(groupRepository.findById(groupId)).thenReturn(Optional.of(group));

        // sendingMember leads no groups
        Member sendingMember = mock(Member.class);
        when(sendingMember.getGroupMemberships()).thenReturn(List.of());
        ApiException ex = assertThrows(ApiException.class, () -> emailService.createEmail(dto, sendingMember, false));
        assertEquals(ErrorCode.NOT_TRAINER_OF_GROUP, ex.getErrorCode());
    }

    @Test
    void createEmail_success_saves_one_email_per_receiver() {
        UUID memberId = UUID.randomUUID();

        EmailDto dto = mock(EmailDto.class);
        when(dto.getSubject()).thenReturn("s");
        when(dto.getBody()).thenReturn("b");
        when(dto.getReplyToEmail()).thenReturn("r@x.com");
        when(dto.getReceiverMembers()).thenReturn(List.of(memberId));
        when(dto.getReceiverGroups()).thenReturn(Collections.emptyList());

        Member sendingMember = mock(Member.class);
        GroupMember senderGroupMember = mock(GroupMember.class);
        Group senderGroup = mock(Group.class);

        when(senderGroupMember.isGroupLeader()).thenReturn(true);
        when(senderGroupMember.getGroup()).thenReturn(senderGroup);
        when(sendingMember.getGroupMemberships()).thenReturn(List.of(senderGroupMember));

        Member tmp = mock(Member.class);
        GroupMember tmpGroupMember = mock(GroupMember.class);

        when(tmpGroupMember.getGroup()).thenReturn(senderGroup);
        when(tmp.getGroupMemberships()).thenReturn(List.of(tmpGroupMember));
        // Ensure mocked recipient has an email address so sendEmail doesn't fail in async path
        ensureMemberHasEmail(tmp);
        when(memberRepository.findById(memberId)).thenReturn(Optional.of(tmp));
        stubPersistedEmailIds();

        emailService.createEmail(dto, sendingMember, false);

        ArgumentCaptor<Email> emailCaptor = ArgumentCaptor.forClass(Email.class);
        verify(emailRepository, times(1)).save(emailCaptor.capture());
        Email createdEmail = emailCaptor.getValue();
        assertEquals(tmp.getEmail(), createdEmail.getRecipientEmailAddress());
        assertEquals(sendingMember, createdEmail.getSender());
        assertEquals("s", createdEmail.getSubject());
        assertEquals("b", createdEmail.getHtmlBody());
        assertEquals("b", createdEmail.getMsgBody());
        assertEquals("r@x.com", createdEmail.getReplyTo());
        verify(asyncSelf).sendEmail(any(UUID.class));
    }

    @Test
    void createEmail_senderLeadsGroup_addsAllGroupMembersAsReceivers() {
        UUID groupId = UUID.randomUUID();

        EmailDto dto = mock(EmailDto.class);
        when(dto.getSubject()).thenReturn("s");
        when(dto.getBody()).thenReturn("b");
        when(dto.getReplyToEmail()).thenReturn("r@x.com");
        when(dto.getReceiverMembers()).thenReturn(Collections.emptyList());
        when(dto.getReceiverGroups()).thenReturn(List.of(groupId));

        Member sendingMember = mock(Member.class);
        Group senderGroup = mock(Group.class);
        GroupMember senderGroupMembership = mock(GroupMember.class);
        when(senderGroupMembership.isGroupLeader()).thenReturn(true);
        when(senderGroupMembership.getGroup()).thenReturn(senderGroup);
        when(sendingMember.getGroupMemberships()).thenReturn(List.of(senderGroupMembership));

        when(groupRepository.findById(groupId)).thenReturn(Optional.of(senderGroup));

        Member receiver1 = mock(Member.class);
        Member receiver2 = mock(Member.class);
        ensureMemberHasEmail(receiver1);
        ensureMemberHasEmail(receiver2);
        GroupMember receiverMembership1 = mock(GroupMember.class);
        GroupMember receiverMembership2 = mock(GroupMember.class);
        when(receiverMembership1.getMember()).thenReturn(receiver1);
        when(receiverMembership2.getMember()).thenReturn(receiver2);
        when(senderGroup.getGroupMemberships()).thenReturn(List.of(receiverMembership1, receiverMembership2));

        stubPersistedEmailIds();
        emailService.createEmail(dto, sendingMember, false);
        verify(emailRepository, times(2)).save(any(Email.class));
        verify(asyncSelf, times(2)).sendEmail(any(UUID.class));
    }

    @Test
    void createEmail_noValidReceivers_throwsIllegalArgumentException() {
        EmailDto dto = mock(EmailDto.class);
        when(dto.getSubject()).thenReturn("s");
        when(dto.getBody()).thenReturn("b");
        when(dto.getReplyToEmail()).thenReturn("r@x.com");
        when(dto.getReceiverMembers()).thenReturn(Collections.emptyList());
        when(dto.getReceiverGroups()).thenReturn(Collections.emptyList());

        Member sendingMember = mock(Member.class);
        when(sendingMember.getGroupMemberships()).thenReturn(List.of());

        ApiException ex = assertThrows(ApiException.class, () -> emailService.createEmail(dto, sendingMember, false));
        assertEquals(ErrorCode.EMAIL_RECIPIENTS_NULL, ex.getErrorCode());
        verify(emailRepository, never()).save(any(Email.class));
    }

    @Test
    void createEmail_success_savesAttachmentsViaPublicApi() {
        UUID memberId = UUID.randomUUID();

        AttachmentDto attachment1 = mock(AttachmentDto.class);
        when(attachment1.getFilename()).thenReturn("agenda.pdf");
        when(attachment1.getContentType()).thenReturn("application/pdf");
        when(attachment1.getContent()).thenReturn("pdf-bytes".getBytes());

        AttachmentDto attachment2 = mock(AttachmentDto.class);
        when(attachment2.getFilename()).thenReturn("photo.png");
        when(attachment2.getContentType()).thenReturn("image/png");
        when(attachment2.getContent()).thenReturn("png-bytes".getBytes());

        EmailDto dto = mock(EmailDto.class);
        when(dto.getSubject()).thenReturn("s");
        when(dto.getBody()).thenReturn("b");
        when(dto.getReplyToEmail()).thenReturn("r@x.com");
        when(dto.getReceiverMembers()).thenReturn(List.of(memberId));
        when(dto.getReceiverGroups()).thenReturn(Collections.emptyList());
        when(dto.getAttachments()).thenReturn(List.of(attachment1, attachment2));

        setupMembers();
        when(memberRepository.findById(memberId)).thenReturn(Optional.of(tmpMember));

        stubPersistedEmailIds();
        emailService.createEmail(dto, sendMember, true);

        ArgumentCaptor<EmailAttachment> attachmentCaptor = ArgumentCaptor.forClass(EmailAttachment.class);
        verify(emailAttachmentRepository, times(2)).save(attachmentCaptor.capture());
        List<EmailAttachment> savedAttachments = attachmentCaptor.getAllValues();

        assertEquals("agenda.pdf", savedAttachments.get(0).getFileName());
        assertEquals("application/pdf", savedAttachments.get(0).getContentType());
        assertArrayEquals("pdf-bytes".getBytes(), savedAttachments.get(0).getData());

        assertEquals("photo.png", savedAttachments.get(1).getFileName());
        assertEquals("image/png", savedAttachments.get(1).getContentType());
        assertArrayEquals("png-bytes".getBytes(), savedAttachments.get(1).getData());
    }

    @Test
    void createEmail_emptyAttachments_sendsEmailWithoutSavingAttachments() {
        UUID memberId = UUID.randomUUID();

        EmailDto dto = mock(EmailDto.class);
        when(dto.getSubject()).thenReturn("s");
        when(dto.getBody()).thenReturn("b");
        when(dto.getReplyToEmail()).thenReturn("r@x.com");
        when(dto.getReceiverMembers()).thenReturn(List.of(memberId));
        when(dto.getReceiverGroups()).thenReturn(Collections.emptyList());
        when(dto.getAttachments()).thenReturn(Collections.emptyList());

        setupMembers();
        when(memberRepository.findById(memberId)).thenReturn(Optional.of(tmpMember));
        stubPersistedEmailIds();

        emailService.createEmail(dto, sendMember, true);

        verify(emailRepository).save(any(Email.class));
        verify(emailAttachmentRepository, never()).save(any(EmailAttachment.class));
        verify(asyncSelf).sendEmail(any(UUID.class));
    }

    @Test
    void createEmail_attachmentFilenameBlank_throwsIllegalArgumentException() {
        AttachmentDto attachment = mock(AttachmentDto.class);
        when(attachment.getFilename()).thenReturn(" ");

        EmailDto dto = createEmailDtoMock(attachment);

        ApiException ex = assertThrows(
                ApiException.class,
                () -> emailService.createEmail(dto, new Member("First", "Last", "sender@test.com"), true));
        assertEquals(ErrorCode.EMAIL_ATTACHMENT_FILENAME_NULL, ex.getErrorCode());
    }

    @Test
    void createEmail_attachmentContentTypeUnsupported_throwsIllegalArgumentException() {
        AttachmentDto attachment = mock(AttachmentDto.class);
        when(attachment.getFilename()).thenReturn("file.bin");
        when(attachment.getContentType()).thenReturn("application/x-binary");

        EmailDto dto = createEmailDtoMock(attachment);

        ApiException ex = assertThrows(
                ApiException.class,
                () -> emailService.createEmail(dto, new Member("First", "Last", "sender@test.com"), true));
        assertEquals(ErrorCode.EMAIL_ATTACHMENT_CONTENTTYPE_INVALID, ex.getErrorCode());
    }

    @Test
    void createEmail_attachmentContentEmpty_throwsIllegalArgumentException() {
        AttachmentDto attachment = mock(AttachmentDto.class);
        when(attachment.getFilename()).thenReturn("file.txt");
        when(attachment.getContentType()).thenReturn("text/plain");
        when(attachment.getContent()).thenReturn(new byte[0]);

        EmailDto dto = createEmailDtoMock(attachment);

        ApiException ex = assertThrows(
                ApiException.class,
                () -> emailService.createEmail(dto, new Member("First", "Last", "sender@test.com"), true));
        assertEquals(ErrorCode.EMAIL_ATTACHMENT_CONTENTTYPE_NULL, ex.getErrorCode());
    }

    @Test
    void createEmail_attachmentTotalSizeTooLarge_throwsIllegalArgumentException() {
        AttachmentDto attachment = mock(AttachmentDto.class);
        when(attachment.getFilename()).thenReturn("big.pdf");
        when(attachment.getContentType()).thenReturn("application/pdf");
        when(attachment.getContent()).thenReturn(new byte[(int) (10L * 1024 * 1024) + 1]);

        EmailDto dto = createEmailDtoMock(attachment);

        ApiException ex = assertThrows(
                ApiException.class,
                () -> emailService.createEmail(dto, new Member("First", "Last", "sender@test.com"), true));
        assertEquals(ErrorCode.EMAIL_ATTACHMENT_SIZE_TOO_BIG, ex.getErrorCode());
    }

    /**
     * Creates a mocked email with given Attachment.
     *
     * @param attachment The attachment to add
     * @return the EmailDto created
     */
    private EmailDto createEmailDtoMock(AttachmentDto attachment) {
        EmailDto dto = mock(EmailDto.class);
        when(dto.getSubject()).thenReturn("s");
        when(dto.getBody()).thenReturn("b");
        when(dto.getReplyToEmail()).thenReturn("r@x.com");
        when(dto.getAttachments()).thenReturn(List.of(attachment));
        return dto;
    }

    @Test
    void testCreateIcsFileSuccess() throws Exception {
        CalendarInviteDto invite = new CalendarInviteDto()
                .title("Test Meeting")
                .description("Description")
                .location("Conference Room")
                .startTime(OffsetDateTime.now(ZoneOffset.UTC))
                .endTime(OffsetDateTime.now(ZoneOffset.UTC).plusHours(1));

        // Use the real CalendarOutputter so bytes are written to the stream
        Method createIcs = EmailService.class.getDeclaredMethod("createIcsFile", CalendarInviteDto.class, Email.class);
        createIcs.setAccessible(true);
        // method returns void now
        createIcs.invoke(emailService, invite, email);

        // Verify that an EmailAttachment was saved with correct properties and content
        ArgumentCaptor<EmailAttachment> captor = ArgumentCaptor.forClass(EmailAttachment.class);
        verify(emailAttachmentRepository).save(captor.capture());
        EmailAttachment saved = captor.getValue();
        assertNotNull(saved);
        assertTrue(saved.getFileName().endsWith(".ics"), "Saved attachment must have .ics extension");
        assertEquals("text/calendar", saved.getContentType());
        String content = new String(saved.getData(), StandardCharsets.UTF_8);
        assertTrue(content.contains("BEGIN:VCALENDAR"), "Should contain VCALENDAR block");
        assertTrue(content.contains("BEGIN:VEVENT"), "Should contain VEVENT block");
        assertTrue(content.contains("SUMMARY:Test Meeting"), "Should contain event title as SUMMARY");
        assertTrue(content.contains("DESCRIPTION:Description"), "Should contain event description");
        assertTrue(content.contains("LOCATION:Conference Room"), "Should contain event location");
        assertTrue(content.contains("PRODID:-//" + CLUB_NAME + "//EN"), "Should contain club PRODID");
    }

    @Test
    void testCreateIcsFile_DefaultFilenameWhenNoTitle() throws Exception {
        CalendarInviteDto invite = new CalendarInviteDto()
                .title("")
                .description("Desc")
                .location("Nowhere")
                .startTime(OffsetDateTime.now(ZoneOffset.UTC))
                .endTime(OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(30));

        Method createIcs = EmailService.class.getDeclaredMethod("createIcsFile", CalendarInviteDto.class, Email.class);
        createIcs.setAccessible(true);
        createIcs.invoke(emailService, invite, email);

        ArgumentCaptor<EmailAttachment> captor = ArgumentCaptor.forClass(EmailAttachment.class);
        verify(emailAttachmentRepository).save(captor.capture());
        EmailAttachment saved = captor.getValue();
        assertEquals("invite.ics", saved.getFileName());
    }

    @Test
    void testCreateIcsFile_SanitizesTitle() throws Exception {
        CalendarInviteDto invite = new CalendarInviteDto()
                .title("Meet/ing:Test*Name?")
                .description("Desc")
                .location("Nowhere")
                .startTime(OffsetDateTime.now(ZoneOffset.UTC))
                .endTime(OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(30));

        Method createIcs = EmailService.class.getDeclaredMethod("createIcsFile", CalendarInviteDto.class, Email.class);
        createIcs.setAccessible(true);
        createIcs.invoke(emailService, invite, email);

        ArgumentCaptor<EmailAttachment> captor = ArgumentCaptor.forClass(EmailAttachment.class);
        verify(emailAttachmentRepository).save(captor.capture());
        EmailAttachment saved = captor.getValue();
        assertTrue(saved.getFileName().endsWith(".ics"));
        assertFalse(saved.getFileName().contains("/"));
    }

    @Test
    void createEmail_withCalendarInvite_savesIcsAttachment() {
        UUID memberId = UUID.randomUUID();

        EmailDto dto = mock(EmailDto.class);
        when(dto.getSubject()).thenReturn("Meeting");
        when(dto.getBody()).thenReturn("Details");
        when(dto.getReplyToEmail()).thenReturn("reply@x.com");
        when(dto.getReceiverMembers()).thenReturn(List.of(memberId));
        when(dto.getReceiverGroups()).thenReturn(Collections.emptyList());

        CalendarInviteDto invite = new CalendarInviteDto()
                .title("Team Meeting")
                .description("Discuss plans")
                .location("Room 1")
                .startTime(OffsetDateTime.now(ZoneOffset.UTC))
                .endTime(OffsetDateTime.now(ZoneOffset.UTC).plusHours(1));
        when(dto.getCalendarInvite()).thenReturn(invite);

        setupMembers();
        when(memberRepository.findById(memberId)).thenReturn(Optional.of(tmpMember));

        stubPersistedEmailIds();
        emailService.createEmail(dto, sendMember, true);

        ArgumentCaptor<EmailAttachment> captor = ArgumentCaptor.forClass(EmailAttachment.class);
        verify(emailAttachmentRepository).save(captor.capture());
        EmailAttachment saved = captor.getValue();
        assertNotNull(saved);
        assertTrue(saved.getFileName().endsWith(".ics"));
        assertEquals("text/calendar", saved.getContentType());
        String content = new String(saved.getData(), StandardCharsets.UTF_8);
        assertTrue(content.contains("BEGIN:VCALENDAR"));
        assertTrue(content.contains("BEGIN:VEVENT"));
        assertTrue(content.contains("SUMMARY:Team Meeting"));
    }

    private void stubPersistedEmailIds() {
        when(emailRepository.save(any(Email.class))).thenAnswer((InvocationOnMock invocation) -> {
            Email savedEmail = invocation.getArgument(0);
            if (savedEmail.getId() == null) {
                ReflectionTestUtils.setField(savedEmail, "id", UUID.randomUUID());
            }
            return savedEmail;
        });
    }

    @Test
    void createEmail_eventNotFound_throwsIllegalArgumentException() {
        UUID eventId = UUID.randomUUID();
        EmailDto dto = mock(EmailDto.class);
        when(dto.getSubject()).thenReturn("s");
        when(dto.getBody()).thenReturn("b");
        when(dto.getReplyToEmail()).thenReturn("r@x.com");
        when(dto.getReceiverMembers()).thenReturn(Collections.emptyList());
        when(dto.getReceiverGroups()).thenReturn(Collections.emptyList());
        when(dto.getReceiverEvents()).thenReturn(List.of(eventId));

        when(eventRepository.findById(eventId)).thenReturn(Optional.empty());

        Member sendingMember = new Member("First", "Last", "sendingMember@x.com");
        ApiException ex = assertThrows(ApiException.class, () -> emailService.createEmail(dto, sendingMember, false));
        assertEquals(ErrorCode.EVENT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void createEmail_senderNotOrganizerOfEvent_throwsAccessDenied() {
        UUID eventId = UUID.randomUUID();
        EmailDto dto = mock(EmailDto.class);
        when(dto.getSubject()).thenReturn("s");
        when(dto.getBody()).thenReturn("b");
        when(dto.getReplyToEmail()).thenReturn("r@x.com");
        when(dto.getReceiverMembers()).thenReturn(Collections.emptyList());
        when(dto.getReceiverGroups()).thenReturn(Collections.emptyList());
        when(dto.getReceiverEvents()).thenReturn(List.of(eventId));

        Member sendingMember = mock(Member.class);
        when(sendingMember.getGroupMemberships()).thenReturn(Collections.emptyList());

        Event event = mock(Event.class);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(eventRepository.findAllByOrganiser(sendingMember)).thenReturn(Collections.emptySet());

        assertThrows(ApiException.class, () -> emailService.createEmail(dto, sendingMember, false));
    }

    @Test
    void createEmail_senderIsOrganizerOfEvent_addsAcceptedEventAttendeesAsReceivers() {
        UUID eventId = UUID.randomUUID();

        EmailDto dto = mock(EmailDto.class);
        when(dto.getSubject()).thenReturn("s");
        when(dto.getBody()).thenReturn("b");
        when(dto.getReplyToEmail()).thenReturn("r@x.com");
        when(dto.getReceiverMembers()).thenReturn(Collections.emptyList());
        when(dto.getReceiverGroups()).thenReturn(Collections.emptyList());
        when(dto.getReceiverEvents()).thenReturn(List.of(eventId));

        Member sendingMember = mock(Member.class);
        when(sendingMember.getGroupMemberships()).thenReturn(Collections.emptyList());

        Event event = mock(Event.class);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(eventRepository.findAllByOrganiser(sendingMember)).thenReturn(Set.of(event));

        Member attendee1 = mock(Member.class);
        Member attendee2 = mock(Member.class);
        ensureMemberHasEmail(attendee1);
        ensureMemberHasEmail(attendee2);

        EventEntry entry1 = mock(EventEntry.class);
        EventEntry entry2 = mock(EventEntry.class);

        when(entry1.getStatus()).thenReturn(EventParticipationStatus.ACCEPTED);
        when(entry1.getMember()).thenReturn(attendee1);

        when(entry2.getStatus()).thenReturn(EventParticipationStatus.ACCEPTED);
        when(entry2.getMember()).thenReturn(attendee2);

        when(event.getEventEntries()).thenReturn(Set.of(entry1, entry2));

        emailService.createEmail(dto, sendingMember, false);

        verify(emailRepository, atLeast(2)).save(any(Email.class));
    }

    @Test
    void createEmail_eventWithMixedParticipationStatus_onlyAddAcceptedAttendees() {
        UUID eventId = UUID.randomUUID();

        EmailDto dto = mock(EmailDto.class);
        when(dto.getSubject()).thenReturn("s");
        when(dto.getBody()).thenReturn("b");
        when(dto.getReplyToEmail()).thenReturn("r@x.com");
        when(dto.getReceiverMembers()).thenReturn(Collections.emptyList());
        when(dto.getReceiverGroups()).thenReturn(Collections.emptyList());
        when(dto.getReceiverEvents()).thenReturn(List.of(eventId));

        Member sendingMember = mock(Member.class);
        when(sendingMember.getGroupMemberships()).thenReturn(Collections.emptyList());

        Event event = mock(Event.class);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(eventRepository.findAllByOrganiser(sendingMember)).thenReturn(Set.of(event));

        Member acceptedAttendee = mock(Member.class);
        ensureMemberHasEmail(acceptedAttendee);

        EventEntry acceptedEntry = mock(EventEntry.class);
        EventEntry pendingEntry = mock(EventEntry.class);
        EventEntry rejectedEntry = mock(EventEntry.class);

        when(acceptedEntry.getStatus()).thenReturn(EventParticipationStatus.ACCEPTED);
        when(acceptedEntry.getMember()).thenReturn(acceptedAttendee);

        when(pendingEntry.getStatus()).thenReturn(EventParticipationStatus.OPEN);

        when(rejectedEntry.getStatus()).thenReturn(EventParticipationStatus.DECLINED);

        when(event.getEventEntries()).thenReturn(Set.of(acceptedEntry, pendingEntry, rejectedEntry));

        emailService.createEmail(dto, sendingMember, false);

        verify(emailRepository, atLeast(1)).save(any(Email.class));
    }

    @Test
    void createEmail_adminCanSendToAnyEvent() {
        UUID eventId = UUID.randomUUID();

        EmailDto dto = mock(EmailDto.class);
        when(dto.getSubject()).thenReturn("s");
        when(dto.getBody()).thenReturn("b");
        when(dto.getReplyToEmail()).thenReturn("r@x.com");
        when(dto.getReceiverMembers()).thenReturn(Collections.emptyList());
        when(dto.getReceiverGroups()).thenReturn(Collections.emptyList());
        when(dto.getReceiverEvents()).thenReturn(List.of(eventId));

        Member sendingAdmin = mock(Member.class);
        when(sendingAdmin.getGroupMemberships()).thenReturn(Collections.emptyList());

        Event event = mock(Event.class);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(eventRepository.findAllByOrganiser(sendingAdmin)).thenReturn(Collections.emptySet());

        Member attendee = mock(Member.class);
        ensureMemberHasEmail(attendee);
        EventEntry entry = mock(EventEntry.class);

        when(entry.getStatus()).thenReturn(EventParticipationStatus.ACCEPTED);
        when(entry.getMember()).thenReturn(attendee);
        when(event.getEventEntries()).thenReturn(Set.of(entry));

        emailService.createEmail(dto, sendingAdmin, true);

        verify(emailRepository, atLeast(1)).save(any(Email.class));
    }

    @Test
    void createEmail_multipleEventsWithAttendees_addsAllAcceptedAttendeesAsReceivers() {
        UUID eventId1 = UUID.randomUUID();
        UUID eventId2 = UUID.randomUUID();

        EmailDto dto = mock(EmailDto.class);
        when(dto.getSubject()).thenReturn("s");
        when(dto.getBody()).thenReturn("b");
        when(dto.getReplyToEmail()).thenReturn("r@x.com");
        when(dto.getReceiverMembers()).thenReturn(Collections.emptyList());
        when(dto.getReceiverGroups()).thenReturn(Collections.emptyList());
        when(dto.getReceiverEvents()).thenReturn(List.of(eventId1, eventId2));

        Member sendingMember = mock(Member.class);
        when(sendingMember.getGroupMemberships()).thenReturn(Collections.emptyList());

        Event event1 = mock(Event.class);
        Event event2 = mock(Event.class);

        when(eventRepository.findById(eventId1)).thenReturn(Optional.of(event1));
        when(eventRepository.findById(eventId2)).thenReturn(Optional.of(event2));
        when(eventRepository.findAllByOrganiser(sendingMember)).thenReturn(Set.of(event1, event2));

        Member attendee1 = mock(Member.class);
        Member attendee2 = mock(Member.class);
        Member attendee3 = mock(Member.class);
        ensureMemberHasEmail(attendee1);
        ensureMemberHasEmail(attendee2);
        ensureMemberHasEmail(attendee3);

        EventEntry entry1 = mock(EventEntry.class);
        EventEntry entry2 = mock(EventEntry.class);
        EventEntry entry3 = mock(EventEntry.class);

        when(entry1.getStatus()).thenReturn(EventParticipationStatus.ACCEPTED);
        when(entry1.getMember()).thenReturn(attendee1);

        when(entry2.getStatus()).thenReturn(EventParticipationStatus.ACCEPTED);
        when(entry2.getMember()).thenReturn(attendee2);

        when(entry3.getStatus()).thenReturn(EventParticipationStatus.ACCEPTED);
        when(entry3.getMember()).thenReturn(attendee3);

        when(event1.getEventEntries()).thenReturn(Set.of(entry1, entry2));
        when(event2.getEventEntries()).thenReturn(Set.of(entry3));

        emailService.createEmail(dto, sendingMember, false);

        verify(emailRepository, atLeast(3)).save(any(Email.class));
    }
}
