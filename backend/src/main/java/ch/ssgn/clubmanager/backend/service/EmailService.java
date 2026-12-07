package ch.ssgn.clubmanager.backend.service;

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
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.time.temporal.Temporal;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.fortuna.ical4j.data.CalendarOutputter;
import net.fortuna.ical4j.model.Calendar;
import net.fortuna.ical4j.model.component.VEvent;
import net.fortuna.ical4j.model.property.CalScale;
import net.fortuna.ical4j.model.property.Description;
import net.fortuna.ical4j.model.property.Location;
import net.fortuna.ical4j.model.property.ProdId;
import net.fortuna.ical4j.model.property.Uid;
import net.fortuna.ical4j.model.property.Version;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.exceptions.TemplateInputException;

@Service
@Transactional(readOnly = true)
public class EmailService {
    private static final Logger LOGGER = LoggerFactory.getLogger(EmailService.class);
    private static final String MEMBER_NAME = "memberName";
    private static final String GUARDIAN_NAME = "guardianName";
    private static final Pattern FILENAME_SANITIZE_PATTERN = Pattern.compile("[^a-zA-Z0-9._-]");
    private static final long MAX_TOTAL_ATTACHMENT_SIZE = 10L * 1024 * 1024; // 10 MB

    private String frontendDomain;

    private final EmailRepository emailRepository;
    private final EmailAttachmentRepository emailAttachmentRepository;
    private final JavaMailSender javaMailSender;
    private final String fromAddress;
    private final String clubName;
    private final MessageSource messageSource;
    private final TemplateEngine templateEngine;

    private final Locale locale;
    private final MemberRepository memberRepository;
    private final GroupRepository groupRepository;
    private final EventRepository eventRepository;
    private final EmailService self;

    /**
     * Backwards-compatible constructor for direct instantiation (tests or manual new).
     * Sets self = this so internal proxy calls still execute the real methods.
     *
     * @param emailRepository           The EmailRepository - Dependency Injection
     * @param emailAttachmentRepository The EmailAttachmentRepository - Dependency Injection
     * @param javaMailSender            The JavaMailSender - Dependency Injection
     * @param fromAddress               The fromAddress - Spring Value Injection
     * @param clubName                  The clubName - Spring Value Injection
     * @param messageSource             The MessageSource - Dependency Injection
     */
    protected EmailService(
            EmailRepository emailRepository,
            EmailAttachmentRepository emailAttachmentRepository,
            JavaMailSender javaMailSender,
            @Value("${app.mail.from-address}") String fromAddress,
            @Value("${club.name}") String clubName,
            @Value("${app.info.domain}") String frontendDomain,
            MessageSource messageSource,
            TemplateEngine templateEngine,
            MemberRepository memberRepository,
            GroupRepository groupRepository,
            EventRepository eventRepository) {
        this.emailRepository = emailRepository;
        this.emailAttachmentRepository = emailAttachmentRepository;
        this.javaMailSender = javaMailSender;
        this.fromAddress = fromAddress;
        this.frontendDomain = frontendDomain;
        this.clubName = clubName;
        this.messageSource = messageSource;
        this.templateEngine = templateEngine;
        this.memberRepository = memberRepository;
        this.groupRepository = groupRepository;
        this.eventRepository = eventRepository;
        this.self = this;

        locale = LocaleContextHolder.getLocale();
    }

