package ch.ssgn.clubmanager.backend.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.ssgn.clubmanager.backend.entity.Email;
import ch.ssgn.clubmanager.backend.entity.Member;
import ch.ssgn.clubmanager.backend.entity.Role;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import ch.ssgn.clubmanager.backend.mapper.MemberMapper;
import ch.ssgn.clubmanager.backend.model.GroupShortDto;
import ch.ssgn.clubmanager.backend.model.ImportResultDto;
import ch.ssgn.clubmanager.backend.model.MemberDto;
import ch.ssgn.clubmanager.backend.model.MemberPageDto;
import ch.ssgn.clubmanager.backend.model.SearchRequestDto;
import ch.ssgn.clubmanager.backend.repository.EventRepository;
import ch.ssgn.clubmanager.backend.repository.MemberRepository;
import ch.ssgn.clubmanager.backend.repository.UserAccountRepository;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class MemberServiceTest {
    private static final Pattern CSV_SPLIT_PATTERN = Pattern.compile("\\r?\\n");

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private MemberMapper memberMapper;

    @Mock
    private EmailService emailService;

    @Mock
    private UserAccountRepository userAccountRepository;

    @Mock
    private GroupService groupService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private PasswordResetTokenService passwordResetTokenService;

    private MemberService memberService;

    private Member member;
    private MemberDto memberDto;
    private Member member2;
    private MemberDto memberDto2;
    private UUID id;
    private UserAccount userAccountAdmin;
    private UserAccount userAccountTrainer;

    @BeforeEach
    void setUp() {
        member = new Member("John", "Doe", "john.doe@example.com");
        member.setPhone("1234567890");
        member.setBirthDate(LocalDate.of(1990, 5, 15));
        member.setAHV("756.1234.5678.97");
        member.setStreet("123 Main Street");
        member.setCity("Zurich");
        member.setPostcode("8000");
        member.setCountry("CHE");
        member.setJoinDate(LocalDate.of(2020, 1, 15));
        member.setGender("MALE");

        memberDto = new MemberDto();
        memberDto.setFirstName("John");
        memberDto.setLastName("Doe");
        memberDto.setEmail("john.doe@example.com");
        memberDto.setPhone("1234567890");
        memberDto.setBirthDate(LocalDate.of(1990, 5, 15));
        memberDto.setAhv("756.1234.5678.97");
        memberDto.setJoinDate(LocalDate.of(2020, 1, 15));
        memberDto.setGroups(Collections.emptyList());
        memberDto.setGender(MemberDto.GenderEnum.MALE);

        member2 = new Member("Jane", "Smith", "jane.smith@example.com");
        member2.setPhone("0987654321");
        member2.setBirthDate(LocalDate.of(1995, 8, 20));
        member2.setAHV("756.9217.0769.85");
        member2.setStreet("456 Oak Avenue");
        member2.setCity("Bern");
        member2.setPostcode("3011");
        member2.setCountry("CHE");
        member2.setJoinDate(LocalDate.of(2021, 6, 1));
        member2.setGender("FEMALE");

        memberDto2 = new MemberDto();
        memberDto2.setFirstName("Jane");
        memberDto2.setLastName("Smith");
        memberDto2.setEmail("jane.smith@example.com");
        memberDto2.setPhone("0987654321");
        memberDto2.setBirthDate(LocalDate.of(1995, 8, 20));
        memberDto2.setAhv("756.9217.0769.85");
        memberDto2.setJoinDate(LocalDate.of(2021, 6, 1));
        memberDto2.setGroups(Collections.emptyList());
        memberDto2.setGender(MemberDto.GenderEnum.FEMALE);

        id = UUID.fromString("019cec37-23c5-7576-bcb4-23733a57763f");
        userAccountAdmin = new UserAccount("admin@test.com");
        userAccountAdmin.setRole(Role.ADMIN);
        userAccountTrainer = new UserAccount("trainer@test.com");
        userAccountTrainer.setRole(Role.TRAINER);
        userAccountTrainer.setId(UUID.fromString("55555555-5555-5555-5555-555555555555"));

        memberService = new MemberService(
                memberRepository,
                memberMapper,
                emailService,
                userAccountRepository,
                eventRepository,
                groupService,
                passwordEncoder,
                passwordResetTokenService);
    }

    @Test
    void findAll_returnsAllMembers() {
        List<Member> members = List.of(member, member2);
        List<MemberDto> memberDtos = List.of(memberDto, memberDto2);

        when(memberRepository.findAll()).thenReturn(members);
        when(memberMapper.toMemberDtos(members)).thenReturn(memberDtos);

        List<MemberDto> result = memberService.findAll();

        assertEquals(2, result.size());
        assertEquals(memberDtos, result);
        verify(memberRepository, times(1)).findAll();
        verify(memberMapper, times(1)).toMemberDtos(members);
    }

    @Test
    void findAll_returnsEmptyList_whenNoMembers() {
        when(memberRepository.findAll()).thenReturn(Collections.emptyList());
        when(memberMapper.toMemberDtos(Collections.emptyList())).thenReturn(Collections.emptyList());

        List<MemberDto> result = memberService.findAll();

        assertTrue(result.isEmpty());
        verify(memberRepository, times(1)).findAll();
    }

    @Test
    void findById_returnsOptionalWithMemberDto_whenFound() {
        when(memberRepository.findById(id)).thenReturn(Optional.of(member));
        when(memberMapper.toMemberDto(member)).thenReturn(memberDto);

        MemberDto result = memberService.findById(id);

        assertNotNull(result);
        assertEquals(memberDto, result);
        verify(memberRepository, times(1)).findById(id);
        verify(memberMapper, times(1)).toMemberDto(member);
    }

    @Test
    void deleteById_deletesMember_whenFound() {
        UUID uuid = UUID.randomUUID();
        when(memberRepository.findById(uuid)).thenReturn(Optional.of(member));
        when(eventRepository.findAllByOrganiser(member)).thenReturn(Set.of());

        assertDoesNotThrow(() -> memberService.deleteById(uuid));

        verify(memberRepository, times(1)).findById(uuid);
        verify(memberRepository, times(1)).deleteById(uuid);
    }

    @Test
    void deleteById_throwsException_whenNotFound() {
        UUID uuid = UUID.randomUUID();
        when(memberRepository.findById(uuid)).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> memberService.deleteById(uuid));
        assertEquals(ErrorCode.MEMBER_NOT_FOUND, ex.getErrorCode());
        verify(memberRepository, times(1)).findById(uuid);
        verify(memberRepository, never()).deleteById(any());
    }

    @Test
    void deleteById_throwsException_whenIdIsNull() {
        ApiException ex = assertThrows(ApiException.class, () -> memberService.deleteById(null));
        assertEquals(ErrorCode.UUID_NULL, ex.getErrorCode());
        verify(memberRepository, never()).findById(any());
        verify(memberRepository, never()).deleteById(any());
    }

    @Test
    void findById_throwsException_whenNotFound() {
        when(memberRepository.findById(id)).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> memberService.findById(id));
        assertEquals(ErrorCode.MEMBER_NOT_FOUND, ex.getErrorCode());
        verify(memberRepository, times(1)).findById(id);
        verify(memberMapper, never()).toMemberDto(any());
    }

    @Test
    void findById_throwsException_whenIdIsNull() {
        ApiException ex = assertThrows(ApiException.class, () -> memberService.findById(null));
        assertEquals(ErrorCode.UUID_NULL, ex.getErrorCode());
        verify(memberRepository, never()).findById(any());
        verify(memberMapper, never()).toMemberDto(any());
    }

    @Test
    void findAllWithPagination_returnsPageOfMembers() {
        int page = 1;
        int size = 1;
        Pageable pageable = PageRequest.of(0, size, Sort.by(Sort.Order.asc("lastName"), Sort.Order.asc("firstName")));
        List<Member> members = List.of(member);
        List<MemberDto> memberDtos = List.of(memberDto);

        when(memberRepository.findAll(ArgumentMatchers.<Specification<Member>>any(), eq(pageable)))
                .thenReturn(new PageImpl<>(members, pageable, 1));
        when(memberMapper.toMemberDtos(members)).thenReturn(memberDtos);

        Page<MemberDto> result = memberService.findAllWithPagination(page, size, userAccountAdmin);

        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        assertEquals(memberDtos, result.getContent());
        verify(memberRepository, times(1)).findAll(ArgumentMatchers.<Specification<Member>>any(), eq(pageable));
        verify(memberMapper, times(1)).toMemberDtos(members);
    }

    @Test
    void findAllWithPagination_returnsPageOfMembersWithMultipleMembers() {
        int page = 1;
        int size = 2;
        Pageable pageable = PageRequest.of(0, size, Sort.by(Sort.Order.asc("lastName"), Sort.Order.asc("firstName")));

        List<Member> members = List.of(member, member2);
        List<MemberDto> memberDtos = List.of(memberDto, memberDto2);

        when(memberRepository.findAll(ArgumentMatchers.<Specification<Member>>any(), eq(pageable)))
                .thenReturn(new PageImpl<>(members, pageable, 2));
        when(memberMapper.toMemberDtos(members)).thenReturn(memberDtos);

        Page<MemberDto> result = memberService.findAllWithPagination(page, size, userAccountAdmin);

        assertNotNull(result);
        assertEquals(2, result.getContent().size());
        assertEquals(memberDtos, result.getContent());
        verify(memberRepository, times(1)).findAll(ArgumentMatchers.<Specification<Member>>any(), eq(pageable));
        verify(memberMapper, times(1)).toMemberDtos(members);
    }

    @Test
    void findAllWithPagination_returnsEmptyPage_whenNoMembers() {
        int page = 1;
        int size = 1;
        Pageable pageable = PageRequest.of(0, size, Sort.by(Sort.Order.asc("lastName"), Sort.Order.asc("firstName")));

        when(memberRepository.findAll(ArgumentMatchers.<Specification<Member>>any(), eq(pageable)))
                .thenReturn(new PageImpl<>(Collections.emptyList(), pageable, 0));
        when(memberMapper.toMemberDtos(Collections.emptyList())).thenReturn(Collections.emptyList());

        Page<MemberDto> result = memberService.findAllWithPagination(page, size, userAccountAdmin);

        assertNotNull(result);
        assertTrue(result.getContent().isEmpty());
        verify(memberRepository, times(1)).findAll(ArgumentMatchers.<Specification<Member>>any(), eq(pageable));
        verify(memberMapper, times(1)).toMemberDtos(Collections.emptyList());
    }

    @Test
    void findAllWithPagination_throwsException_whenPageIsInvalid() {
        int invalidPage = 0;
        int size = 1;

        ApiException ex = assertThrows(
                ApiException.class, () -> memberService.findAllWithPagination(invalidPage, size, userAccountAdmin));
        assertEquals(ErrorCode.PAGE_NUMBER_NOT_POSITIVE, ex.getErrorCode());
        verify(memberRepository, never()).findAll(any(Pageable.class));
        verify(memberMapper, never()).toMemberDtos(any());
    }

    @Test
    void findAllWithPagination_throwsException_whenPageIsNegative() {
        int invalidPage = -1;
        int size = 1;

        ApiException ex = assertThrows(
                ApiException.class, () -> memberService.findAllWithPagination(invalidPage, size, userAccountAdmin));
        assertEquals(ErrorCode.PAGE_NUMBER_NOT_POSITIVE, ex.getErrorCode());
        verify(memberRepository, never()).findAll(any(Pageable.class));
        verify(memberMapper, never()).toMemberDtos(any());
    }

    @Test
    void findAllWithPagination_throwsException_whenSizeIsInvalid() {
        int page = 1;
        int invalidSize = 0;

        ApiException ex = assertThrows(
                ApiException.class, () -> memberService.findAllWithPagination(page, invalidSize, userAccountAdmin));
        verify(memberRepository, never()).findAll(any(Pageable.class));
        assertEquals(ErrorCode.PAGE_SIZE_NOT_POSITIVE, ex.getErrorCode());
        verify(memberMapper, never()).toMemberDtos(any());
    }

    @Test
    void findAllWithPagination_throwsException_whenSizeIsNegative() {
        int page = 1;
        int invalidSize = -1;

        ApiException ex = assertThrows(
                ApiException.class, () -> memberService.findAllWithPagination(page, invalidSize, userAccountAdmin));
        assertEquals(ErrorCode.PAGE_SIZE_NOT_POSITIVE, ex.getErrorCode());
        verify(memberRepository, never()).findAll(any(Pageable.class));
        verify(memberMapper, never()).toMemberDtos(any());
    }

    @Test
    void findAllWithPagination_forTrainer_returnsPageOfMembersInTrainerGroups() {
        int page = 1;
        int size = 10;
        Pageable pageable = PageRequest.of(0, size, Sort.by(Sort.Order.asc("lastName"), Sort.Order.asc("firstName")));

        // Members
        Member memberInGroup = mock(Member.class);

        // DTOs (as returned by mapper)
        MemberDto dtoInGroup = new MemberDto();
        dtoInGroup.setFirstName("Member");
        dtoInGroup.setLastName("InGroup");
        dtoInGroup.setEmail("in@test.com");
        dtoInGroup.setAhv("756.1234.5678.97");
        GroupShortDto groupShortDto = new GroupShortDto();
        groupShortDto.setName("Test Group");
        dtoInGroup.setGroups(List.of(groupShortDto));

        MemberDto dtoNotInGroup = new MemberDto();
        dtoNotInGroup.setFirstName("Member");
        dtoNotInGroup.setLastName("NotInGroup");
        dtoNotInGroup.setEmail("out@test.com");
        dtoNotInGroup.setGroups(Collections.emptyList());

        when(memberRepository.findAll(ArgumentMatchers.<Specification<Member>>any(), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(memberInGroup), pageable, 1));
        when(memberMapper.toMemberDtos(any())).thenReturn(List.of(dtoInGroup));

        Page<MemberDto> result = memberService.findAllWithPagination(page, size, userAccountTrainer);

        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        MemberDto resultDto = result.getContent().getFirst();
        assertEquals("Member", resultDto.getFirstName());
        assertEquals("InGroup", resultDto.getLastName());
        assertNull(resultDto.getAhv());
        assertEquals(1, result.getTotalElements());
        verify(memberRepository, never()).findAll(pageable);
        verify(memberRepository, times(1)).findAll(ArgumentMatchers.<Specification<Member>>any(), eq(pageable));
    }

    @Test
    void create_createsMemberWithoutGuardian() {
        when(memberMapper.toMember(memberDto)).thenReturn(member);
        when(memberRepository.save(member)).thenReturn(member);
        when(memberMapper.toMemberDto(member)).thenReturn(memberDto);

        mockMemberCreatedNotification();
        MemberDto result = memberService.create(memberDto, member);

        assertNotNull(result);
        assertEquals(memberDto, result);
        verify(memberMapper, times(1)).toMember(memberDto);
        verify(memberRepository, never()).findById(any());
        verify(memberRepository, times(1)).save(member);
        verify(memberMapper, times(1)).toMemberDto(member);
    }

    @Test
    void create_setsGuardianWhenGuardianIdIsProvided() {
        UUID guardianId = UUID.randomUUID();
        Member guardian = new Member("Parent", "Doe", "parent@example.com");
        Member mappedMember = spy(new Member("John", "Doe", "john.doe@example.com"));
        MemberDto createdDto = new MemberDto();
        createdDto.setFirstName("John");
        createdDto.setLastName("Doe");
        createdDto.setEmail("john.doe@example.com");
        createdDto.setGuardian(guardianId);

        memberDto.setGuardian(guardianId);
        when(memberMapper.toMember(memberDto)).thenReturn(mappedMember);
        when(memberRepository.findById(guardianId)).thenReturn(Optional.of(guardian));
        when(memberRepository.save(mappedMember)).thenReturn(mappedMember);
        when(memberMapper.toMemberDto(mappedMember)).thenReturn(createdDto);

        mockGuardianNotificationEmail();
        mockMemberCreatedNotification();

        MemberDto result = memberService.create(memberDto, member);

        assertNotNull(result);
        assertEquals(createdDto, result);
        verify(memberMapper, times(1)).toMember(memberDto);
        verify(memberRepository, times(1)).findById(guardianId);
        verify(mappedMember, times(1)).setGuardian(guardian);
        verify(memberRepository, times(1)).save(mappedMember);
        verify(memberMapper, times(1)).toMemberDto(mappedMember);

        verify(emailService, times(2)).sendEmail(any());
    }

    @Test
    void create_throwsExceptionWhenGuardianNotFound() {
        UUID guardianId = UUID.randomUUID();
        memberDto.setGuardian(guardianId);

        when(memberMapper.toMember(memberDto)).thenReturn(member);
        when(memberRepository.findById(guardianId)).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> memberService.create(memberDto, member));
        assertEquals(ErrorCode.MEMBER_NOT_FOUND, ex.getErrorCode());
        verify(memberMapper, times(1)).toMember(memberDto);
        verify(memberRepository, times(1)).findById(guardianId);
        verify(memberRepository, never()).save(any());
        verify(memberMapper, never()).toMemberDto(any());
    }

    @Test
    void updateMember_throwsException_whenInputsNull() {
        ApiException ex = assertThrows(
                ApiException.class,
                () -> memberService.updateMember(null, memberDto),
                "updateMember() shouldn't accept null UUIDs");
        assertEquals(ErrorCode.UUID_NULL, ex.getErrorCode());
        ex = assertThrows(
                ApiException.class,
                () -> memberService.updateMember(id, null),
                "updateMember() shouldn't accept null MemberDto");
        assertEquals(ErrorCode.MEMBER_NULL, ex.getErrorCode());
    }

    @Test
    void updateMember_throwsException_whenMemberNotFound() {
        UUID inexistentID = new UUID(69, 420);
        ApiException ex = assertThrows(
                ApiException.class,
                () -> memberService.updateMember(inexistentID, memberDto),
                "updateMember() didn't check if a user exists before updating");
        assertEquals(ErrorCode.MEMBER_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void updateMember_updatesMember() {
        when(memberRepository.findById(id)).thenReturn(Optional.of(member));

        memberService.updateMember(id, memberDto2);
        verify(memberMapper, times(1)).updateMemberFromDto(memberDto2, member);
        verify(memberRepository, times(1)).save(member);
    }

    @Test
    void updateMember_withGuardian_updatesMember() {
        UUID guardianId = UUID.randomUUID();
        Member guardian = new Member("Parent", "Doe", "parent@example.com");
        memberDto2.setGuardian(guardianId);

        when(memberRepository.findById(id)).thenReturn(Optional.of(member));
        when(memberRepository.findById(guardianId)).thenReturn(Optional.of(guardian));

        mockGuardianNotificationEmail();

        memberService.updateMember(id, memberDto2);
        verify(memberMapper, times(1)).updateMemberFromDto(memberDto2, member);
        verify(memberRepository, times(1)).findById(guardianId);
        verify(memberRepository, times(1)).save(member);
        assertEquals(guardian, member.getGuardian());

        verify(emailService, times(1)).sendEmail(any());
    }

    @Test
    void updateMember_guardianNotFound_throwsException() {
        UUID guardianId = UUID.randomUUID();
        memberDto2.setGuardian(guardianId);

        when(memberRepository.findById(id)).thenReturn(Optional.of(member));
        when(memberRepository.findById(guardianId)).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> memberService.updateMember(id, memberDto2));
        assertEquals(ErrorCode.MEMBER_NOT_FOUND, ex.getErrorCode());

        verify(memberRepository, times(1)).findById(id);
        verify(memberRepository, times(1)).findById(guardianId);
        verify(memberRepository, never()).save(any());
    }

    @Test
    void searchMembers_throwsException_whenPageIsLessThanOne() {
        SearchRequestDto dto = mock(SearchRequestDto.class);
        when(dto.getPage()).thenReturn(0);
        ApiException ex = assertThrows(ApiException.class, () -> memberService.searchMembers(dto, null));
        assertEquals(ErrorCode.PAGE_NUMBER_NOT_POSITIVE, ex.getErrorCode());
    }

    @Test
    void searchMembers_throwsException_whenSizeIsLessThanOne() {
        SearchRequestDto dto = mock(SearchRequestDto.class);
        when(dto.getPage()).thenReturn(1);
        when(dto.getSize()).thenReturn(0);
        ApiException ex = assertThrows(ApiException.class, () -> memberService.searchMembers(dto, null));
        assertEquals(ErrorCode.PAGE_SIZE_NOT_POSITIVE, ex.getErrorCode());
    }

    @Test
    void testSearchMembers_returnsCorrectPage() {
        SearchRequestDto requestDto = mock(SearchRequestDto.class);
        when(requestDto.getPage()).thenReturn(1);
        when(requestDto.getSize()).thenReturn(10);
        when(requestDto.getSearchString()).thenReturn("John");
        when(requestDto.getGroups()).thenReturn(List.of());
        Specification<Member> spec = ArgumentMatchers.any();

        Pageable pageable = PageRequest.of(0, 10); // 1-based to 0-based
        List<Member> members = List.of(member);
        Page<Member> memberPage = new PageImpl<>(members, pageable, 1);
        when(memberRepository.findAll(spec, eq(pageable))).thenReturn(memberPage);
        when(memberMapper.toMemberDtos(members)).thenReturn(List.of(new MemberDto()));

        MemberPageDto memberPageDto = memberService.searchMembers(requestDto, null);

        assertNotNull(memberPageDto, "MemberPageDto should not be null");
        assertEquals(10, memberPageDto.getPageSize(), "Page size should be 10");
        assertEquals(1, memberPageDto.getPageNumber(), "Page number should be 1");
        assertEquals(1, memberPageDto.getContent().size(), "Should return 1 member");
    }

    @Test
    void importMembersFromCsv_throwsException_whenFileIsNull() {
        ApiException ex = assertThrows(ApiException.class, () -> memberService.importMembersFromCsv(null, ",", member));
        assertEquals(ErrorCode.FILE_MISSING, ex.getErrorCode());
    }

    @Test
    void importMembersFromCsv_throwsException_whenFileIsEmpty() {
        MockMultipartFile file = new MockMultipartFile("file", new byte[0]);
        ApiException ex = assertThrows(ApiException.class, () -> memberService.importMembersFromCsv(file, ",", member));
        assertEquals(ErrorCode.FILE_MISSING, ex.getErrorCode());
    }

    @Test
    void importMembersFromCsv_throwsException_whenCsvMalformed() {
        String csv = "Vorname,Nachname,Email\nJohn";
        MockMultipartFile file =
                new MockMultipartFile("file", "test.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));
        ApiException ex = assertThrows(ApiException.class, () -> memberService.importMembersFromCsv(file, ",", member));
        assertEquals(ErrorCode.CSV_FILE_READ_EXCEPTION, ex.getErrorCode());
    }

    @Test
    void importMembersFromCsv_importsValidMember() {
        String csv = "vorname,nachname,email\nJohn,Doe,john.doe@example.com";
        MockMultipartFile file =
                new MockMultipartFile("file", "test.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

        MemberDto csvMemberDto = new MemberDto();
        csvMemberDto.setFirstName("John");
        csvMemberDto.setLastName("Doe");
        csvMemberDto.setEmail("john.doe@example.com");

        Member csvMember = new Member("John", "Doe", "john.doe@example.com");

        when(memberMapper.toMember(any(MemberDto.class))).thenReturn(csvMember);
        when(memberRepository.save(any(Member.class))).thenReturn(csvMember);
        when(memberMapper.toMemberDto(any(Member.class))).thenReturn(csvMemberDto);
        when(memberMapper.mapCsvBeanToMemberDto(any())).thenReturn(csvMemberDto);

        mockMemberCreatedNotification();

        ImportResultDto result = memberService.importMembersFromCsv(file, ",", member);

        assertNotNull(result);
        assertEquals(1, result.getCreated());
        assertTrue(result.getErrors().isEmpty());
        verify(memberRepository, times(1)).save(any(Member.class));
    }

    @Test
    void importMembersFromCsv_returnsError_whenMissingFields() {
        String csv = "vorname,nachname,email\n,,"; // Alle Felder leer
        MockMultipartFile file =
                new MockMultipartFile("file", "test.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

        when(memberMapper.mapCsvBeanToMemberDto(any()))
                .thenReturn(new MemberDto()); // Leeres DTO, um Validierungsfehler zu triggern

        ImportResultDto result = memberService.importMembersFromCsv(file, ",", member);

        assertNotNull(result);
        assertEquals(0, result.getCreated());
        assertFalse(result.getErrors().isEmpty());
        assertTrue(result.getErrors().stream().anyMatch(e -> e.getMessage().contains("No firstname")));
        assertTrue(result.getErrors().stream().anyMatch(e -> e.getMessage().contains("No lastname")));
        assertTrue(result.getErrors().stream().anyMatch(e -> e.getMessage().contains("No email")));
    }

    @Test
    void exportMembersToCsv_withoutFilter_returnsCsvResource() throws Exception {
        List<Member> members = List.of(member);
        List<MemberDto> memberDtos = List.of(memberDto);
        Specification<Member> spec = ArgumentMatchers.any();

        SearchRequestDto request = createSearchRequestDto("", List.of(), 1, Integer.MAX_VALUE);

        Pageable pageable = PageRequest.of(0, Integer.MAX_VALUE);
        Page<Member> page = new PageImpl<>(members, pageable, 1);

        when(memberRepository.findAll(spec, eq(pageable))).thenReturn(page);
        when(memberMapper.toMemberDtos(members)).thenReturn(memberDtos);
        when(memberMapper.toCsvRow(memberDto, userAccountAdmin)).thenReturn(new String[] {
            "John", "Doe", "", "", "", "john.doe@example.com", "", "", "", "", "", "", "", "", ""
        });

        Resource res = memberService.exportMembersToCsv(request, userAccountAdmin);

        assertCsvResponse(res, List.of("John,Doe,,,,john.doe@example.com,,,,,,,,,"));

        verify(memberMapper, times(1)).toMemberDtos(members);
        verify(memberMapper, times(1)).toCsvRow(memberDto, userAccountAdmin);
    }

    @Test
    void exportMembersToCsv_nullFilter_returnsCsvResource() throws Exception {
        List<Member> members = List.of(member, member2);
        List<MemberDto> memberDtos = List.of(memberDto, memberDto2);

        Specification<Member> spec = ArgumentMatchers.any();

        Pageable pageable = PageRequest.of(0, Integer.MAX_VALUE);
        Page<Member> page = new PageImpl<>(members, pageable, 1);

        when(memberRepository.findAll(spec, eq(pageable))).thenReturn(page);
        when(memberMapper.toMemberDtos(members)).thenReturn(memberDtos);
        when(memberMapper.toCsvRow(memberDto, userAccountAdmin)).thenReturn(new String[] {
            "John", "Doe", "", "", "", "john.doe@example.com", "", "", "", "", "", "", "", "", ""
        });
        when(memberMapper.toCsvRow(memberDto2, userAccountAdmin)).thenReturn(new String[] {
            "Jane", "Smith", "", "", "", "jane.smith@example.com", "", "", "", "", "", "", "", "", ""
        });

        Resource res = memberService.exportMembersToCsv(null, userAccountAdmin);

        assertCsvResponse(
                res,
                List.of("John,Doe,,,,john.doe@example.com,,,,,,,,,", "Jane,Smith,,,,jane.smith@example.com,,,,,,,,,"));

        verify(memberMapper, times(1)).toMemberDtos(members);
        verify(memberMapper, times(1)).toCsvRow(memberDto, userAccountAdmin);
        verify(memberMapper, times(1)).toCsvRow(memberDto2, userAccountAdmin);
    }

    @Test
    void exportMembersToCsv_withGroupFilter_returnsCsvResource() throws Exception {
        SearchRequestDto request = createSearchRequestDto("", List.of("Test Group"), 1, 10);
        Specification<Member> spec = ArgumentMatchers.any();

        Pageable pageable = PageRequest.of(0, 10);
        List<Member> members = List.of(member);
        Page<Member> page = new PageImpl<>(members, pageable, 1);

        when(memberRepository.findAll(spec, eq(pageable))).thenReturn(page);

        List<MemberDto> memberDtos = List.of(memberDto);
        when(memberMapper.toMemberDtos(members)).thenReturn(memberDtos);
        when(memberMapper.toCsvRow(memberDto, userAccountAdmin)).thenReturn(new String[] {
            "John", "Doe", "", "", "", "john.doe@example.com", "", "", "", "", "", "", "", "", ""
        });

        Resource res = memberService.exportMembersToCsv(request, userAccountAdmin);

        assertCsvResponse(res, List.of("John,Doe,,,,john.doe@example.com,,,,,,,,,"));

        verify(memberMapper, times(1)).toMemberDtos(members);
        verify(memberMapper, times(1)).toCsvRow(memberDto, userAccountAdmin);
    }

    @Test
    void exportMembersToCsv_withSearchFilter_returnsCsvResource() throws Exception {
        SearchRequestDto request = createSearchRequestDto("John", List.of(), 1, 10);

        Specification<Member> spec = ArgumentMatchers.any();

        Pageable pageable = PageRequest.of(0, 10);
        List<Member> members = List.of(member);
        Page<Member> page = new PageImpl<>(members, pageable, 1);

        when(memberRepository.findAll(spec, any(Pageable.class))).thenReturn(page);

        List<MemberDto> memberDtos = List.of(memberDto);
        when(memberMapper.toMemberDtos(members)).thenReturn(memberDtos);
        when(memberMapper.toCsvRow(memberDto, userAccountAdmin)).thenReturn(new String[] {
            "John", "Doe", "", "", "", "john.doe@example.com", "", "", "", "", "", "", "", "", ""
        });

        Resource res = memberService.exportMembersToCsv(request, userAccountAdmin);

        assertCsvResponse(res, List.of("John,Doe,,,,john.doe@example.com,,,,,,,,,"));

        verify(memberMapper, times(1)).toMemberDtos(members);
        verify(memberMapper, times(1)).toCsvRow(memberDto, userAccountAdmin);
    }

    @Test
    void exportMembersToCsv_withSearchAndGroupFilter_returnsCsvResource() throws Exception {
        SearchRequestDto request = createSearchRequestDto("John", List.of("Test Group"), 1, 10);

        Specification<Member> spec = ArgumentMatchers.any();
        Pageable pageable = PageRequest.of(0, 10);
        List<Member> members = List.of(member);
        Page<Member> page = new PageImpl<>(members, pageable, 1);

        when(memberRepository.findAll(spec, eq(pageable))).thenReturn(page);

        List<MemberDto> memberDtos = List.of(memberDto);
        when(memberMapper.toMemberDtos(members)).thenReturn(memberDtos);
        when(memberMapper.toCsvRow(memberDto, userAccountAdmin)).thenReturn(new String[] {
            "John", "Doe", "", "", "", "john.doe@example.com", "", "", "", "", "", "", "", "", ""
        });
        Resource res = memberService.exportMembersToCsv(request, userAccountAdmin);

        assertCsvResponse(res, List.of("John,Doe,,,,john.doe@example.com,,,,,,,,,"));

        verify(memberMapper, times(1)).toMemberDtos(members);
        verify(memberMapper, times(1)).toCsvRow(memberDto, userAccountAdmin);
    }

    @Test
    void exportMembersToCsv_withInvalidSearch_throwsException() {
        SearchRequestDto requestDto = createSearchRequestDto("invalid", List.of(), -1, 10);

        ApiException ex =
                assertThrows(ApiException.class, () -> memberService.exportMembersToCsv(requestDto, userAccountAdmin));
        assertEquals(ErrorCode.PAGE_NUMBER_NOT_POSITIVE, ex.getErrorCode());

        requestDto.setPage(1);
        requestDto.setSize(-1);

        ex = assertThrows(ApiException.class, () -> memberService.exportMembersToCsv(requestDto, userAccountAdmin));
        assertEquals(ErrorCode.PAGE_SIZE_NOT_POSITIVE, ex.getErrorCode());
    }

    @Test
    void exportMembersToCsv_asTrainer_returnsReducedHeaderAndRows() throws Exception {
        Member mockMember = mock(Member.class);
        MemberDto localMemberDto = memberDto;

        List<Member> members = List.of(mockMember);
        List<MemberDto> memberDtos = List.of(localMemberDto);

        SearchRequestDto request = createSearchRequestDto("", List.of(), 1, Integer.MAX_VALUE);

        Pageable pageable = PageRequest.of(0, Integer.MAX_VALUE);
        Page<Member> page = new PageImpl<>(members, pageable, 1);

        when(memberRepository.findAll(ArgumentMatchers.<Specification<Member>>any(), eq(pageable)))
                .thenReturn(page);

        when(memberMapper.toMemberDtos(any())).thenReturn(memberDtos);
        doReturn(new String[] {"John", "Doe", "1990-05-15", "john.doe@example.com", "1234567890", "MALE"})
                .when(memberMapper)
                .toCsvRow(ArgumentMatchers.any(MemberDto.class), eq(userAccountTrainer));

        Resource res = memberService.exportMembersToCsv(request, userAccountTrainer);

        assertCsvResponseForTrainer(res, List.of("John,Doe,1990-05-15,john.doe@example.com,1234567890,MALE"));

        verify(memberMapper, times(1)).toMemberDtos(members);
        verify(memberMapper, times(1)).toCsvRow(ArgumentMatchers.any(MemberDto.class), eq(userAccountTrainer));
    }

    private void mockMemberCreatedNotification() {
        Email mail = mock(Email.class);
        when(mail.getId()).thenReturn(UUID.randomUUID());
        when(emailService.createMemberCreatedNotification(any(), any(), any())).thenReturn(mail);
    }

    private void mockGuardianNotificationEmail() {
        Email mail = mock(Email.class);
        when(mail.getId()).thenReturn(UUID.randomUUID());
        when(emailService.createGuardianNotificationEmail(any(), any())).thenReturn(mail);
    }

    private void assertCsvResponse(Resource res, List<String> expectedDataLines) throws Exception {
        assertNotNull(res);
        byte[] bytes = res.getInputStream().readAllBytes();
        String csv = new String(bytes, StandardCharsets.UTF_8);
        String[] lines = CSV_SPLIT_PATTERN.split(csv);

        assertEquals(expectedDataLines.size() + 1, lines.length);
        assertEquals(
                "vorname,nachname,ahv,lizenznummer,geburtsdatum,email,telefon,strasse,"
                        + "land,stadt,postleitzahl,eintrittsdatum,geschlecht,nationalitaet,kommentar",
                lines[0]);

        for (int i = 0; i < expectedDataLines.size(); i++) {
            assertEquals(expectedDataLines.get(i), lines[i + 1]);
        }
    }

    private void assertCsvResponseForTrainer(Resource res, List<String> expectedDataLines) throws Exception {
        assertNotNull(res);
        byte[] bytes = res.getInputStream().readAllBytes();
        String csv = new String(bytes, StandardCharsets.UTF_8);
        String[] lines = CSV_SPLIT_PATTERN.split(csv);

        assertEquals(expectedDataLines.size() + 1, lines.length);
        assertEquals("vorname,nachname,geburtsdatum,email,telefon,geschlecht", lines[0]);

        for (int i = 0; i < expectedDataLines.size(); i++) {
            assertEquals(expectedDataLines.get(i), lines[i + 1]);
        }
    }

    private static SearchRequestDto createSearchRequestDto(
            String searchString, List<String> groups, int page, int size) {
        SearchRequestDto requestDto = new SearchRequestDto();
        requestDto.setPage(page);
        requestDto.setSize(size);
        requestDto.setSearchString(searchString);
        requestDto.setGroups(groups);
        return requestDto;
    }
}
