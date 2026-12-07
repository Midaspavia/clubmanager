package ch.ssgn.clubmanager.backend.controller;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ch.ssgn.clubmanager.backend.entity.Group;
import ch.ssgn.clubmanager.backend.entity.GroupMember;
import ch.ssgn.clubmanager.backend.entity.Role;
import ch.ssgn.clubmanager.backend.repository.GroupMemberRepository;
import ch.ssgn.clubmanager.backend.repository.GroupRepository;
import ch.ssgn.clubmanager.backend.security.TestAuthHelper;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

/**
 * End-to-end tests for GroupController.
 * <p>
 * The full Spring application context is loaded (@SpringBootTest), including
 * the real repository and a real database configured by the test profile.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class GroupControllerTest {

    private static final UUID TEST_GROUP_ID = UUID.fromString("50000001-0000-0000-0000-000000000001");
    private static final UUID EVENT_TEST_GROUP_ID = UUID.fromString("50000002-0000-0000-0000-000000000002");
    private static final UUID EVENT_TEST_GROUP_2_ID = UUID.fromString("50000003-0000-0000-0000-000000000003");
    private static final UUID TRAINER_GROUP_ID = UUID.fromString("50000004-0000-0000-0000-000000000004");
    private static final UUID TRAINER_GROUP_2_ID = UUID.fromString("50000005-0000-0000-0000-000000000005");
    private static final UUID EVENT_TEST_GROUP_3_ID = UUID.fromString("50000006-0000-0000-0000-000000000006");

    private static final UUID BASIC_MEMBER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID LEADER_MEMBER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID MEMBER_NOT_IN_GROUP_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GroupRepository groupRepository;

    @Autowired
    private GroupMemberRepository groupMemberRepository;

    @Autowired
    private TestAuthHelper testAuthHelper;

    private int totalGroupElements;
    private int totalTestGroupMembers;

    // ############## HELPER METHODS ##############

    /**
     * Helper method to assert that a member with the given details exists in the result.
     */
    private static void assertMember(
            ResultActions result,
            String memberId,
            String firstName,
            String lastName,
            String email,
            String phone,
            String birthDate,
            boolean isLeader)
            throws Exception {
        String base = String.format("$.members[?(@.memberId=='%s')]", memberId);
        result.andExpect(jsonPath(base + ".memberId").value(memberId))
                .andExpect(jsonPath(base + ".firstName").value(firstName))
                .andExpect(jsonPath(base + ".lastName").value(lastName))
                .andExpect(jsonPath(base + ".email").value(email));
        if (phone != null) {
            result.andExpect(jsonPath(base + ".phone").value(phone));
        }
        if (birthDate != null) {
            result.andExpect(jsonPath(base + ".birthDate").value(birthDate));
        }
        result.andExpect(jsonPath(base + ".isGroupLeader").value(isLeader));
    }

    /**
     * Helper method to assert that the group details in the result match the expected values.
     */
    private static void assertGroup(
            ResultActions result, String name, String description, String shortName, String color) throws Exception {
        result.andExpect(jsonPath("$.name").value(name))
                .andExpect(jsonPath("$.description").value(description))
                .andExpect(jsonPath("$.shortName").value(shortName))
                .andExpect(jsonPath("$.color").value(color));
    }

    /**
     * Helper method to create a JSON payload for searching groups.
     */
    private static String createSearchPayload(String searchString) {
        return "{\"searchString\": \"" + searchString + "\"}";
    }

    /**
     * Helper method to create a JSON payload for creating a group with members.
     */
    private static String createGroupPayload(
            String name, String shortName, String color, String description, List<MemberEntry> memberEntries) {
        StringBuilder membersJson = new StringBuilder();
        membersJson.append("[");
        for (int i = 0; i < memberEntries.size(); i++) {
            MemberEntry entry = memberEntries.get(i);
            membersJson
                    .append("{\"memberId\":\"")
                    .append(entry.memberUUID())
                    .append("\"")
                    .append(",\"isGroupLeader\":")
                    .append(entry.isGroupLeader)
                    .append("}");
            if (i < memberEntries.size() - 1) {
                membersJson.append(",");
            }
        }
        membersJson.append("]");
        return String.format(
                "{\"name\":\"%s\",\"shortName\":\"%s\",\"color\":\"%s\",\"description\":\"%s\",\"members\":%s}",
                name, shortName, color, description, membersJson);
    }

    /**
     * Helper method to create a JSON payload for moving or copying members to another group.
     */
    private static String createTransferPayload(List<String> memberIds, UUID targetGroupId) {
        String memberIdsJson =
                memberIds.stream().map(memberId -> "\"" + memberId + "\"").collect(Collectors.joining(","));
        return String.format("{\"memberIds\":[%s],\"targetGroupId\":\"%s\"}", memberIdsJson, targetGroupId);
    }

    /**
     * Helper method to create a JSON payload for moving or copying members without a target group id.
     */
    private static String createTransferPayloadWithoutTargetGroupId(List<String> memberIds) {
        String memberIdsJson =
                memberIds.stream().map(memberId -> "\"" + memberId + "\"").collect(Collectors.joining(","));
        return String.format("{\"memberIds\":[%s]}", memberIdsJson);
    }

    /**
     * Helper record to represent a member entry in the group creation payload.
     * i.e: {memberId: UUID, isGroupLeader: boolean}
     */
    private record MemberEntry(String memberUUID, boolean isGroupLeader) {}

    private UUID createTargetGroup(String name, String shortName) {
        Group group = new Group(name, "Transfer target group", shortName);
        group.setColor("#123456");
        return groupRepository.saveAndFlush(group).getId();
    }

    // ############## TEST METHODS ##############

    @BeforeEach
    void getTotalElements() {
        totalGroupElements = Math.toIntExact(groupRepository.count());
        totalTestGroupMembers = Math.toIntExact(groupMemberRepository.countByGroup_Id(TEST_GROUP_ID));
    }

    @Test
    void testListGroups() throws Exception {
        mockMvc.perform(get("/groups").with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").exists())
                .andExpect(jsonPath("$[0].name").exists())
                .andExpect(jsonPath("$[0].color").exists())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(totalGroupElements));
    }

    @Test
    void returnsOkWithMappedFields_whenGroupExists() throws Exception {
        ResultActions result = mockMvc.perform(get("/groups/{id}", TEST_GROUP_ID)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                // Members array
                .andExpect(jsonPath("$.members").isArray())
                .andExpect(jsonPath("$.members.length()").value(2))
                // Leader array
                .andExpect(jsonPath("$.leader").isArray())
                .andExpect(jsonPath("$.leader.length()").value(1))
                .andExpect(jsonPath("$.leader[0]").value("22222222-2222-2222-2222-222222222222"));

        assertGroup(result, "Test Group", "A group for testing purposes", "TST", "#000000");
        assertMember(
                result,
                "11111111-1111-1111-1111-111111111111",
                "John",
                "Doe",
                "john.basic@example.com",
                null,
                null,
                false);
        assertMember(
                result,
                "22222222-2222-2222-2222-222222222222",
                "John",
                "Doe",
                "john.doe@example.com",
                "+41 79 123 45 67",
                "1990-05-15",
                true);
    }

    @Test
    void returnsNotFound_whenGroupDoesNotExist() throws Exception {
        mockMvc.perform(get("/groups/{id}", UUID.randomUUID())
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isNotFound());
    }

    @Test
    void returnsBadRequest_whenIdIsNotValidUuid() throws Exception {
        mockMvc.perform(get("/groups/{id}", "not-a-uuid")
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchGroups_returnsCorrectResult() throws Exception {
        // Search by name
        String payload = createSearchPayload("Trainer Group 2");
        mockMvc.perform(post("/groups/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(TRAINER_GROUP_2_ID.toString()))
                .andExpect(jsonPath("$[0].name").value("Trainer Group 2"))
                .andExpect(jsonPath("$[0].color").value("#FF6B6B"));

        // Search by short name
        payload = createSearchPayload("TST");
        mockMvc.perform(post("/groups/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(TEST_GROUP_ID.toString()))
                .andExpect(jsonPath("$[0].name").value("Test Group"))
                .andExpect(jsonPath("$[0].color").value("#000000"));
    }

    @Test
    void searchGroups_searchIsCaseInsensitive() throws Exception {
        String payload = createSearchPayload("teSt grOUp");
        String[] expectedIDs = {
            TEST_GROUP_ID.toString(),
            EVENT_TEST_GROUP_ID.toString(),
            EVENT_TEST_GROUP_2_ID.toString(),
            EVENT_TEST_GROUP_3_ID.toString()
        };

        mockMvc.perform(post("/groups/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.[*].id").value(containsInAnyOrder(expectedIDs)));
    }

    @Test
    void searchGroups_searchMatchesPartialTerms() throws Exception {
        // Should only match groups with name containing "test"
        String payload = createSearchPayload("test");
        String[] expectedIDs = {
            TEST_GROUP_ID.toString(),
            EVENT_TEST_GROUP_ID.toString(),
            EVENT_TEST_GROUP_2_ID.toString(),
            EVENT_TEST_GROUP_3_ID.toString()
        };

        mockMvc.perform(post("/groups/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(expectedIDs.length))
                .andExpect(jsonPath("$.[*].id").value(containsInAnyOrder(expectedIDs)));

        // Should only match groups with name containing "trainer"
        payload = createSearchPayload("trainer");
        expectedIDs = new String[] {TRAINER_GROUP_ID.toString(), TRAINER_GROUP_2_ID.toString()};
        mockMvc.perform(post("/groups/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(expectedIDs.length))
                .andExpect(jsonPath("$.[*].id").value(containsInAnyOrder(expectedIDs)));
    }

    @Test
    void searchGroups_withNoStringReturnsAllGroups() throws Exception {
        String payload = createSearchPayload("");
        mockMvc.perform(post("/groups/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(totalGroupElements));
    }

    @Test
    void searchGroups_withNoMatchReturnsEmpty() throws Exception {
        String payload = createSearchPayload("neverinhellwouldanyonesearchastringthislongandcomplicated");
        mockMvc.perform(post("/groups/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @Transactional
    void addMemberToGroup_returnsOkAndPersistsMembership() throws Exception {
        String payload = "{\"memberId\": \"" + MEMBER_NOT_IN_GROUP_ID + "\", \"isGroupLeader\": true}";

        mockMvc.perform(post("/groups/{id}/members", TEST_GROUP_ID)
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk());

        GroupMember groupMember = groupMemberRepository
                .findByGroup_IdAndMember_Id(TEST_GROUP_ID, MEMBER_NOT_IN_GROUP_ID)
                .orElseThrow();

        assertTrue(groupMember.isGroupLeader());
    }

    @Test
    @Transactional
    void addMemberToGroup_updatesLeaderFlag_whenMemberAlreadyInGroup() throws Exception {
        String payload = "{\"memberId\": \"" + BASIC_MEMBER_ID + "\", \"isGroupLeader\": true}";

        mockMvc.perform(post("/groups/{id}/members", TEST_GROUP_ID)
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk());

        GroupMember groupMember = groupMemberRepository
                .findByGroup_IdAndMember_Id(TEST_GROUP_ID, BASIC_MEMBER_ID)
                .orElseThrow();

        assertTrue(groupMember.isGroupLeader());
    }

    @Test
    @Transactional
    void addMemberToGroup_returnsNotFound_whenMemberDoesNotExist() throws Exception {
        String payload = "{\"memberId\": \"" + UUID.randomUUID() + "\", \"isGroupLeader\": false}";

        mockMvc.perform(post("/groups/{id}/members", TEST_GROUP_ID)
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void copyMembersToGroup_returnsOkAndCopiesMembership() throws Exception {
        UUID targetGroupId = createTargetGroup("Copy Target", "CPY1");
        String payload = createTransferPayload(List.of(BASIC_MEMBER_ID.toString()), targetGroupId);

        mockMvc.perform(post("/groups/{id}/copy", TEST_GROUP_ID)
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk());

        assertTrue(groupMemberRepository.existsByGroup_IdAndMember_Id(TEST_GROUP_ID, BASIC_MEMBER_ID));
        assertEquals(totalTestGroupMembers, groupMemberRepository.countByGroup_Id(TEST_GROUP_ID));

        GroupMember copiedMembership = groupMemberRepository
                .findByGroup_IdAndMember_Id(targetGroupId, BASIC_MEMBER_ID)
                .orElseThrow();

        assertFalse(copiedMembership.isGroupLeader());
    }

    @Test
    @Transactional
    void copyMembersToGroup_returnsBadRequest_whenTargetGroupIdIsMissing() throws Exception {
        String payload = createTransferPayloadWithoutTargetGroupId(List.of(BASIC_MEMBER_ID.toString()));

        mockMvc.perform(post("/groups/{id}/copy", TEST_GROUP_ID)
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @Transactional
    void moveMembersToGroup_returnsOkAndMovesMembership() throws Exception {
        UUID targetGroupId = createTargetGroup("Move Target", "MOV1");
        String payload = createTransferPayload(List.of(LEADER_MEMBER_ID.toString()), targetGroupId);

        mockMvc.perform(post("/groups/{id}/move", TEST_GROUP_ID)
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk());

        assertFalse(groupMemberRepository.existsByGroup_IdAndMember_Id(TEST_GROUP_ID, LEADER_MEMBER_ID));
        assertEquals(totalTestGroupMembers - 1, groupMemberRepository.countByGroup_Id(TEST_GROUP_ID));

        GroupMember movedMembership = groupMemberRepository
                .findByGroup_IdAndMember_Id(targetGroupId, LEADER_MEMBER_ID)
                .orElseThrow();

        assertTrue(movedMembership.isGroupLeader());
    }

    @Test
    @Transactional
    void moveMembersToGroup_returnsBadRequest_whenMemberIdsAreEmpty() throws Exception {
        UUID targetGroupId = createTargetGroup("Move Empty", "MOV0");
        String payload = createTransferPayload(List.of(), targetGroupId);

        mockMvc.perform(post("/groups/{id}/move", TEST_GROUP_ID)
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @Transactional
    void moveMembersToGroup_returnsNotFound_whenMembershipDoesNotExist() throws Exception {
        UUID targetGroupId = createTargetGroup("Move Missing", "MOV2");
        String payload = createTransferPayload(List.of(MEMBER_NOT_IN_GROUP_ID.toString()), targetGroupId);

        mockMvc.perform(post("/groups/{id}/move", TEST_GROUP_ID)
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isNotFound());

        assertFalse(groupMemberRepository.existsByGroup_IdAndMember_Id(targetGroupId, MEMBER_NOT_IN_GROUP_ID));
    }

    @Test
    @Transactional
    void removeMemberFromGroup_returnsOkAndDeletesMembership() throws Exception {
        mockMvc.perform(delete("/groups/{groupId}/members/{memberId}", TEST_GROUP_ID, BASIC_MEMBER_ID)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk());

        assertFalse(groupMemberRepository.existsByGroup_IdAndMember_Id(TEST_GROUP_ID, BASIC_MEMBER_ID));
        assertEquals(totalTestGroupMembers - 1, groupMemberRepository.countByGroup_Id(TEST_GROUP_ID));
    }

    @Test
    @Transactional
    void removeMemberFromGroup_returnsNotFound_whenMembershipDoesNotExist() throws Exception {
        mockMvc.perform(delete("/groups/{groupId}/members/{memberId}", TEST_GROUP_ID, MEMBER_NOT_IN_GROUP_ID)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void deleteGroup_returnsNoContentAndDeletesGroup() throws Exception {
        mockMvc.perform(delete("/groups/{id}", TEST_GROUP_ID)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isNoContent());

        assertFalse(groupRepository.existsById(TEST_GROUP_ID));
    }

    @Test
    void deleteGroup_returnsNotFound_whenGroupDoesNotExist() throws Exception {
        mockMvc.perform(delete("/groups/{id}", UUID.randomUUID())
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteGroup_returnsBadRequest_whenIdIsNotValidUuid() throws Exception {
        mockMvc.perform(delete("/groups/{id}", "not-a-uuid")
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    static Stream<Arguments> missingFieldGroupProvider() {
        return Stream.of(
                Arguments.of("{}"),
                Arguments.of("{\"name\":\"Test Group\",\"color\":\"#123456\"}"), // missing shortName
                Arguments.of("{\"shortName\":\"TST\",\"color\":\"#123456\"}") // missing name
                );
    }

    static Stream<Arguments> invalidGroupProvider() {
        return Stream.of(
                // Name length
                Arguments.of(String.format(
                        "{\"name\":\"%s\",\"shortName\":\"TST\",\"color\":\"#123456\"}", "A".repeat(101))),
                // ShortName length and format
                Arguments.of("{\"name\":\"Test Group\",\"shortName\":\"TOOLONG\",\"color\":\"#123456\"}"),
                Arguments.of("{\"name\":\"Test Group\",\"shortName\":\"T$T\",\"color\":\"#123456\"}"),
                // Color format
                Arguments.of("{\"name\":\"Test Group\",\"shortName\":\"TST\",\"color\":\"123456\"}"), // missing #
                Arguments.of("{\"name\":\"Test Group\",\"shortName\":\"TST\",\"color\":\"#ZZZZZZ\"}"), // invalid hex
                // Description too long
                Arguments.of(String.format(
                        "{\"name\":\"Test Group\",\"shortName\":\"TST\",\"color\":\"#123456\",\"description\":\"%s\"}",
                        "D".repeat(256))));
    }

    @Transactional
    @ParameterizedTest
    @MethodSource("missingFieldGroupProvider")
    void createGroup_missingFields_returnsBadRequest(String payload) throws Exception {
        mockMvc.perform(post("/groups")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Transactional
    @ParameterizedTest
    @MethodSource("invalidGroupProvider")
    void createGroup_invalidPayload_returnsBadRequest(String payload) throws Exception {
        mockMvc.perform(post("/groups")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    static Stream<Arguments> validGroupProvider() {
        return Stream.of(
                // All required fields, minimal
                Arguments.of("{\"name\":\"Test Group 2\",\"shortName\":\"TST2\",\"color\":\"#123456\"}"),
                // Edge: name exactly 100 chars
                Arguments.of(String.format(
                        "{\"name\":\"%s\",\"shortName\":\"AAA\",\"color\":\"#123456\"}", "A".repeat(100))),
                // Edge: shortName exactly 5 chars
                Arguments.of("{\"name\":\"Test Group 3\",\"shortName\":\"TST3\",\"color\":\"#123456\"}"),
                // Edge: description exactly 255 chars
                Arguments.of(String.format(
                        "{\"name\":\"Test Group 4\",\"shortName\":\"TST4\","
                                + "\"color\":\"#123456\",\"description\":\"%s\"}",
                        "D".repeat(255))),
                // Lower bounds
                Arguments.of("{\"name\":\"A\",\"shortName\":\"A\",\"color\":\"#000000\"}"));
    }

    @Transactional
    @ParameterizedTest
    @MethodSource("validGroupProvider")
    void createGroup_validPayload_returnsCreated(String payload) throws Exception {
        mockMvc.perform(post("/groups")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/groups").with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(totalGroupElements + 1));
    }

    @Transactional
    @Test
    void createGroup_withValidMembers() throws Exception {
        List<MemberEntry> members = List.of(
                new MemberEntry("11111111-1111-1111-1111-111111111111", false),
                new MemberEntry("22222222-2222-2222-2222-222222222222", true));

        String payload = createGroupPayload("Group With Members", "GWM", "#123456", "A group with members", members);

        mockMvc.perform(post("/groups")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.members").isArray())
                .andExpect(jsonPath("$.members.length()").value(2))
                .andExpect(jsonPath("$.members[?(@.memberId=='11111111-1111-1111-1111-111111111111')]")
                        .exists())
                .andExpect(jsonPath("$.members[?(@.memberId=='11111111-1111-1111-1111-111111111111')].isGroupLeader")
                        .value(false))
                .andExpect(jsonPath("$.members[?(@.memberId=='22222222-2222-2222-2222-222222222222')]")
                        .exists())
                .andExpect(jsonPath("$.members[?(@.memberId=='22222222-2222-2222-2222-222222222222')].isGroupLeader")
                        .value(true));

        // Verify that the group can now be found by searching for it
        payload = createSearchPayload("GWM");

        String groupId = mockMvc.perform(post("/groups/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").exists())
                .andReturn()
                .getResponse()
                .getContentAsString()
                .replaceAll(".*\"id\":\"([^\"]+)\".*", "$1");

        ResultActions result = mockMvc.perform(
                        get("/groups/{id}", groupId).with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                // Members array
                .andExpect(jsonPath("$.members").isArray())
                .andExpect(jsonPath("$.members.length()").value(2))
                // Leader array
                .andExpect(jsonPath("$.leader").isArray())
                .andExpect(jsonPath("$.leader.length()").value(1))
                .andExpect(jsonPath("$.leader[0]").value("22222222-2222-2222-2222-222222222222"));

        assertGroup(result, "Group With Members", "A group with members", "GWM", "#123456");
        assertMember(
                result,
                "11111111-1111-1111-1111-111111111111",
                "John",
                "Doe",
                "john.basic@example.com",
                null,
                null,
                false);
        assertMember(
                result,
                "22222222-2222-2222-2222-222222222222",
                "John",
                "Doe",
                "john.doe@example.com",
                "+41 79 123 45 67",
                "1990-05-15",
                true);
    }

    @Transactional
    @Test
    void createGroup_withoutMembersField_returnsCreatedWithNoMembers() throws Exception {
        String payload = createGroupPayload("Group Without Members Field", "GWMF", "#2255AA", "", List.of());

        mockMvc.perform(post("/groups")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Group Without Members Field"))
                .andExpect(jsonPath("$.shortName").value("GWMF"))
                .andExpect(jsonPath("$.members").isArray())
                .andExpect(jsonPath("$.members.length()").value(0))
                .andExpect(jsonPath("$.leader").isArray())
                .andExpect(jsonPath("$.leader.length()").value(0));
    }

    @Transactional
    @Test
    void createGroup_withValidAndDuplicateMembers_onlyUniqueValidMembersAdded() throws Exception {
        List<MemberEntry> members = List.of(
                new MemberEntry("11111111-1111-1111-1111-111111111111", false),
                new MemberEntry("22222222-2222-2222-2222-222222222222", true),
                new MemberEntry("11111111-1111-1111-1111-111111111111", false));

        String payload = createGroupPayload("Group With Members", "GWM", "#123456", "", members);

        mockMvc.perform(post("/groups")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.members").isArray())
                .andExpect(jsonPath("$.members.length()").value(2))
                .andExpect(jsonPath("$.members[?(@.memberId=='11111111-1111-1111-1111-111111111111')]")
                        .exists())
                .andExpect(jsonPath("$.members[?(@.memberId=='22222222-2222-2222-2222-222222222222')]")
                        .exists());
    }

    @Test
    void createGroup_withInvalidMember_returnsBadRequest() throws Exception {
        List<MemberEntry> members = List.of(
                new MemberEntry("11111111-1111-1111-1111-111111111111", false),
                new MemberEntry("99999999-9999-9999-9999-999999999999", false));

        String payload = createGroupPayload("Group With Invalid Member", "GIM", "#654321", "", members);

        mockMvc.perform(post("/groups")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isNotFound());
    }

    @Test
    void createGroup_withInvalidMember_doesNotPersistGroup() throws Exception {
        String uniqueShortName = "GIMA";
        List<MemberEntry> members = List.of(
                new MemberEntry("11111111-1111-1111-1111-111111111111", false),
                new MemberEntry("99999999-9999-9999-9999-999999999999", false));

        String payload = createGroupPayload("Group Atomicity Check", uniqueShortName, "#654321", "", members);

        long before = groupRepository.countByShortName(uniqueShortName);
        assertEquals(0L, before);

        mockMvc.perform(post("/groups")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isNotFound());

        long after = groupRepository.countByShortName(uniqueShortName);
        assertEquals(0L, after);
    }

    @Test
    void createGroup_withInvalidMemberFormat_returnsInternalServerError() throws Exception {
        List<MemberEntry> members = List.of(new MemberEntry("not-a-uuid", true));

        String payload = createGroupPayload("Group With Invalid Member Format", "GIMF", "#654321", "", members);

        mockMvc.perform(post("/groups")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isInternalServerError());
    }

    @Test
    void createGroup_withDuplicateNames_returnsConflict() throws Exception {

        List<MemberEntry> members = List.of(
                new MemberEntry("11111111-1111-1111-1111-111111111111", false),
                new MemberEntry("22222222-2222-2222-2222-222222222222", true));

        String payload = createGroupPayload("Duplicate Group", "DUP", "#123456", "", members);

        mockMvc.perform(post("/groups")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isCreated());

        // group with the same name
        payload = createGroupPayload("Duplicate Group", "DUP1", "#123456", "", List.of());

        mockMvc.perform(post("/groups")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isConflict());

        // group with the same short name
        payload = createGroupPayload("Another Duplicate Group", "DUP", "#123456", "", List.of());

        mockMvc.perform(post("/groups")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isConflict());
    }

    @Transactional
    @Test
    void updateGroup_withValidData_returnsUpdatedGroup() throws Exception {
        String updatePayload =
                createGroupPayload("Updated Group Name", "UPD", "#654321", "Updated description", List.of());
        mockMvc.perform(patch("/groups/{id}", TEST_GROUP_ID)
                        .content(updatePayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Group Name"))
                .andExpect(jsonPath("$.color").value("#654321"))
                .andExpect(jsonPath("$.description").value("Updated description"));
    }

    @Transactional
    @Test
    void updateGroup_withMembers_overwritesGroupMembers() throws Exception {
        List<MemberEntry> members = List.of(new MemberEntry("33333333-3333-3333-3333-333333333333", false));

        String updatePayload =
                createGroupPayload("Updated Group Name", "UPD", "#654321", "Updated description", members);
        ResultActions result = mockMvc.perform(patch("/groups/{id}", TEST_GROUP_ID)
                        .content(updatePayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members.length()").value(1));

        assertGroup(result, "Updated Group Name", "Updated description", "UPD", "#654321");
        assertMember(
                result,
                "33333333-3333-3333-3333-333333333333",
                "Guardian",
                "Member",
                "guardian@example.com",
                null,
                null,
                false);
    }

    @Transactional
    @Test
    void updateGroup_ignoresDuplicateMembers() throws Exception {
        List<MemberEntry> members = List.of(
                new MemberEntry("33333333-3333-3333-3333-333333333333", false),
                new MemberEntry("33333333-3333-3333-3333-333333333333", false));

        String updatePayload =
                createGroupPayload("Updated Group Name", "UPD", "#654321", "Updated description", members);
        ResultActions result = mockMvc.perform(patch("/groups/{id}", TEST_GROUP_ID)
                        .content(updatePayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members.length()").value(1));

        assertGroup(result, "Updated Group Name", "Updated description", "UPD", "#654321");
        assertMember(
                result,
                "33333333-3333-3333-3333-333333333333",
                "Guardian",
                "Member",
                "guardian@example.com",
                null,
                null,
                false);
    }

    @Transactional
    @Test
    void updateGroup_ignoresNullValues() throws Exception {
        String updatePayload = "{\"name\":\"Updated Group Name\"}";

        ResultActions result = mockMvc.perform(patch("/groups/{id}", TEST_GROUP_ID)
                        .content(updatePayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members.length()").value(2));

        // The name should be updated, but the other fields should remain unchanged
        assertGroup(result, "Updated Group Name", "A group for testing purposes", "TST", "#000000");
        // The members should remain unchanged
        assertMember(
                result,
                "11111111-1111-1111-1111-111111111111",
                "John",
                "Doe",
                "john.basic@example.com",
                null,
                null,
                false);
        assertMember(
                result,
                "22222222-2222-2222-2222-222222222222",
                "John",
                "Doe",
                "john.doe@example.com",
                "+41 79 123 45 67",
                "1990-05-15",
                true);
    }

    @Transactional
    @ParameterizedTest
    @MethodSource("missingFieldGroupProvider")
    void updateGroup_handlesMissingFields(String payload) throws Exception {
        mockMvc.perform(patch("/groups/{id}", TEST_GROUP_ID)
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk());
    }

    @Transactional
    @ParameterizedTest
    @MethodSource("invalidGroupProvider")
    void updateGroup_failsOnInvalidValues(String payload) throws Exception {
        mockMvc.perform(patch("/groups/{id}", TEST_GROUP_ID)
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listGroups_forbiddenForMemberAndNone() throws Exception {
        mockMvc.perform(get("/groups").with(testAuthHelper.authenticatedJwt(Role.MEMBER)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/groups").with(testAuthHelper.authenticatedJwt(Role.NONE)))
                .andExpect(status().isForbidden());
    }

    @Test
    void getGroup_forbiddenForMemberAndNone() throws Exception {
        mockMvc.perform(get("/groups/{id}", TEST_GROUP_ID).with(testAuthHelper.authenticatedJwt(Role.MEMBER)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/groups/{id}", TEST_GROUP_ID).with(testAuthHelper.authenticatedJwt(Role.NONE)))
                .andExpect(status().isForbidden());
    }

    @Test
    void searchGroups_forbiddenForMemberAndNone() throws Exception {
        String payload = createSearchPayload("Test");
        mockMvc.perform(post("/groups/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.MEMBER)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/groups/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.NONE)))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminOnlyEndpoints_forbiddenForTrainerMemberAndNone() throws Exception {
        String payload = createGroupPayload("Forbidden Test", "FBD", "#123456", "", List.of());
        String transferPayload = createTransferPayload(List.of(BASIC_MEMBER_ID.toString()), TEST_GROUP_ID);

        // create
        mockMvc.perform(post("/groups")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.TRAINER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/groups")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.MEMBER)))
                .andExpect(status().isForbidden());

        // update
        mockMvc.perform(patch("/groups/{id}", TEST_GROUP_ID)
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.TRAINER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/groups/{id}", TEST_GROUP_ID)
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.MEMBER)))
                .andExpect(status().isForbidden());

        // delete
        mockMvc.perform(delete("/groups/{id}", TEST_GROUP_ID).with(testAuthHelper.authenticatedJwt(Role.TRAINER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/groups/{id}", TEST_GROUP_ID).with(testAuthHelper.authenticatedJwt(Role.MEMBER)))
                .andExpect(status().isForbidden());

        // add member
        String addMemberPayload = "{\"memberId\": \"" + BASIC_MEMBER_ID + "\", \"isGroupLeader\": false}";
        mockMvc.perform(post("/groups/{id}/members", TEST_GROUP_ID)
                        .content(addMemberPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.TRAINER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/groups/{id}/members", TEST_GROUP_ID)
                        .content(addMemberPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.MEMBER)))
                .andExpect(status().isForbidden());

        // copy
        mockMvc.perform(post("/groups/{id}/copy", TEST_GROUP_ID)
                        .content(transferPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.TRAINER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/groups/{id}/copy", TEST_GROUP_ID)
                        .content(transferPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.MEMBER)))
                .andExpect(status().isForbidden());

        // move
        mockMvc.perform(post("/groups/{id}/move", TEST_GROUP_ID)
                        .content(transferPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.TRAINER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/groups/{id}/move", TEST_GROUP_ID)
                        .content(transferPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.MEMBER)))
                .andExpect(status().isForbidden());

        // remove member
        mockMvc.perform(delete("/groups/{groupId}/members/{memberId}", TEST_GROUP_ID, BASIC_MEMBER_ID)
                        .with(testAuthHelper.authenticatedJwt(Role.TRAINER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/groups/{groupId}/members/{memberId}", TEST_GROUP_ID, BASIC_MEMBER_ID)
                        .with(testAuthHelper.authenticatedJwt(Role.MEMBER)))
                .andExpect(status().isForbidden());
    }

    @Test
    void listGroups_trainer_seesOnlyTheirGroups() throws Exception {
        String[] expectedIDs = {"50000004-0000-0000-0000-000000000004", "50000005-0000-0000-0000-000000000005"};
        mockMvc.perform(get("/groups").with(testAuthHelper.authenticatedJwt(Role.TRAINER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$.[*].id").value(containsInAnyOrder(expectedIDs)));
    }

    @Test
    void getGroup_trainer_member_returnsOk() throws Exception {
        mockMvc.perform(get("/groups/{id}", UUID.fromString("50000004-0000-0000-0000-000000000004"))
                        .with(testAuthHelper.authenticatedJwt(Role.TRAINER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.leader").isArray())
                .andExpect(jsonPath("$.leader[0]").value("55555555-5555-5555-5555-555555555555"));
    }

    @Test
    void getGroup_trainer_notMember_forbidden() throws Exception {
        mockMvc.perform(get("/groups/{id}", TEST_GROUP_ID).with(testAuthHelper.authenticatedJwt(Role.TRAINER)))
                .andExpect(status().isForbidden());
    }

    @Test
    void searchGroups_trainer_filteredToTheirGroups() throws Exception {
        // empty search -> all groups, but trainer should only see their groups
        String payload = createSearchPayload("");
        mockMvc.perform(post("/groups/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.TRAINER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value("50000004-0000-0000-0000-000000000004"))
                .andExpect(jsonPath("$[1].id").value("50000005-0000-0000-0000-000000000005"));

        // search for a group the trainer is not a member of -> empty
        payload = createSearchPayload("Test Group");
        mockMvc.perform(post("/groups/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.TRAINER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