    /**
     * Constructor of the EmailService. Injects the EmailRepository and the EmailAttachmentRepository.
     *
     * @param emailRepository           The EmailRepository - Dependency Injection
     * @param emailAttachmentRepository The EmailAttachmentRepository - Dependency Injection
     * @param javaMailSender            The JavaMailSender - Dependency Injection
     * @param fromAddress               The fromAddress - Spring Value Injection
     * @param clubName                  The clubName - Spring Value Injection
     * @param messageSource             The MessageSource - Dependency Injection
     * @param templateEngine            The TemplateEngine - Dependency Injection
     * @param memberRepository          The MemberRepository - Dependency Injection
     * @param groupRepository           The GroupRepository - Dependency Injection
     * @param eventRepository           The EventRepository - Dependency Injection
     * @param self                      A self-reference for circular dependency resolution (Spring only).
     */
    @Autowired
    public EmailService(
            EmailRepository emailRepository,
            EmailAttachmentRepository emailAttachmentRepository,
            JavaMailSender javaMailSender,
            @Value("${app.mail.from-address}") String fromAddress,
            @Value("${club.name}") String clubName,
            @Value("${app.info.domain}") String frontendDomain,
            MessageSource messageSource,
            TemplateEngine templateEngine,
            MemberRepository memberRepository,
            GroupRepository groupRepository,
            EventRepository eventRepository,
            @Lazy EmailService self) {
        this.emailRepository = emailRepository;
        this.emailAttachmentRepository = emailAttachmentRepository;
        this.javaMailSender = javaMailSender;
        this.fromAddress = fromAddress;
        this.frontendDomain = frontendDomain;
        this.clubName = clubName;
        this.messageSource = messageSource;
        this.templateEngine = templateEngine;
        this.memberRepository = memberRepository;
        this.groupRepository = groupRepository;
        this.eventRepository = eventRepository;
        this.self = self;

        locale = LocaleContextHolder.getLocale();
    }

    /**
     * Saves an email to the database. The email attachments are also saved to the database.
     *
     * @param email The email to be saved
     * @return The saved email
     */
    @Transactional
    public Email saveEmail(Email email) {
        if (email == null) {
            throw new ApiException(ErrorCode.EMAIL_NULL);
        }

        Email savedEmail = emailRepository.save(email);
        emailAttachmentRepository.saveAll(email.getAttachments());
        return savedEmail;
    }

    /**
     * Sends an email asynchronously. The email is retrieved from the database using the provided UUID.
     *
     * @param emailUuid The UUID of the email to be sent
     */
    @Async
    @Transactional
    public void sendEmail(UUID emailUuid) {
        Email email = emailRepository.findById(emailUuid).orElseThrow();
        MimeMessage mimeMessage = javaMailSender.createMimeMessage();
        MimeMessageHelper mimeMessageHelper;

        try {
            mimeMessageHelper = new MimeMessageHelper(mimeMessage, true);
            mimeMessageHelper.setFrom(fromAddress, "Clubmanager");
            mimeMessageHelper.setReplyTo(
                    (email.getReplyTo() != null
                            ? email.getReplyTo()
                            : email.getSender().getEmail()),
                    email.getSender().getFirstName() + " " + email.getSender().getLastName());
            mimeMessageHelper.setTo(email.getRecipientEmailAddress());
            mimeMessageHelper.setText(email.getMsgBody(), email.getHtmlBody());
            mimeMessageHelper.setSubject(email.getSubject());

            // Add attachments to the email
            for (EmailAttachment attachment : email.getAttachments()) {
                ByteArrayResource resource = new ByteArrayResource(attachment.getData());
                mimeMessageHelper.addAttachment(attachment.getFileName(), resource, attachment.getContentType());
                emailAttachmentRepository.save(attachment);
            }

            // Send the email
            javaMailSender.send(mimeMessage);
            email.setSentDate();
            emailRepository.save(email);

            // Delete attachments from the database after sending to save space
            for (EmailAttachment attachment : email.getAttachments()) {
                attachment.deleteData();
            }
        } catch (MessagingException e) {
            LOGGER.error("Error sending email", e);
            email.setErrorMessage(e.getMessage());
            emailRepository.save(email);
        } catch (UnsupportedEncodingException e) {
            LOGGER.error("Error encoding email", e);
            email.setErrorMessage(e.getMessage());
            emailRepository.save(email);
        }
    }

