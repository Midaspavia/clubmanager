package ch.ssgn.clubmanager.backend.service;

import ch.ssgn.clubmanager.backend.csv.MemberCsvBean;
import ch.ssgn.clubmanager.backend.entity.Email;
import ch.ssgn.clubmanager.backend.entity.Event;
import ch.ssgn.clubmanager.backend.entity.Member;
import ch.ssgn.clubmanager.backend.entity.Role;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import ch.ssgn.clubmanager.backend.mapper.MemberMapper;
import ch.ssgn.clubmanager.backend.model.ChildOfGuardianDto;
import ch.ssgn.clubmanager.backend.model.FirstAdminRequestDto;
import ch.ssgn.clubmanager.backend.model.ImportErrorDto;
import ch.ssgn.clubmanager.backend.model.ImportResultDto;
import ch.ssgn.clubmanager.backend.model.MemberDto;
import ch.ssgn.clubmanager.backend.model.MemberPageDto;
import ch.ssgn.clubmanager.backend.model.SearchRequestDto;
import ch.ssgn.clubmanager.backend.model.UpdateMemberRoleRequestDto.RoleEnum;
import ch.ssgn.clubmanager.backend.repository.EventRepository;
import ch.ssgn.clubmanager.backend.repository.MemberRepository;
import ch.ssgn.clubmanager.backend.repository.MemberSpecification;
import ch.ssgn.clubmanager.backend.repository.UserAccountRepository;
import ch.ssgn.clubmanager.backend.security.SecurityConfig;
import com.opencsv.CSVWriter;
import com.opencsv.ICSVWriter;
import com.opencsv.bean.CsvToBean;
import com.opencsv.bean.CsvToBeanBuilder;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

/**
 * Service class for the Member entity.
 */
@Service
@Transactional(readOnly = true)
public class MemberService {
    private static final Logger LOGGER = LoggerFactory.getLogger(MemberService.class);
    private static final String ERROR_MSG_MEMBER_NOT_FOUND_WITH_ID = "Member not found with id: ";
    private static final int LINE_NUMBER_START = 2;
    // The reset token is valid for 86400 seconds --> 24 hours
    private static final int EXPIRATION_TIME = 86400;

    private final MemberRepository memberRepository;
    private final MemberMapper memberMapper;
    private final EmailService emailService;
    private final UserAccountRepository userAccountRepository;
    private final MemberService self;
    private final EventRepository eventRepository;
    private final GroupService groupService;
    private final PasswordEncoder passwordEncoder;
    private final PasswordResetTokenService passwordResetTokenService;

    /**
     * Constructor for MemberService.
     *
     * @param memberRepository The repository for Member entities.
     * @param memberMapper     The mapper for converting between Member and MemberDto.
     * @param emailService     The service for handling email operations.
     * @param userAccountRepository user account repository
     * @param eventRepository  the repository for Event entities
     * @param groupService      the service for Group entities.
     * @param self             A self-reference for circular dependency resolution (Spring only).
     * @param passwordEncoder  the password encoder
     * @param passwordResetTokenService the service for handling password reset tokens
     */
    @Autowired
    public MemberService(
            MemberRepository memberRepository,
            MemberMapper memberMapper,
            EmailService emailService,
            UserAccountRepository userAccountRepository,
            EventRepository eventRepository,
            GroupService groupService,
            @Lazy MemberService self,
            PasswordEncoder passwordEncoder,
            PasswordResetTokenService passwordResetTokenService) {
        this.memberRepository = memberRepository;
        this.memberMapper = memberMapper;
        this.emailService = emailService;
        this.userAccountRepository = userAccountRepository;
        this.eventRepository = eventRepository;
        this.groupService = groupService;
        this.self = self;
        this.passwordEncoder = passwordEncoder;
        LOGGER.debug(
                "MemberService initialized with repository={} mapper={} email={}"
                        + "userAccountRepository={} eventRepository={} groupService={}",
                memberRepository,
                memberMapper,
                emailService,
                userAccountRepository,
                eventRepository,
                groupService);
        this.passwordResetTokenService = passwordResetTokenService;
    }

