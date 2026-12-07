package ch.ssgn.clubmanager.backend.mapper;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ch.ssgn.clubmanager.backend.csv.MemberCsvBean;
import ch.ssgn.clubmanager.backend.entity.Group;
import ch.ssgn.clubmanager.backend.entity.GroupMember;
import ch.ssgn.clubmanager.backend.entity.Member;
import ch.ssgn.clubmanager.backend.entity.Role;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.model.AddressDto;
import ch.ssgn.clubmanager.backend.model.GroupShortDto;
import ch.ssgn.clubmanager.backend.model.MemberDto;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MemberMapperTest {

    private static final GroupMapper groupMapper = new GroupMapperImpl();
    private final MemberMapper memberMapper = new MemberMapperImpl(groupMapper);

    private static void setId(Member member, UUID id) throws NoSuchFieldException, IllegalAccessException {
        Field idField = Member.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(member, id);
    }

    private static void setGroupMemberships(Member member, Set<GroupMember> groupMemberships)
            throws NoSuchFieldException, IllegalAccessException {
        Field field = Member.class.getDeclaredField("groupMemberships");
        field.setAccessible(true);
        field.set(member, groupMemberships);
    }

    private static Member createMember(String firstName, String lastName, String email, UUID id)
            throws NoSuchFieldException, IllegalAccessException {
        Group group = new Group("Test Group", "This is a test group", "TG");
        group.setColor("#FF5733");

        Group group2 = new Group("Test Group 2", "This is a test group", "TG2");
        group2.setColor("#FF5734");

        Member member = new Member(firstName, lastName, email);
        setId(member, id);
        member.setBirthDate(LocalDate.of(1990, 5, 20));
        member.setJoinDate(LocalDate.of(2020, 1, 1));
        member.setAHV("756.9217.0769.85");
        member.setLicenseNumber("LIC-2024-001");
        member.setStreet("Bahnhofstrasse 1");
        member.setCity("Zurich");
        member.setPostcode("8000");
        member.setCountry("CHE");
        member.setPhone("+41 44 123 45 67");
        member.setGender("FEMALE");

        GroupMember gm1 = new GroupMember(member, group, true);
        GroupMember gm2 = new GroupMember(member, group2, false);

        setGroupMemberships(member, Set.of(gm1, gm2));

        return member;
    }

    private static MemberDto createMemberDto(String firstName, String lastName, String email) {
        AddressDto address = new AddressDto();
        address.setStreet("Lindenstrasse 2");
        address.setCity("Geneva");
        address.setPostcode("1200");
        address.setCountry("CHE");

        MemberDto dto = new MemberDto();
        dto.setFirstName(firstName);
        dto.setLastName(lastName);
        dto.setEmail(email);
        dto.setBirthDate(LocalDate.of(1995, 3, 15));
        dto.setJoinDate(LocalDate.of(2021, 6, 1));
        dto.setAhv("756.9217.0769.85");
        dto.setLicenseNumber("LIC-2026-NEW");
        dto.setGender(MemberDto.GenderEnum.FEMALE);
        dto.setPhone("+41 44 765 43 21");
        dto.setAddress(address);
        dto.setNationality("CHC");
        dto.setComment("This is a test member");
        return dto;
    }

    @Test
    void toMemberDto_mapsAllFields() throws NoSuchFieldException, IllegalAccessException {
        Member guardian = new Member("Parent", "Doe", "parent@example.com");
        UUID guardianId = UUID.randomUUID();
        setId(guardian, guardianId);

        UUID id = UUID.randomUUID();
        Member member = createMember("John", "Doe", "john.doe@example.com", id);
        member.setGuardian(guardian);

        MemberDto dto = memberMapper.toMemberDto(member);

        assertMemberMappedToDto(member, guardianId, dto);
    }

    @Test
    void toMemberDto_mapsNullFields() throws Exception {
        UUID id = UUID.randomUUID();
        Member member = new Member("John", "Doe", "john.doe@example.com");
        setId(member, id);

        MemberDto dto = memberMapper.toMemberDto(member);

        assertNotNull(dto);
        assertEquals(id, dto.getId());
        assertEquals(member.getFirstName(), dto.getFirstName());
        assertEquals(member.getLastName(), dto.getLastName());
        assertEquals(member.getEmail(), dto.getEmail());
        assertNull(dto.getBirthDate());
        assertNull(dto.getJoinDate());
        assertNull(dto.getAhv());
        assertNull(dto.getLicenseNumber());
        assertNull(dto.getGender());
        assertNull(dto.getGuardian());
        assertNotNull(dto.getAddress());
        assertNull(dto.getAddress().getStreet());
        assertNull(dto.getAddress().getCity());
        assertNull(dto.getAddress().getPostcode());
        assertNull(dto.getAddress().getCountry());
        assertNull(dto.getPhone());
    }

    @Test
    void toMember_mapsAllFields() {
        MemberDto dto = createMemberDto("Jane", "Roe", "jane.roe@example.com");

        Member member = memberMapper.toMember(dto);

        assertNotNull(member);
        assertEquals(dto.getFirstName(), member.getFirstName());
        assertEquals(dto.getLastName(), member.getLastName());
        assertEquals(dto.getEmail(), member.getEmail());
        assertEquals(dto.getBirthDate(), member.getBirthDate());
        assertEquals(dto.getJoinDate(), member.getJoinDate());
        assertEquals(dto.getAhv(), member.getAHV());
        assertEquals(dto.getLicenseNumber(), member.getLicenseNumber());
        assertEquals(dto.getPhone(), member.getPhone());
        assertEquals(dto.getAddress().getStreet(), member.getStreet());
        assertEquals(dto.getAddress().getCity(), member.getCity());
        assertEquals(dto.getAddress().getPostcode(), member.getPostcode());
        assertEquals(dto.getAddress().getCountry(), member.getCountry());
        assertEquals(dto.getGender().name(), member.getGender().name());
        assertEquals(
                MemberDto.RoleEnum.MEMBER.toString(),
                member.getRole().toString().toLowerCase());
    }

    @Test
    void toMember_guardianIsIgnored() {
        MemberDto dto = createMemberDto("Child", "Test", "child.test@example.com");
        dto.setGuardian(UUID.randomUUID());

        Member member = memberMapper.toMember(dto);

        assertNull(member.getGuardian());
    }

    @Test
    void toMember_mapsNullFields() {
        UUID id = UUID.randomUUID();
        MemberDto memberDto = new MemberDto("John", "Doe", "john.doe@example.com");
        memberDto.setId(id);

        Member member = memberMapper.toMember(memberDto);

        assertNotNull(member);
        assertNull(member.getId()); // id is not mapped from dto to entity
        assertEquals(memberDto.getFirstName(), member.getFirstName());
        assertEquals(memberDto.getLastName(), member.getLastName());
        assertEquals(memberDto.getEmail(), member.getEmail());
        assertNull(member.getBirthDate());
        assertNull(member.getJoinDate());
        assertNull(member.getAHV());
        assertNull(member.getLicenseNumber());
        assertNull(member.getGender());
        assertNull(member.getGuardian());
        assertNull(member.getStreet());
        assertNull(member.getCity());
        assertNull(member.getPostcode());
        assertNull(member.getCountry());
        assertNull(member.getPhone());
    }

    @Test
    void toMemberDtos_returnsEmptyList_whenEmptyListProvided() {
        assertTrue(memberMapper.toMemberDtos(List.of()).isEmpty());
    }

    @Test
    void toMemberDtos_mapsAllMembers() throws Exception {
        Member guardian1 = new Member("GuardianA", "A", "guardian.a@example.com");
        UUID guardianId1 = UUID.randomUUID();
        setId(guardian1, guardianId1);

        UUID id1 = UUID.randomUUID();
        Member m1 = createMember("Alice", "A", "alice@example.com", id1);
        m1.setGuardian(guardian1);

        Member guardian2 = new Member("GuardianB", "B", "guardian.b@example.com");
        UUID guardianId2 = UUID.randomUUID();
        setId(guardian2, guardianId2);

        UUID id2 = UUID.randomUUID();
        Member m2 = createMember("Bob", "B", "bob@example.com", id2);
        m2.setGuardian(guardian2);

        List<MemberDto> result = memberMapper.toMemberDtos(List.of(m1, m2));

        assertEquals(2, result.size());
        assertMemberMappedToDto(m1, guardianId1, result.get(0));
        assertMemberMappedToDto(m2, guardianId2, result.get(1));
    }

    private void assertMemberMappedToDto(Member member, UUID expectedGuardianId, MemberDto dto) {
        assertEquals(member.getId(), dto.getId());
        assertEquals(member.getFirstName(), dto.getFirstName());
        assertEquals(member.getLastName(), dto.getLastName());
        assertEquals(member.getEmail(), dto.getEmail());
        assertEquals(member.getBirthDate(), dto.getBirthDate());
        assertEquals(member.getJoinDate(), dto.getJoinDate());
        assertEquals(member.getAHV(), dto.getAhv());
        assertEquals(member.getLicenseNumber(), dto.getLicenseNumber());
        assertEquals(expectedGuardianId, dto.getGuardian());
        assertNotNull(dto.getAddress());
        assertEquals(member.getStreet(), dto.getAddress().getStreet());
        assertEquals(member.getCity(), dto.getAddress().getCity());
        assertEquals(member.getPostcode(), dto.getAddress().getPostcode());

        assertEquals(member.getGroupMemberships().size(), dto.getGroups().size());

        for (int i = 0; i < member.getGroupMemberships().size(); i++) {
            GroupMember gm = member.getGroupMemberships().get(i);
            GroupShortDto groupShortDto = dto.getGroups().get(i);
            assertEquals(gm.getGroup().getId(), groupShortDto.getId());
            assertEquals(gm.getGroup().getName(), groupShortDto.getName());
            assertEquals(gm.getGroup().getShortName(), groupShortDto.getShortName());
            assertEquals(gm.getGroup().getColor(), groupShortDto.getColor());
        }
    }

    @Test
    void toMembers_returnsEmptyList_whenEmptyListProvided() {
        assertTrue(memberMapper.toMembers(List.of()).isEmpty());
    }

    @Test
    void toMembers_mapsAllDtos() {
        MemberDto dto1 = createMemberDto("Charlie", "C", "charlie@example.com");
        MemberDto dto2 = createMemberDto("Diana", "D", "diana@example.com");

        List<Member> result = memberMapper.toMembers(List.of(dto1, dto2));

        assertEquals(2, result.size());
        assertDtoMappedToMember(dto1, result.get(0));
        assertDtoMappedToMember(dto2, result.get(1));
    }

    @Test
    void updateMemberFromDto_mapsToMember() throws NoSuchFieldException, IllegalAccessException {

        UUID id = UUID.fromString("019cec37-23c5-7576-bcb4-23733a57763f");

        MemberDto dto = createMemberDto("John", "Doe", "john.doe@example.com");
        Member member = createMember("Jane", "Smith", "jane.smith@example.com", id);

        memberMapper.updateMemberFromDto(dto, member);

        assertDtoMappedToMember(dto, member);
    }

    @Test
    void updateMemberFromDto_skipsNullValues() throws NoSuchFieldException, IllegalAccessException {

        UUID id = UUID.fromString("019cec37-23c5-7576-bcb4-23733a57763f");

        MemberDto dto = createMemberDto(null, null, "john.doe@example.com");
        Member member = createMember("Jane", "Smith", "jane.smith@example.com", id);

        memberMapper.updateMemberFromDto(dto, member);

        assertEquals("Jane", member.getFirstName());
        assertEquals("Smith", member.getLastName());
        assertEquals(dto.getEmail(), member.getEmail());
    }

    @Test
    void mapCsvBeanToMemberDto_mapsAllFields() {
        MemberCsvBean bean = new MemberCsvBean();
        bean.setFirstName("Anna");
        bean.setLastName("Example");
        bean.setAhv("756.9217.0769.85");
        bean.setLicenseNumber("LIC-CSV-001");
        bean.setBirthDate("1995-03-15");
        bean.setJoinDate("2021-06-01");
        bean.setGender("female");
        bean.setEmail("anna.example@example.com");
        bean.setPhone("+41 79 123 45 67");
        bean.setStrasse("Hauptstrasse 5");
        bean.setStadt("Basel");
        bean.setPostleitzahl("4000");
        bean.setLand("CHE");

        MemberDto dto = memberMapper.mapCsvBeanToMemberDto(bean);

        assertNotNull(dto);
        assertEquals("Anna", dto.getFirstName());
        assertEquals("Example", dto.getLastName());
        assertEquals("756.9217.0769.85", dto.getAhv());
        assertEquals("LIC-CSV-001", dto.getLicenseNumber());
        assertEquals(LocalDate.of(1995, 3, 15), dto.getBirthDate());
        assertEquals(LocalDate.of(2021, 6, 1), dto.getJoinDate());
        assertEquals(MemberDto.GenderEnum.FEMALE, dto.getGender());
        assertEquals("anna.example@example.com", dto.getEmail());
        assertEquals("+41 79 123 45 67", dto.getPhone());
        assertNotNull(dto.getAddress());
        assertEquals("Hauptstrasse 5", dto.getAddress().getStreet());
        assertEquals("Basel", dto.getAddress().getCity());
        assertEquals("4000", dto.getAddress().getPostcode());
        assertEquals("CHE", dto.getAddress().getCountry());
    }

    @Test
    void mapCsvBeanToMemberDto_handlesEmptyAndNullValues() {
        MemberCsvBean bean = new MemberCsvBean();
        bean.setFirstName(null);
        bean.setLastName("");
        bean.setAhv(null);
        bean.setLicenseNumber(null);
        bean.setBirthDate(""); // empty should be treated as null
        bean.setJoinDate(null);
        bean.setGender("");
        bean.setEmail(null);
        bean.setPhone("");
        bean.setStrasse(null);
        bean.setStadt("");
        bean.setPostleitzahl(null);
        bean.setLand("");

        MemberDto dto = memberMapper.mapCsvBeanToMemberDto(bean);

        assertNotNull(dto);
        assertNull(dto.getFirstName());
        assertEquals("", dto.getLastName());
        assertNull(dto.getAhv());
        assertNull(dto.getLicenseNumber());
        assertNull(dto.getBirthDate());
        assertNull(dto.getJoinDate());
        assertNull(dto.getGender());
        assertNull(dto.getEmail());
        assertEquals("", dto.getPhone());
        assertNotNull(dto.getAddress());
        assertNull(dto.getAddress().getStreet());
        assertEquals("", dto.getAddress().getCity());
        assertNull(dto.getAddress().getPostcode());
        assertEquals("", dto.getAddress().getCountry());
    }

    private void assertDtoMappedToMember(MemberDto dto, Member member) {
        assertEquals(dto.getFirstName(), member.getFirstName(), "First name should be mapped from dto to member");
        assertEquals(dto.getLastName(), member.getLastName(), "Last name should be mapped from dto to member");
        assertEquals(dto.getEmail(), member.getEmail(), "Email should be mapped from dto to member");
        assertEquals(dto.getBirthDate(), member.getBirthDate(), "Birth date should be mapped from dto to member");
        assertEquals(dto.getJoinDate(), member.getJoinDate(), "Join date should be mapped from dto to member");
        assertEquals(dto.getAhv(), member.getAHV(), "AHV should be mapped from dto to member");
        assertEquals(
                dto.getLicenseNumber(),
                member.getLicenseNumber(),
                "License number should be mapped from dto to member");
        assertEquals(dto.getPhone(), member.getPhone(), "Phone should be mapped from dto to member");
        assertNotNull(dto.getGender(), "DTO gender should be set in test data");
        assertEquals(
                dto.getAddress().getCountry(),
                member.getCountry(),
                "Country should be mapped from dto.address to member");
        assertEquals(
                dto.getAddress().getStreet(), member.getStreet(), "Street should be mapped from dto.address to member");
        assertEquals(dto.getAddress().getCity(), member.getCity(), "City should be mapped from dto.address to member");
        assertEquals(
                dto.getAddress().getPostcode(),
                member.getPostcode(),
                "Postcode should be mapped from dto.address to member");
        assertEquals(dto.getGender().name(), member.getGender().name(), "Gender should be mapped from dto to member");
    }

    @Test
    void toCsvRow_handlesNullAddress() {
        MemberDto dto = createMemberDto("Eva", "Green", "eva.green@example.com");
        dto.setAddress(null);
        UserAccount userAccount = mock(UserAccount.class);
        when(userAccount.getRole()).thenReturn(Role.ADMIN);
        String[] row = memberMapper.toCsvRow(dto, userAccount);
        assertNotNull(row);
        assertEquals("", row[7]);
        assertEquals("", row[8]);
        assertEquals("", row[9]);
        assertEquals("", row[10]);
    }

    @Test
    void toCsvRow_convertsDtoToStringArray_forAdmin() {
        MemberDto dto = createMemberDto("Eva", "Green", "eva.green@example.com");
        UserAccount userAccount = mock(UserAccount.class);
        when(userAccount.getRole()).thenReturn(Role.ADMIN);

        String[] row = memberMapper.toCsvRow(dto, userAccount);

        String[] expected = new String[] {
            dto.getFirstName(),
            dto.getLastName(),
            dto.getAhv(),
            dto.getLicenseNumber(),
            dto.getBirthDate().toString(),
            dto.getEmail(),
            dto.getPhone(),
            dto.getAddress().getStreet(),
            dto.getAddress().getCountry(),
            dto.getAddress().getCity(),
            dto.getAddress().getPostcode(),
            dto.getJoinDate().toString(),
            dto.getGender().toString(),
            dto.getNationality(),
            dto.getComment(),
        };

        assertArrayEquals(expected, row);
    }

    @Test
    void toCsvRow_convertsDtoToReducedStringArray_forTrainer() {
        MemberDto dto = createMemberDto("Eva", "Green", "eva.green@example.com");
        UserAccount userAccount = mock(UserAccount.class);
        when(userAccount.getRole()).thenReturn(Role.TRAINER);

        String[] row = memberMapper.toCsvRow(dto, userAccount);

        String[] expected = new String[] {
            dto.getFirstName(),
            dto.getLastName(),
            dto.getBirthDate().toString(),
            dto.getEmail(),
            dto.getPhone(),
            dto.getGender().toString()
        };

        assertNotNull(row);
        assertEquals(6, row.length);
        assertArrayEquals(expected, row);
    }
}