    /**
     * Creates an email to send the password reset link to the user.
     *
     * @param member The member for whom the guardian has been assigned.
     * @return An Email object containing the notification email to be sent.
     */
    public Email createPasswordResetEmail(Member member, String token) {
        String memberName = member.formatFullName();
        String resetLink = createResetLink(token);

        Map<String, String> args = Map.of("resetLink", resetLink, MEMBER_NAME, memberName);
        String htmlBody = renderEmailTemplate("mail/password-reset", args);

        String subject = messageSource.getMessage("password.reset.subject", null, "Password-Reset angefordert", locale);
        String plain = messageSource.getMessage(
                "password.reset.plain", new Object[] {resetLink}, "Password-Reset angefordert", locale);
        Email passwordResetMail = new Email(member, member, subject, htmlBody, plain, null);
        return self.saveEmail(passwordResetMail);
    }

    /**
     * Creates an email to notify the guardian that they have been assigned as a guardian for a member.
     *
     * @param existing The member for whom the guardian has been assigned.
     * @param guardian The guardian who has been assigned.
     */
    public Email createGuardianNotificationEmail(Member existing, Member guardian) {
        String guardianName = guardian.formatFullName();
        String memberName = existing.formatFullName();

        Map<String, String> args = Map.of(GUARDIAN_NAME, guardianName, MEMBER_NAME, memberName);
        String htmlBody = renderEmailTemplate("mail/guardian-assigned", args);

        String subject = messageSource.getMessage(
                "guardian.assigned.subject", null, "Du wurdest als Vormund eingetragen", locale);
        String plain = messageSource.getMessage(
                "guardian.assigned.plain",
                new Object[] {existing.getFirstName(), existing.getLastName()},
                "Du wurdest als Vormund eingetragen.",
                locale);

        Email guardianNotification = new Email(guardian, existing, subject, htmlBody, plain, null);
        return self.saveEmail(guardianNotification);
    }

    /**
     * Creates an email to notify the guardian that they have been assigned as a guardian for a member.
     *
     * @param createdMember The new member created.
     * @param sender        The sender of the email (usually the person)
     * @return An Email object containing the notification email to be sent to the guardian.
     */
    public Email createMemberCreatedNotification(Member createdMember, Member sender, String token) {
        String memberName = createdMember.formatFullName();
        String resetLink = createResetLink(token);

        Map<String, String> args = Map.of(MEMBER_NAME, memberName, "resetLink", resetLink);
        String htmlBody = renderEmailTemplate("mail/member-created", args);

        String subject = messageSource.getMessage("member.created.subject", null, "SYSTEMFEHLER", locale);
        String plain = messageSource.getMessage("member.created.plain", null, "SYSTEMFEHLER", locale);

        Email message = new Email(createdMember, sender, subject, htmlBody, plain, null);
        return self.saveEmail(message);
    }

    /**
     * Creates an email to send the password change notification to the user.
     *
     * @param member The member for whom the password change notification is being sent.
     * @return An Email object containing the notification email to be sent.
     */
    public Email createPasswordChangeEmail(Member member) {
        String memberName = member.formatFullName();

        Map<String, String> args = Map.of(MEMBER_NAME, memberName);
        String htmlBody = renderEmailTemplate("mail/password-changed", args);

        String subject =
                messageSource.getMessage("password.changed.subject", null, "Passwortwechsel erfolgreich", locale);
        String plain = messageSource.getMessage("password.changed.plain", null, "Passwortwechsel erfolgreich", locale);

        Email message = new Email(member, member, subject, htmlBody, plain, null);
        return self.saveEmail(message);
    }

    /**
     * Creates and schedules one notification email per participant after an event was deleted.
     *
     * @param event        deleted event
     * @param sender       authenticated member deleting the event
     * @param participants invited participants to notify
     */
    public void notifyParticipantsAboutEventDeletion(Event event, Member sender, Collection<Member> participants) {
        if (participants.isEmpty()) {
            return;
        }

        for (Member participant : participants) {
            Email savedEmail = createEventDeletionNotificationEmail(participant, sender, event);
            scheduleEmailDelivery(savedEmail.getId());
        }
    }