    /**
     * Backwards-compatible constructor for direct instantiation (tests or manual new).
     * Sets self = this so internal proxy calls still execute the real methods.
     *
     * @param memberRepository The repository for Member entities.
     * @param memberMapper     The mapper for converting between Member and MemberDto.
     * @param emailService     The service for handling email operations.
     * @param userAccountRepository user account repository
     * @param eventRepository  the repository for Event entities
     * @param groupService      the service for Group entities.
     * @param passwordEncoder  the password encoder
     */
    protected MemberService(
            MemberRepository memberRepository,
            MemberMapper memberMapper,
            EmailService emailService,
            UserAccountRepository userAccountRepository,
            EventRepository eventRepository,
            GroupService groupService,
            PasswordEncoder passwordEncoder,
            PasswordResetTokenService passwordResetTokenService) {
        this.memberRepository = memberRepository;
        this.memberMapper = memberMapper;
        this.emailService = emailService;
        this.userAccountRepository = userAccountRepository;
        this.eventRepository = eventRepository;
        this.groupService = groupService;
        this.passwordEncoder = passwordEncoder;
        this.passwordResetTokenService = passwordResetTokenService;
        this.self = this;
        LOGGER.debug(
                "MemberService initialized (direct) with repository={} mapper={} email={} groupService={}",
                memberRepository,
                memberMapper,
                emailService,
                groupService);
    }

    /**
     * Finds all members in the database.
     *
     * @return A list of all members.
     */
    public List<MemberDto> findAll() {
        LOGGER.debug("findAll called");
        List<MemberDto> result = memberMapper.toMemberDtos(memberRepository.findAll());
        LOGGER.info("findAll returning {} members", result.size());
        return result;
    }

    /**
     * Finds all members in the database with pagination.
     *
     * @param page The page number to retrieve (1-based).
     * @param size The number of members per page.
     * @return A Page containing the members for the requested page and pagination information.
     */
    public Page<MemberDto> findAllWithPagination(int page, int size, UserAccount requestingUser) {
        if (page < 1) {
            LOGGER.warn("findAllWithPagination called with invalid page number: {}", page);
            throw new ApiException(ErrorCode.PAGE_NUMBER_NOT_POSITIVE);
        }

        if (size < 1) {
            LOGGER.warn("findAllWithPagination called with invalid page size: {}", size);
            throw new ApiException(ErrorCode.PAGE_SIZE_NOT_POSITIVE);
        }

        LOGGER.debug("findAllWithPagination called with page={} size={}", page, size);
        Pageable pageable =
                PageRequest.of(page - 1, size, Sort.by(Sort.Order.asc("lastName"), Sort.Order.asc("firstName")));

        Specification<Member> specification =
                (Root<Member> root, CriteriaQuery<?> query, CriteriaBuilder cb) -> cb.conjunction();
        if (requestingUser != null && requestingUser.getRole() == Role.TRAINER) {
            specification = specification.and(MemberSpecification.visibleToTrainer(requestingUser.getId()));
        }

        Page<Member> pageMember = memberRepository.findAll(specification, pageable);
        List<MemberDto> memberDtoList = memberMapper.toMemberDtos(pageMember.getContent());

        if (requestingUser != null && requestingUser.getRole() == Role.TRAINER) {
            memberDtoList = removeDetailInformation(memberDtoList);
        }

        Page<MemberDto> pageMemberDto = new PageImpl<>(memberDtoList, pageable, pageMember.getTotalElements());

        LOGGER.info(
                "findAllWithPagination returning {} members for page={} size={}",
                pageMemberDto.getContent().size(),
                page,
                size);
        return pageMemberDto;
    }

    /**
     * Finds a member by its ID.
     *
     * @param id The ID of the member to find.
     *
     */
    public MemberDto findById(UUID id) {
        if (id == null) {
            LOGGER.warn("findById called with null id");
            throw new ApiException(ErrorCode.UUID_NULL);
        }

        LOGGER.debug("findById called with id={}", id);
        Member member = memberRepository.findById(id).orElseThrow(() -> {
            LOGGER.info("No member found with id={}", id);
            return new ApiException(ErrorCode.MEMBER_NOT_FOUND);
        });

        MemberDto dto = memberMapper.toMemberDto(member);
        LOGGER.info("Member found with id={}", id);
        return dto;
    }

