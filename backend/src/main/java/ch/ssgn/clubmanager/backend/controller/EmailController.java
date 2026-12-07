package ch.ssgn.clubmanager.backend.controller;

import ch.ssgn.clubmanager.backend.api.CommunicationApi;
import ch.ssgn.clubmanager.backend.entity.Member;
import ch.ssgn.clubmanager.backend.entity.Role;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.model.EmailDto;
import ch.ssgn.clubmanager.backend.repository.MemberRepository;
import ch.ssgn.clubmanager.backend.security.AuthenticatedUserProvider;
import ch.ssgn.clubmanager.backend.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller for Email endpoints.
 */
@RestController
public class EmailController implements CommunicationApi {

    private static final Logger LOGGER = LoggerFactory.getLogger(EmailController.class);
    private final EmailService emailService;
    private final MemberRepository memberRepository;
    private final AuthenticatedUserProvider authenticatedUserProvider;

    /**
     * Constructor of EmailController
     * @param emailService the service for sending emails
     */
    public EmailController(
            EmailService emailService,
            MemberRepository memberRepository,
            AuthenticatedUserProvider authenticatedUserProvider) {
        this.emailService = emailService;
        this.memberRepository = memberRepository;
        this.authenticatedUserProvider = authenticatedUserProvider;
    }

    /**
     * POST /communication/email: Send an email
     *
     * @param emailDto Object containing the email data (required)
     * @return Email processed successfully (status code 202)
     * or Bad Request (status code 400)
     * or Not authorized (status code 401)
     * or Forbidden (status code 403)
     * or Unprocessable Entity - the request was well-formed but contains semantic errors
     * or Internal Server Error (status code 500)
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<Void> sendEmail(EmailDto emailDto) {
        UserAccount userAccount = authenticatedUserProvider.getCurrentUserAccount();
        LOGGER.info("User '{}' sent email with subject '{}'", userAccount.getEmail(), emailDto.getSubject());
        Member member = memberRepository.findByUserAccount(userAccount).orElseThrow();
        boolean isAdmin = authenticatedUserProvider.hasRole(Role.ADMIN);
        emailService.createEmail(emailDto, member, isAdmin);
        return ResponseEntity.ok().build();
    }
}