    /**
     * Creates an email notifying a participant that an event was deleted.
     *
     * @param recipient participant receiving the notification
     * @param sender    authenticated member deleting the event
     * @param event     deleted event
     * @return persisted notification email
     */
    public Email createEventDeletionNotificationEmail(Member recipient, Member sender, Event event) {
        String eventName = event.getName();
        Map<String, String> args = Map.of(MEMBER_NAME, recipient.formatFullName(), "eventName", eventName);
        String htmlBody = renderEmailTemplate("mail/event-deleted", args);
        String subject = messageSource.getMessage(
                "event.deleted.subject", new Object[] {eventName}, "Anlass abgesagt: " + eventName, locale);
        String plain = messageSource.getMessage(
                "event.deleted.plain",
                new Object[] {eventName},
                "Der Anlass \"" + eventName + "\" wurde geloescht und findet nicht statt.",
                locale);

        Email message = new Email(recipient, sender, subject, htmlBody, plain, null);
        return self.saveEmail(message);
    }

    /**
     * Creates a notification email confirming that the email address has been changed.
     * This is sent to both the old and the new email address after a successful change.
     *
     * @param recipientEmail The email address to send the notification to (old or new).
     * @param member         The member whose email was changed.
     * @param oldEmail       The previous email address.
     * @param newEmail       The new email address.
     * @return An Email object containing the notification email to be sent.
     */
    public Email createEmailChangedNotificationEmail(
            String recipientEmail, Member member, String oldEmail, String newEmail) {
        String memberName = member.formatFullName();

        Map<String, String> args = Map.of(MEMBER_NAME, memberName, "oldEmail", oldEmail, "newEmail", newEmail);
        String htmlBody = renderEmailTemplate("mail/email-changed", args);

        String subject =
                messageSource.getMessage("email.change.confirmed.subject", null, "E-Mail-Adresse geändert", locale);
        String plain = messageSource.getMessage(
                "email.change.confirmed.plain",
                new Object[] {oldEmail, newEmail, clubName},
                "Deine E-Mail-Adresse wurde von " + oldEmail + " auf " + newEmail + " geändert.",
                locale);

        Email message = new Email(recipientEmail, member, subject, htmlBody, plain, null);
        return self.saveEmail(message);
    }

    /**
     * Creates an email to send the email change confirmation link to the user.
     *
     * @param member     The member who requested the email change.
     * @param changeLink The link to confirm the email change.
     * @param newEmail   The new email address.
     * @return An Email object containing the notification email to be sent.
     */
    public Email createEmailChangeEmail(Member member, String changeLink, String newEmail) {
        String memberName = member.formatFullName();

        Map<String, String> args = Map.of(MEMBER_NAME, memberName, "changeLink", changeLink, "newEmail", newEmail);
        String htmlBody = renderEmailTemplate("mail/email-change", args);

        String subject = messageSource.getMessage("email.change.subject", null, "E-Mail-Wechsel bestätigen", locale);
        String plain = messageSource.getMessage(
                "email.change.plain", new Object[] {newEmail, changeLink}, "E-Mail-Wechsel bestätigen", locale);

        Email message = new Email(newEmail, member, subject, htmlBody, plain, null);
        return self.saveEmail(message);
    }

    /**
     * Renders the email template with the provided arguments.
     *
     * @param templatePath path to the thymeleaf template
     * @param args         Map containing Arguments to be passed to the template.
     *                     The keys of the map should correspond to the variable names in the template.
     * @return rendered HTML as string
     */
    private String renderEmailTemplate(String templatePath, Map<String, String> args) {
        Context context = new Context(LocaleContextHolder.getLocale());
        args.forEach(context::setVariable);
        try {
            return templateEngine.process(templatePath, context);
        } catch (TemplateInputException e) {
            LOGGER.error("Error rendering email template: {}", e.getMessage());
            throw new ApiException(ErrorCode.TEMPLATE_RENDERING_EXCEPTION);
        }
    }