    /**
     * Finds a member entity by its ID.
     *
     * @param id The ID of the member to find.
     * @return The member entity.
     */
    public Member findEntityById(UUID id) {
        if (id == null) {
            LOGGER.warn("findEntityById called with null id");
            throw new ApiException(ErrorCode.UUID_NULL);
        }

        LOGGER.debug("findEntityById called with id={}", id);
        return memberRepository.findById(id).orElseThrow(() -> {
            LOGGER.info("No member entity found with id={}", id);
            return new ApiException(ErrorCode.MEMBER_NOT_FOUND);
        });
    }

    /**
     * Deletes a member by its ID.
     *
     * @param id The ID of the member to delete.
     *
     */
    @Transactional
    public void deleteById(UUID id) {
        LOGGER.debug("deleteById called with id={}", id);

        List<Member> childrenMembers = memberRepository.findByGuardianId(id);
        if (!childrenMembers.isEmpty()) {
            List<ChildOfGuardianDto> childrenOfGuardian = childrenMembers.stream()
                    .map((Member m) -> {
                        ChildOfGuardianDto childOfGuardian = new ChildOfGuardianDto();
                        childOfGuardian.setId(m.getId());
                        childOfGuardian.setFirstName(m.getFirstName());
                        childOfGuardian.setLastName(m.getLastName());
                        return childOfGuardian;
                    })
                    .toList();

            String blockingMembers = formatBlockingMemberMessage(childrenOfGuardian);
            LOGGER.debug("deleteById called with blockingMembers={}", blockingMembers);

            throw new ApiException(ErrorCode.GUARDIAN_CONFLICT, blockingMembers);
        }

        Member memberToDelete = findEntityById(id);
        Set<Event> organisedEvents = eventRepository.findAllByOrganiser(memberToDelete);

        for (Event event : organisedEvents) {
            event.setOrganiser(null); // Remove the deleted Member as organiser of their events
            LOGGER.atInfo().log(
                    "Removed {} as organiser for event: {}", memberToDelete.formatFullName(), event.getName());
        }
        memberRepository.deleteById(id);
        LOGGER.info("Member deleted with id={}", id);
    }

    /**
     * Formats a comma separated message listing the children of a guardian that are blocking the deletion.
     * Message format {firstName} {lastName} (id: {id}), {firstName} {lastName} (id: {id}), ...
     * @param childrenOfGuardian list of blocking children
     * @return formatted string or empty string if list is empty
     */
    private static String formatBlockingMemberMessage(List<ChildOfGuardianDto> childrenOfGuardian) {
        return childrenOfGuardian.stream()
                .map(child -> child.getFirstName() + " " + child.getLastName() + " (id: " + child.getId() + ")")
                .reduce((a, b) -> a + ", " + b)
                .orElse("");
    }

    /**
     * Updates the attributes of a member.
     *
     * @param id        UUID of the member
     * @param memberDto MemberDto containing the new information
     * @return the updated member
     */
    @Transactional
    public MemberDto updateMember(UUID id, MemberDto memberDto) {
        if (id == null) {
            LOGGER.warn("updateMember called with null id");
            throw new ApiException(ErrorCode.UUID_NULL);
        }
        if (memberDto == null) {
            LOGGER.warn("updateMember called with null member");
            throw new ApiException(ErrorCode.MEMBER_NULL);
        }

        Member existing = memberRepository.findById(id).orElseThrow(() -> {
            LOGGER.warn("Member not found with id: {}", id);
            return new ApiException(ErrorCode.MEMBER_NOT_FOUND);
        });

        memberMapper.updateMemberFromDto(memberDto, existing);

        setOrUpdateGuardian(memberDto, existing);
        Member updatedMember = memberRepository.save(existing);

        return memberMapper.toMemberDto(updatedMember);
    }