    /**
     * Creates an email from the provided EmailDto.
     *
     * @param emailDto The EmailDto containing the email details.
     * @param sender   The sender of the email.
     * @param isAdmin  true if the sender is an admin
     */
    @Transactional
    public void createEmail(EmailDto emailDto, Member sender, boolean isAdmin) {
        validateCreateEmailDto(emailDto);
        validateAttachmentDto(emailDto.getAttachments());

        Set<Group> senderGroupSet = sender.getGroupMemberships().stream()
                .filter(GroupMember::isGroupLeader)
                .map(GroupMember::getGroup)
                .collect(Collectors.toSet());

        Set<Event> senderEventSet = eventRepository.findAllByOrganiser(sender);

        Set<Member> receivers = new HashSet<>();
        receivers.addAll(processReceiverMembers(emailDto, senderGroupSet, isAdmin));
        receivers.addAll(processReceiverGroups(emailDto, senderGroupSet, isAdmin));
        receivers.addAll(processReceiverEvents(emailDto, senderEventSet, isAdmin));
        if (receivers.isEmpty()) {
            throw new ApiException(ErrorCode.EMAIL_RECIPIENTS_NULL);
        }

        sendMassEmailsWithReceiverSet(receivers, emailDto, sender);
    }

    /**
     * Creates a password reset link for the given user account and token.
     *
     * @param token the token
     * @return the password reset link
     */
    private String createResetLink(String token) {
        String normalizedFrontendDomain = frontendDomain.endsWith("/")
                ? frontendDomain.substring(0, frontendDomain.length() - 1)
                : frontendDomain;
        return String.format("%s/reset-password?token=%s", normalizedFrontendDomain, token);
    }

    /**
     * Resolves and validates recipient members from the given {@link EmailDto}.
     *
     * <p>Each member must exist and share at least one group with the sender.</p>
     *
     * @param emailDto       the email data containing recipient member IDs
     * @param senderGroupSet groups led by the sender
     * @param isAdmin        true if the sender is an admin
     * @return set of valid recipient members
     */
    private Set<Member> processReceiverMembers(EmailDto emailDto, Set<Group> senderGroupSet, boolean isAdmin) {
        Set<Member> receivers = new HashSet<>();
        for (UUID memberId : emailDto.getReceiverMembers()) {
            Member tmpMember =
                    memberRepository.findById(memberId).orElseThrow(() -> new ApiException(ErrorCode.MEMBER_NOT_FOUND));
            boolean sharesGroup = tmpMember.getGroupMemberships().stream()
                    .map(GroupMember::getGroup)
                    .anyMatch(senderGroupSet::contains);
            if (!sharesGroup && !isAdmin) {
                throw new ApiException(ErrorCode.NOT_TRAINER_OF_MEMBER);
            }
            receivers.add(tmpMember);
        }
        return receivers;
    }

    /**
     * Resolves and validates recipient groups from the given {@link EmailDto}.
     *
     * <p>Each group must exist and be led by the sender; all its members are added as recipients.</p>
     *
     * @param emailDto       the email data containing recipient group IDs
     * @param senderGroupSet groups led by the sender
     * @param isAdmin        true if the sender is an admin
     * @return set of members belonging to valid groups
     * @throws IllegalArgumentException if a group is not found
     */
    private Set<Member> processReceiverGroups(EmailDto emailDto, Set<Group> senderGroupSet, boolean isAdmin) {
        Set<Member> receivers = new HashSet<>();
        for (UUID groupId : emailDto.getReceiverGroups()) {
            Group tmpGroup =
                    groupRepository.findById(groupId).orElseThrow(() -> new ApiException(ErrorCode.GROUP_NOT_FOUND));
            if (!senderGroupSet.contains(tmpGroup) && !isAdmin) {
                throw new ApiException(ErrorCode.NOT_TRAINER_OF_GROUP);
            }
            // add all members of that group as receivers
            tmpGroup.getGroupMemberships().stream().map(GroupMember::getMember).forEach(receivers::add);
        }
        return receivers;
    }

    /**
     * Resolves and validates recipient events from the given {@link EmailDto}.
     *
     * <p>Each event must exist and be led by the sender; all its members are added as recipients.</p>
     *
     * @param emailDto       the email data containing recipient group IDs
     * @param senderEventSet events led by the sender
     * @param isAdmin        true if the sender is an admin
     * @return set of members belonging to valid groups
     * @throws IllegalArgumentException if a group is not found
     */
    private Set<Member> processReceiverEvents(EmailDto emailDto, Set<Event> senderEventSet, boolean isAdmin) {
        Set<Member> receivers = new HashSet<>();
        for (UUID eventId : emailDto.getReceiverEvents()) {
            Event tmpEvent =
                    eventRepository.findById(eventId).orElseThrow(() -> new ApiException(ErrorCode.EVENT_NOT_FOUND));
            if (!senderEventSet.contains(tmpEvent) && !isAdmin) {
                throw new ApiException(ErrorCode.NOT_ORGANIZER_OF_EVENT);
            }
            // add all attendees of that event as receivers
            tmpEvent.getEventEntries().stream()
                    .filter(entry -> entry.getStatus() == EventParticipationStatus.ACCEPTED)
                    .map(EventEntry::getMember)
                    .forEach(receivers::add);
        }
        return receivers;
    }