    /**
     * Creates a new member in the database.
     *
     * @param memberDto The MemberDto containing the information of the member to create.
     * @return The created member as MemberDto.
     */
    @Transactional
    public MemberDto create(MemberDto memberDto, Member sender) {
        LOGGER.info("Creating member {} {}", memberDto.getFirstName(), memberDto.getLastName());

        Member member = memberMapper.toMember(memberDto);

        setOrUpdateGuardian(memberDto, member);

        try {
            Member savedMember = memberRepository.save(member);
            memberRepository.flush();

            groupService.addMemberToDefaultGroup(savedMember.getId());

            String passwordResetToken =
                    passwordResetTokenService.createPasswordResetToken(savedMember.getUserAccount(), EXPIRATION_TIME);

            Email memberCreatedNotification =
                    emailService.createMemberCreatedNotification(savedMember, sender, passwordResetToken);
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        emailService.sendEmail(memberCreatedNotification.getId());
                    }
                });
            } else {
                // No transaction active (e.g. in unit tests). Send email immediately.
                emailService.sendEmail(memberCreatedNotification.getId());
            }

            return memberMapper.toMemberDto(savedMember);
        } catch (DataIntegrityViolationException e) {
            LOGGER.warn("Member with email {} already exists. \n{}", memberDto.getEmail(), e.getMessage());
            throw new ApiException(ErrorCode.MEMBER_DUPLICATE);
        }
    }

    /**
     * Creates the initial admin member without requiring an authenticated sender.
     *
     * @param request payload for the initial admin containing member data and password
     * @return created member
     */
    @Transactional
    public MemberDto createFirstAdmin(FirstAdminRequestDto request) {
        MemberDto memberDto = request.getMember();
        LOGGER.info("Creating first admin member {} {}", memberDto.getFirstName(), memberDto.getLastName());

        Member member = memberMapper.toMember(memberDto);
        member.getUserAccount().setRole(Role.ADMIN);

        if (!SecurityConfig.isSecurePassword(request.getPassword())) {
            LOGGER.warn("Attempted to create first admin with insecure password");
            throw new ApiException(ErrorCode.WEAK_PASSWORD);
        }

        member.getUserAccount().setPasswordHash(passwordEncoder.encode(request.getPassword()));

        try {
            Member savedMember = memberRepository.save(member);
            memberRepository.flush();
            groupService.addMemberToDefaultGroup(savedMember.getId());
            return memberMapper.toMemberDto(savedMember);
        } catch (DataIntegrityViolationException e) {
            LOGGER.warn("Member with email {} already exists. \n{}", memberDto.getEmail(), e.getMessage());
            throw new ApiException(ErrorCode.MEMBER_DUPLICATE);
        }
    }

    /**
     * Searches the database for a member. Supports pagination (1-based)
     *
     * @param searchRequestDto The search request
     * @param userAccount      The user account of the user who is searching for members
     * @return Page with all matched members
     */
    public MemberPageDto searchMembers(SearchRequestDto searchRequestDto, UserAccount userAccount) {
        int page = searchRequestDto.getPage();
        if (page < 1) {
            LOGGER.warn("searchMembers called with invalid page number: {}", page);
            throw new ApiException(ErrorCode.PAGE_NUMBER_NOT_POSITIVE);
        }
        int size = searchRequestDto.getSize();
        if (size < 1) {
            LOGGER.warn("searchMembers called with invalid page size: {}", size);
            throw new ApiException(ErrorCode.PAGE_SIZE_NOT_POSITIVE);
        }

        Page<Member> matchingMembers = getMatchingMembers(searchRequestDto, userAccount);
        List<MemberDto> memberDtoList = memberMapper.toMemberDtos(matchingMembers.getContent());

        if (userAccount != null && userAccount.getRole() == Role.TRAINER) {
            memberDtoList = removeDetailInformation(memberDtoList);
        }

        return new MemberPageDto(
                memberDtoList,
                matchingMembers.getNumber() + 1,
                matchingMembers.getSize(),
                (int) matchingMembers.getTotalElements(),
                matchingMembers.getTotalPages());
    }

    /**
     * Exports members as CSV. If searchRequestDto is null exports all members, otherwise exports filtered members.
     *
     * @param searchRequestDto optional filter
     * @return a Resource containing the CSV bytes
     */
    public Resource exportMembersToCsv(SearchRequestDto searchRequestDto, UserAccount userAccount) {
        List<MemberDto> members;

        if (searchRequestDto == null) {
            searchRequestDto = new SearchRequestDto();
            searchRequestDto.setSize(Integer.MAX_VALUE);
            searchRequestDto.setPage(1);
        }

        MemberPageDto page = searchMembers(searchRequestDto, userAccount);
        members = page.getContent();
        String[] header = buildCsvHeader(userAccount);

        try (StringWriter sw = new StringWriter();
                PrintWriter pw = new PrintWriter(sw);
                ICSVWriter csvWriter = new CSVWriter(pw)) {

            csvWriter.writeNext(header, false);

            for (MemberDto m : members) {
                String[] row = memberMapper.toCsvRow(m, userAccount);
                csvWriter.writeNext(row, false);
            }

            csvWriter.flush();
            byte[] bytes = sw.toString().getBytes(StandardCharsets.UTF_8);
            return new ByteArrayResource(bytes);

        } catch (IOException e) {
            LOGGER.error("Error exporting members as a CSV file: {}", e.getMessage(), e);
            throw new ApiException(ErrorCode.CSV_FILE_CREATION_EXCEPTION);
        }
    }

    private static String[] buildCsvHeader(UserAccount userAccount) {
        if (userAccount != null && userAccount.getRole() == Role.TRAINER) {
            return new String[] {"vorname", "nachname", "geburtsdatum", "email", "telefon", "geschlecht"};
        }

        return new String[] {
            "vorname",
            "nachname",
            "ahv",
            "lizenznummer",
            "geburtsdatum",
            "email",
            "telefon",
            "strasse",
            "land",
            "stadt",
            "postleitzahl",
            "eintrittsdatum",
            "geschlecht",
            "nationalitaet",
            "kommentar"
        };
    }

    /**
     * Sets or updates the guardian of a member based on the provided MemberDto.
     * If the MemberDto contains a guardian ID, it retrieves the corresponding Member entity and sets it as the guardian
     * of the existing member. If the guardian ID is not found, it throws an IllegalArgumentException.
     *
     * @param memberDto The MemberDto containing the guardian information.
     * @param existing  The existing Member entity to update.
     */
    private void setOrUpdateGuardian(MemberDto memberDto, Member existing) {
        if (memberDto.getGuardian() != null) {
            Member guardian = memberRepository
                    .findById(memberDto.getGuardian())
                    .orElseThrow(() -> new ApiException(ErrorCode.MEMBER_NOT_FOUND));
            existing.setGuardian(guardian);

            LOGGER.debug(
                    "Guardian set for member {} {} with guardian id={}",
                    existing.getFirstName(),
                    existing.getLastName(),
                    memberDto.getGuardian());

            Email guardianNotification = emailService.createGuardianNotificationEmail(existing, guardian);
            emailService.sendEmail(guardianNotification.getId());
        } else {
            existing.setGuardian(null);
        }
    }

    /**
     * Searches the database for members matching the given search criteria.
     *
     * @param searchRequestDto The search request containing the search string,
     *                         group filter, page number, and page size.
     * @param userAccount      The user account of the user who is searching for members.
     * @return Page containing the matching members.
     */
    private Page<Member> getMatchingMembers(SearchRequestDto searchRequestDto, UserAccount userAccount) {
        Pageable pageable = PageRequest.of(searchRequestDto.getPage() - 1, searchRequestDto.getSize());

        String searchString = searchRequestDto.getSearchString();
        List<String> groups = searchRequestDto.getGroups();
        LocalDate from = searchRequestDto.getBirthDateFrom();
        LocalDate to = searchRequestDto.getBirthDateTo();

        Specification<Member> spec = MemberSpecification.searchMembers(searchString, groups, from, to);

        if (userAccount != null && userAccount.getRole() == Role.TRAINER) {
            spec = spec.and(MemberSpecification.visibleToTrainer(userAccount.getId()));
        }

        return memberRepository.findAll(spec, pageable);
    }

    /**
     * Imports members from a CSV file.
     *
     * @param file      CSV file containing member data
     * @param separator (optional) The separator used in the CSV file (default is comma)
     * @return An ImportResultDto containing the results of the import operation,
     * including the number of processed, created, and updated records,
     * as well as any errors encountered during the import.
     */
    @Transactional
    public ImportResultDto importMembersFromCsv(MultipartFile file, String separator, Member sender) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(ErrorCode.FILE_MISSING);
        }
        if (separator == null || separator.isEmpty()) {
            separator = ",";
        }
        if (separator.length() != 1) {
            throw new ApiException(ErrorCode.SEPARATOR_TOO_LONG);
        }

        ResultProcessingBeans processedBeans;

        try (BufferedReader reader =
                new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {

            CsvToBean<MemberCsvBean> csvToBean = new CsvToBeanBuilder<MemberCsvBean>(reader)
                    .withType(MemberCsvBean.class)
                    .withSeparator(separator.charAt(0))
                    .withIgnoreLeadingWhiteSpace(true)
                    .withSkipLines(0)
                    .build();

            processedBeans = processBeans(csvToBean);

        } catch (Exception ex) {
            LOGGER.warn("Fehler beim Lesen der CSV-Datei: {}", ex.getMessage(), ex);
            throw new ApiException(ErrorCode.CSV_FILE_READ_EXCEPTION);
        }

        boolean validForImport = processedBeans.validForImport();
        Map<Integer, MemberDto> uniqueMembers = processedBeans.uniqueMembers();
        List<ImportErrorDto> errors = processedBeans.errors();

        int importedCount = 0;
        // Mitglieder speichern
        if (validForImport) {
            for (Map.Entry<Integer, MemberDto> entry : uniqueMembers.entrySet()) {
                int lineNumber = entry.getKey();
                MemberDto member = entry.getValue();
                try {
                    self.create(member, sender);
                    importedCount++;
                } catch (IllegalArgumentException | DataAccessException e) {
                    LOGGER.warn("Failed to create member from CSV line {}: {}", lineNumber, e.getMessage(), e);
                    ImportErrorDto error = new ImportErrorDto();
                    error.setLine(lineNumber);
                    error.setMessage(e.getMessage());
                    errors.add(error);
                }
            }
        }

        ImportResultDto result = new ImportResultDto();
        result.setCreated(importedCount);
        result.setErrors(errors);

        return result;
    }

    /**
     * Processes the beans parsed from the CSV file, validating them and collecting any errors.
     *
     * @param csvToBean The CsvToBean object containing the parsed beans.
     * @return ResultProcessingBeans containing hasError, uniqueMembers and errors.
     */
    private ResultProcessingBeans processBeans(CsvToBean<MemberCsvBean> csvToBean) {
        Map<Integer, MemberDto> uniqueMembers = new HashMap<>();
        List<ImportErrorDto> errors = new ArrayList<>();
        int lineNumber = LINE_NUMBER_START;
        boolean hasError = false;
        for (MemberCsvBean bean : csvToBean) {
            try {
                MemberDto member = memberMapper.mapCsvBeanToMemberDto(bean);

                List<ImportErrorDto> lineErrors = validateMemberDto(member, lineNumber);
                if (!lineErrors.isEmpty()) {
                    errors.addAll(lineErrors);
                    hasError = true;
                } else if (uniqueMembers.containsValue(member)) {
                    ImportErrorDto error = new ImportErrorDto();
                    error.setLine(lineNumber);
                    error.setMessage("Duplikat in Datei");
                    errors.add(error);
                    hasError = true;
                } else {
                    uniqueMembers.put(lineNumber, member);
                }
            } catch (IllegalArgumentException e) {
                LOGGER.warn("Fehler beim Verarbeiten der CSV-Zeile {}: {}", lineNumber, e.getMessage(), e);
                ImportErrorDto error = new ImportErrorDto();
                error.setLine(lineNumber);
                error.setMessage("Fehler beim Verarbeiten der CSV-Zeile");
                errors.add(error);
                hasError = true;
            }
            lineNumber++;
        }

        return new ResultProcessingBeans(!hasError, uniqueMembers, errors);
    }

    /**
     * Validates the given MemberDto, checking for required fields and returning a list of any validation errors found.
     *
     * @param member     The MemberDto to validate.
     * @param lineNumber The line number in the CSV file corresponding to the MemberDto, used for error reporting.
     * @return A list of ImportErrorDto objects representing any validation errors found,
     * or an empty list if the MemberDto is valid.
     */
    private static List<ImportErrorDto> validateMemberDto(MemberDto member, int lineNumber) {
        List<ImportErrorDto> errors = new ArrayList<>();
        if (null == member.getFirstName() || member.getFirstName().isEmpty()) {
            ImportErrorDto error = new ImportErrorDto();
            error.setLine(lineNumber);
            error.setMessage("No firstname in line " + lineNumber);
            errors.add(error);
        }
        if (null == member.getLastName() || member.getLastName().isEmpty()) {
            ImportErrorDto error = new ImportErrorDto();
            error.setLine(lineNumber);
            error.setMessage("No lastname in line " + lineNumber);
            errors.add(error);
        }
        if (null == member.getEmail() || member.getEmail().isEmpty()) {
            ImportErrorDto error = new ImportErrorDto();
            error.setLine(lineNumber);
            error.setMessage("No email in line " + lineNumber);
            errors.add(error);
        }
        return errors;
    }

    /**
     * Updates the role of a user account.
     *
     * @param id   the id of the user account to update
     * @param role the new role of the user account
     */
    @Transactional
    public void updateRole(UUID id, RoleEnum role) {
        Member member = memberRepository.findById(id).orElseThrow(() -> {
            LOGGER.warn(ERROR_MSG_MEMBER_NOT_FOUND_WITH_ID + id);
            return new ApiException(ErrorCode.MEMBER_NOT_FOUND);
        });
        UserAccount user = userAccountRepository.findByEmail(member.getEmail()).orElseThrow(() -> {
            LOGGER.warn("User account not found with id: {}", id);
            return new ApiException(ErrorCode.USER_ACCOUNT_NOT_FOUND);
        });
        Role newRole = Role.valueOf(role.name());
        if (user.getRole() == newRole) {
            throw new ApiException(ErrorCode.ROLE_UNCHANGED);
        }
        user.setRole(newRole);
        userAccountRepository.save(user);
    }

    /**
     * Removes detailed information from the given list of MemberDto objects,
     * returning a new list of MemberDto objects with only basic information
     * (id, first name, last name, email, phone, birth date, gender, groups).
     *
     * @param members The list of MemberDto objects to remove detailed information from.
     * @return A new list of MemberDto objects with only basic information.
     */
    private static List<MemberDto> removeDetailInformation(List<MemberDto> members) {
        return members.stream()
                .map(memberDto -> {
                    MemberDto dto = new MemberDto();
                    dto.setId(memberDto.getId());
                    dto.setFirstName(memberDto.getFirstName());
                    dto.setLastName(memberDto.getLastName());
                    dto.setEmail(memberDto.getEmail());
                    dto.setPhone(memberDto.getPhone());
                    dto.setBirthDate(memberDto.getBirthDate());
                    dto.setGender(memberDto.getGender());
                    dto.setGroups(memberDto.getGroups());
                    return dto;
                })
                .toList();
    }

    /**
     * Record class to hold the results of processing the beans parsed from the CSV file
     *
     * @param validForImport indicates whether the processed beans are valid for import
     * @param uniqueMembers  a map of line numbers to unique MemberDto objects parsed from the CSV file
     * @param errors         a list of ImportErrorDto objects representing any errors encountered during processing
     */
    private record ResultProcessingBeans(
            boolean validForImport, Map<Integer, MemberDto> uniqueMembers, List<ImportErrorDto> errors) {}
}