    /**
     * Creates and persists an {@link Email} for each receiver and triggers sending.
     *
     * <p>If a transaction is active, sending is deferred until after commit;
     * otherwise it is triggered immediately.</p>
     *
     * @param receivers the validated recipient members
     * @param emailDto  the email data
     * @param sender    the sending member
     */
    private void sendMassEmailsWithReceiverSet(Set<Member> receivers, EmailDto emailDto, Member sender) {
        for (Member receiver : receivers) {
            Email email = new Email(
                    receiver,
                    sender,
                    emailDto.getSubject(),
                    emailDto.getBody(),
                    emailDto.getBody(),
                    emailDto.getReplyToEmail());
            self.saveEmail(email);
            if (!isCalendarInviteEmpty(emailDto.getCalendarInvite())) {
                createIcsFile(emailDto.getCalendarInvite(), email);
            }
            processAndSaveAttachments(email, emailDto.getAttachments());
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        self.sendEmail(email.getId());
                    }
                });
            } else {
                self.sendEmail(email.getId());
            }
        }
    }

    /**
     * Triggers email delivery immediately or defers it until after the surrounding transaction commits.
     *
     * @param emailId the id of the persisted email to send
     */
    private void scheduleEmailDelivery(UUID emailId) {
        EmailService asyncEmailService = self == null ? this : self;
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    asyncEmailService.sendEmail(emailId);
                }
            });
            return;
        }

        asyncEmailService.sendEmail(emailId);
    }

    /**
     * Returns true when the given CalendarInviteDto is null or contains no meaningful data.
     *
     * @param invite the CalendarInviteDto to check
     * @return true if the invite is empty, false otherwise
     */
    private static boolean isCalendarInviteEmpty(CalendarInviteDto invite) {
        if (invite == null) {
            return true;
        }
        boolean startAndEndMissing = (invite.getStartTime() == null && invite.getEndTime() == null);
        boolean titleEmpty = (invite.getTitle() == null || invite.getTitle().isEmpty());
        boolean locationEmpty =
                (invite.getLocation() == null || invite.getLocation().isEmpty());
        boolean descriptionEmpty =
                (invite.getDescription() == null || invite.getDescription().isEmpty());
        return startAndEndMissing && titleEmpty && locationEmpty && descriptionEmpty;
    }

    /**
     * Processes and saves attachments associated with the specified email.
     *
     * @param email       the email to which the attachments belong
     * @param attachments the list of attachment DTOs to be processed and saved; if null or empty, no action is taken
     */
    private void processAndSaveAttachments(Email email, List<AttachmentDto> attachments) {
        if (attachments.isEmpty()) {
            return;
        }

        for (AttachmentDto dto : attachments) {
            EmailAttachment attachment =
                    new EmailAttachment(dto.getFilename(), dto.getContentType(), dto.getContent(), email);

            emailAttachmentRepository.save(attachment);
        }
    }

    /**
     * Validates the EmailDto before creating an email.
     *
     * @param emailDto The EmailDto to validate
     */
    private static void validateCreateEmailDto(EmailDto emailDto) {
        if (emailDto == null) {
            throw new ApiException(ErrorCode.EMAIL_DTO_NULL);
        }
        if (emailDto.getSubject().isEmpty()) {
            throw new ApiException(ErrorCode.EMAIL_SUBJECT_NULL);
        }
        if (emailDto.getBody().isEmpty()) {
            throw new ApiException(ErrorCode.EMAIL_BODY_NULL);
        }
        if (emailDto.getReplyToEmail().isEmpty()) {
            throw new ApiException(ErrorCode.EMAIL_REPLYTO_NULL);
        }
    }

    /**
     * Creates an ics file for the given event details and stores it as an EmailAttachment.
     *
     * @param eventDetails The details of the event for which the ics file should be created
     * @param email        The email to which the ics file should be attached
     */
    private void createIcsFile(CalendarInviteDto eventDetails, Email email) {
        Temporal temStart = eventDetails.getStartTime().toInstant();
        Temporal temEnd = eventDetails.getEndTime().toInstant();

        VEvent meeting = new VEvent(temStart, temEnd, eventDetails.getTitle());
        meeting.add(new Uid(UUID.randomUUID().toString()));
        meeting.add(new Description(eventDetails.getDescription()));
        meeting.add(new Location(eventDetails.getLocation()));

        Calendar calendar = new Calendar();
        calendar.add(new ProdId("-//" + clubName + "//EN"));
        calendar.add(new Version.Factory().createProperty(Version.VALUE_2_0));
        calendar.add(new CalScale.Factory().createProperty(CalScale.VALUE_GREGORIAN));
        calendar.add(meeting);

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            CalendarOutputter outputter = new CalendarOutputter();
            outputter.output(calendar, baos);
            byte[] data = baos.toByteArray();

            String fileName =
                    (eventDetails.getTitle() == null || eventDetails.getTitle().isEmpty())
                            ? "invite.ics"
                            : (FILENAME_SANITIZE_PATTERN
                                            .matcher(eventDetails.getTitle())
                                            .replaceAll("_") + ".ics");
            EmailAttachment attachment = new EmailAttachment(fileName, "text/calendar", data, email);
            emailAttachmentRepository.save(attachment);
        } catch (IOException e) {
            LOGGER.error("Error creating ics file: {}", e.getMessage());
            throw new ApiException(ErrorCode.ICS_FILE_CREATION_EXCEPTION);
        }
    }

    /**
     * Validates attachments (structure, size, and allowed file types).
     *
     * @param attachments list of attachments to validate
     * @throws IllegalArgumentException if any attachment is invalid or total size exceeds limit
     */
    private static void validateAttachmentDto(List<AttachmentDto> attachments) {
        if (attachments.isEmpty()) {
            return;
        }
        long totalSize = 0;
        for (AttachmentDto attachment : attachments) {
            if (attachment.getFilename().isBlank()) {
                throw new ApiException(ErrorCode.EMAIL_ATTACHMENT_FILENAME_NULL);
            }
            if (!EmailAttachment.isAllowedContentType(attachment.getContentType())) {
                throw new ApiException(ErrorCode.EMAIL_ATTACHMENT_CONTENTTYPE_INVALID);
            }
            if (attachment.getContent().length == 0) {
                throw new ApiException(ErrorCode.EMAIL_ATTACHMENT_CONTENTTYPE_NULL);
            }
            totalSize += attachment.getContent().length;
        }
        if (totalSize > MAX_TOTAL_ATTACHMENT_SIZE) {
            throw new ApiException(ErrorCode.EMAIL_ATTACHMENT_SIZE_TOO_BIG);
        }
    }
}
