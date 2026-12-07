package ch.ssgn.clubmanager.backend.controller;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.in;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ch.ssgn.clubmanager.backend.entity.Member;
import ch.ssgn.clubmanager.backend.entity.Role;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.repository.MemberRepository;
import ch.ssgn.clubmanager.backend.repository.UserAccountRepository;
import ch.ssgn.clubmanager.backend.security.TestAuthHelper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * End-to-end tests for MemberController.
 * <p>
 * The full Spring application context is loaded (@SpringBootTest), including
 * the real repository and a real in-memory H2 database configured by the test profile.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MemberControllerTest {

    private static final UUID BASIC_MEMBER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID FULL_MEMBER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID FULL_GUARDIAN_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID PATCH_TARGET_MEMBER_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID TRAINER_MEMBER_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");

    private static final String PATCH_PAYLOAD = """
        {
            "firstName": "Patch",
            "lastName": "Target",
            "email": "patch.target.updated@example.com"
        }
        """;

    private static final String CREATE_PAYLOAD = """
        {
          "firstName": "Create",
          "lastName": "Member",
          "email": "create.member@example.com",
          "ahv": "756.9217.0769.85",
          "licenseNumber": "LIC-2026-NEW",
          "birthDate": "1995-03-15",
          "phone": "+41 44 765 43 21",
          "address": {
            "street": "Lindenstrasse 2",
            "country": "CHE",
            "city": "Geneva",
            "postcode": "1200"
          },
          "joinDate": "2021-06-01",
          "gender": "female",
          "groups": []
        }
        """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private TestAuthHelper testAuthHelper;

    private int totalElements;
    private int totalGroupMembers;

    /**
     * Sets totalElements to the amount of rows in the members table
     */
    @BeforeEach
    void setUp() {
        totalElements = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM member", Integer.class);
        totalGroupMembers = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM group_member" + " WHERE group_id=(SELECT id FROM groups WHERE name='Test Group')",
                Integer.class);
    }

    @Test
    void returnsOkWithMappedFields_whenMemberExists() throws Exception {
        mockMvc.perform(get("/members/{id}", BASIC_MEMBER_ID)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.lastName").value("Doe"))
                .andExpect(jsonPath("$.email").value("john.basic@example.com"));
    }

    @Test
    void returnsOkWithAllOptionalFields_whenMemberHasFullData() throws Exception {
        mockMvc.perform(get("/members/{id}", FULL_MEMBER_ID)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.lastName").value("Doe"))
                .andExpect(jsonPath("$.email").value("john.doe@example.com"))
                .andExpect(jsonPath("$.ahv").value("756.9217.0769.85"))
                .andExpect(jsonPath("$.licenseNumber").value("LIC-2024-001"))
                .andExpect(jsonPath("$.birthDate").value("1990-05-15"))
                .andExpect(jsonPath("$.joinDate").value("2020-01-01"))
                .andExpect(jsonPath("$.guardian").value(FULL_GUARDIAN_ID.toString()))
                .andExpect(jsonPath("$.gender").value("male"));
    }

    @Test
    void returnsNotFound_whenMemberDoesNotExist() throws Exception {
        mockMvc.perform(get("/members/{id}", UUID.randomUUID())
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isNotFound());
    }

    @Test
    void returnsBadRequest_whenIdIsNotValidUuid() throws Exception {
        mockMvc.perform(get("/members/{id}", "not-a-uuid").with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnsBadRequest_whenIdIsNull() throws Exception {
        mockMvc.perform(get("/members/null").with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listMembers_returnsOkWithPagedMembers_whenCalledWithDefaults() throws Exception {
        // Default page size per API definition
        int pageSize = 20;
        mockMvc.perform(get("/members").with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(Math.min(totalElements, pageSize)))
                .andExpect(jsonPath("$.totalElements").value(totalElements))
                .andExpect(jsonPath("$.pageSize").value(pageSize))
                .andExpect(jsonPath("$.pageNumber").value(0))
                .andExpect(jsonPath("$.totalPages").value(Math.ceil((double) totalElements / pageSize)));
    }

    @Test
    void listMembers_returnsCorrectMemberData_whenCalledWithDefaults() throws Exception {
        mockMvc.perform(get("/members").with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.email == 'john.basic@example.com')].firstName")
                        .value(hasItem("John")))
                .andExpect(jsonPath("$.content[?(@.email == 'john.basic@example.com')].lastName")
                        .value(hasItem("Doe")));
    }

    @Test
    void listMembers_returnsFirstPage_whenPageAndSizeAreExplicit() throws Exception {
        int pageNumber = 1;
        int pageSize = 2;
        mockMvc.perform(get("/members")
                        .param("page", Integer.toString(pageNumber))
                        .param("size", Integer.toString(pageSize))
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(pageSize))
                .andExpect(jsonPath("$.pageNumber").value(0))
                .andExpect(jsonPath("$.pageSize").value(pageSize))
                .andExpect(jsonPath("$.totalElements").value(totalElements))
                .andExpect(jsonPath("$.totalPages").value(Math.ceil((double) totalElements / pageSize)));
    }

    @Test
    void listMembers_returnsLastPage_whenRequestingSecondPage() throws Exception {
        int pageNumber = 2;
        int pageSize = 2;
        mockMvc.perform(get("/members")
                        .param("page", Integer.toString(pageNumber))
                        .param("size", Integer.toString(pageSize))
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(pageSize))
                .andExpect(jsonPath("$.pageNumber").value(1))
                .andExpect(jsonPath("$.totalElements").value(totalElements))
                .andExpect(jsonPath("$.totalPages").value(Math.ceil((double) totalElements / pageSize)));
    }

    @Test
    void listMembers_returnsSingleElement_whenSizeIsOne() throws Exception {
        int pageNumber = 1;
        int pageSize = 1;
        mockMvc.perform(get("/members")
                        .param("page", Integer.toString(pageNumber))
                        .param("size", Integer.toString(pageSize))
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(pageSize))
                .andExpect(jsonPath("$.pageSize").value(pageSize))
                .andExpect(jsonPath("$.totalElements").value(totalElements))
                .andExpect(jsonPath("$.totalPages").value(Math.ceil((double) totalElements / pageSize)));
    }

    @Test
    void listMembers_returnsBadRequest_whenPageIsZero() throws Exception {
        mockMvc.perform(get("/members")
                        .param("page", "0")
                        .param("size", "10")
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listMembers_returnsBadRequest_whenPageIsNegative() throws Exception {
        mockMvc.perform(get("/members")
                        .param("page", "-1")
                        .param("size", "10")
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listMembers_returnsBadRequest_whenSizeIsZero() throws Exception {
        mockMvc.perform(get("/members")
                        .param("page", "1")
                        .param("size", "0")
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listMembers_returnsBadRequest_whenSizeIsNegative() throws Exception {
        mockMvc.perform(get("/members")
                        .param("page", "1")
                        .param("size", "-5")
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listMembers_returnsBadRequest_whenPageIsNotANumber() throws Exception {
        mockMvc.perform(get("/members")
                        .param("page", "abc")
                        .param("size", "10")
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listMembers_returnsBadRequest_whenSizeIsNotANumber() throws Exception {
        mockMvc.perform(get("/members")
                        .param("page", "1")
                        .param("size", "abc")
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listMembers_returnsEmptyContent_whenPageExceedsTotalPages() throws Exception {
        mockMvc.perform(get("/members")
                        .param("page", "999")
                        .param("size", "10")
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(totalElements));
    }

    @Test
    void listMembers_returnsForbidden_whenWrongRole() throws Exception {
        mockMvc.perform(get("/members")
                        .param("page", "1")
                        .param("size", "10")
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.MEMBER)))
                .andExpect(status().isForbidden());
    }

    @Test
    void listMembers_onlyShowsAssignedMembers() throws Exception {

        String[] expectedIDs = {
            TRAINER_MEMBER_ID.toString(),
            PATCH_TARGET_MEMBER_ID.toString(),
            FULL_GUARDIAN_ID.toString(),
            BASIC_MEMBER_ID.toString()
        };

        mockMvc.perform(get("/members").with(testAuthHelper.authenticatedJwt(TRAINER_MEMBER_ID, Role.TRAINER)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(expectedIDs.length))
                .andExpect(jsonPath("$.content[*].id").value(containsInAnyOrder(expectedIDs)));
    }

    @Test
    void updateMembers_updatesDatabase_whenInputValid() throws Exception {
        mockMvc.perform(patch("/members/{id}", PATCH_TARGET_MEMBER_ID)
                        .content(PATCH_PAYLOAD)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("patch.target.updated@example.com"));

        mockMvc.perform(get("/members/{id}", PATCH_TARGET_MEMBER_ID)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.email").value("patch.target.updated@example.com"));
    }

    @Test
    void updateMembers_updateGuardianWhenExisiting() throws Exception {
        String guardianPayload = """
            {
                "firstName": "Patch",
                "lastName": "Target",
                "email": "patch.target.updated@example.com",
                "guardian": "33333333-3333-3333-3333-333333333333"
            }
            """;

        mockMvc.perform(patch("/members/{id}", PATCH_TARGET_MEMBER_ID)
                        .content(guardianPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.guardian").value("33333333-3333-3333-3333-333333333333"));

        // Removing the guardian by setting it to null should work
        guardianPayload = """
            {
                "firstName": "Patch",
                "lastName": "Target",
                "email": "patch.target.updated@example.com",
                "guardian": null
            }
            """;

        mockMvc.perform(patch("/members/{id}", PATCH_TARGET_MEMBER_ID)
                        .content(guardianPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.guardian").doesNotExist());
    }

    @Test
    void updateMembers_failsOnInvalidGuardian() throws Exception {
        String guardianPayload = """
            {
                "firstName": "Patch",
                "lastName": "Target",
                "email": "patch.target.updated@example.com",
                "guardian": "33333333-3333-3333-3333-333333333334"
            }
            """;

        mockMvc.perform(patch("/members/{id}", PATCH_TARGET_MEMBER_ID)
                        .content(guardianPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateMembers_returnsBadRequest_whenIdInvalid() throws Exception {
        mockMvc.perform(patch("/members/{id}", "not-a-uuid")
                        .content(PATCH_PAYLOAD)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateMembers_returnsInternalServerError_whenContentInvalid() throws Exception {
        mockMvc.perform(patch("/members/{id}", BASIC_MEMBER_ID)
                        .content("not JSON")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isInternalServerError());

        mockMvc.perform(patch("/members/{id}", BASIC_MEMBER_ID)
                        .content(PATCH_PAYLOAD)
                        .contentType(MediaType.IMAGE_PNG)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @Transactional
    void deleteMember_returnsNoContent_whenMemberExists() throws Exception {
        mockMvc.perform(delete("/members/{id}", BASIC_MEMBER_ID)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isNoContent());
    }

    @Test
    @Transactional
    void deleteMember_returnsNotFound_whenMemberDoesNotExist() throws Exception {
        mockMvc.perform(delete("/members/{id}", UUID.randomUUID())
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void deleteMember_returnsBadRequest_whenIdIsNotValidUuid() throws Exception {
        mockMvc.perform(delete("/members/{id}", "not-a-uuid").with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @Transactional
    void deleteMember_returnsBadRequest_whenIdIsNull() throws Exception {
        mockMvc.perform(delete("/members/null").with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteMember_returnsConflict_whenMemberHasGuardian() throws Exception {
        mockMvc.perform(delete("/members/{id}", FULL_GUARDIAN_ID)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/members/{id}", FULL_GUARDIAN_ID)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk());
    }

    @Test
    @Transactional
    void deleteMember_worksOnValidMembers() throws Exception {
        String responseBody = mockMvc.perform(post("/members")
                        .content(CREATE_PAYLOAD)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String createdId = new ObjectMapper().readTree(responseBody).get("id").asText();

        mockMvc.perform(delete("/members/{id}", createdId).with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isNoContent());
    }

    @Test
    @Transactional
    void createMember_returnsCreatedWithMappedFields_whenInputValid() throws Exception {
        mockMvc.perform(post("/members")
                        .content(CREATE_PAYLOAD)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.firstName").value("Create"))
                .andExpect(jsonPath("$.lastName").value("Member"))
                .andExpect(jsonPath("$.email").value("create.member@example.com"))
                .andExpect(jsonPath("$.ahv").value("756.9217.0769.85"))
                .andExpect(jsonPath("$.licenseNumber").value("LIC-2026-NEW"))
                .andExpect(jsonPath("$.birthDate").value("1995-03-15"))
                .andExpect(jsonPath("$.phone").value("+41 44 765 43 21"))
                .andExpect(jsonPath("$.address.street").value("Lindenstrasse 2"))
                .andExpect(jsonPath("$.address.country").value("CHE"))
                .andExpect(jsonPath("$.address.city").value("Geneva"))
                .andExpect(jsonPath("$.address.postcode").value("1200"))
                .andExpect(jsonPath("$.joinDate").value("2021-06-01"))
                .andExpect(jsonPath("$.gender").value("female"));
    }

    @Test
    @Transactional
    void createMember_persistsMemberAndReturnsFetchableId_whenInputValid() throws Exception {
        String responseBody = mockMvc.perform(post("/members")
                        .content(CREATE_PAYLOAD)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String createdId = new ObjectMapper().readTree(responseBody).get("id").asText();

        mockMvc.perform(get("/members/{id}", createdId)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.firstName").value("Create"))
                .andExpect(jsonPath("$.lastName").value("Member"))
                .andExpect(jsonPath("$.email").value("create.member@example.com"))
                .andExpect(jsonPath("$.licenseNumber").value("LIC-2026-NEW"));
    }

    @Test
    @Transactional
    void createMember_returnsBadRequest_whenRequiredFieldsMissing() throws Exception {
        String invalidPayload = """
            {
              "email": "invalid@example.com"
            }
            """;

        mockMvc.perform(post("/members")
                        .content(invalidPayload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @CsvSource({
        "John, $.content[0].firstName, John",
        "Doe, $.content[0].lastName, Doe",
        "john.basic@example.com, $.content[0].email, john.basic@example.com",
        "Zürich, $.content[0].address.city, Zürich",
        "Teststrasse 1, $.content[0].address.street, Teststrasse 1",
        "8000, $.content[0].address.postcode, 8000",
        "CHE, $.content[0].address.country, CHE",
        "+41 79 123 45 67, $.content[0].phone, +41 79 123 45 67",
        "756.9217.0769.85, $.content[0].ahv, 756.9217.0769.85",
        "756.9217.0769.85, $.content[0].licenseNumber, LIC-2024-001"
    })
    @Transactional
    void searchMembers_returnsCorrectResult(String searchString, String jsonPath, String expectedValue)
            throws Exception {
        String payload = createSearchPayload(searchString, List.of(), null, null, 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath(jsonPath).value(expectedValue));
    }

    @Test
    void searchMembers_searchIsCaseInsensitive() throws Exception {
        String payload = createSearchPayload("john", List.of(), null, null, 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].firstName").value("John"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"hans", "peter", "hans-peter", "ans-", "ns-pet"})
    void searchMembers_searchWithHyphen(String searchString) throws Exception {
        String payload = createSearchPayload(searchString, List.of(), null, null, 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].firstName").value("Hans-Peter"));
    }

    @Test
    void searchMembers_searchMatchesPartialTerms() throws Exception {
        String payload = createSearchPayload("Jo", List.of(), null, null, 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].firstName").value("John"));

        payload = createSearchPayload("example.com", List.of(), null, null, 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].email").value(matchesPattern(".*@example\\.com")));

        payload = createSearchPayload("teststrasse", List.of(), null, null, 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].address.street").value(matchesPattern(".*Teststrasse.*")));
    }

    @Test
    void searchMembers_withNoStringReturnsAllMembers() throws Exception {
        String payload = createSearchPayload("", List.of(), null, null, 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(totalElements));
    }

    @Test
    void searchMembers_withNoMatchReturnsEmpty() throws Exception {
        String payload = createSearchPayload(
                "neverinhellwouldanyonesearchastringthislongandcomplicated", List.of(), null, null, 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void searchMembers_withInvalidBirthDateReturnsInternalServerError() throws Exception {
        String payload = "{\"birthDateFrom\": \"invalid-date\", \"birthDateTo\": \"2000-01-01\" }";
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isInternalServerError());

        payload = "{\"birthDateFrom\": \"2000-01-01\", \"birthDateTo\": \"invalid-date\" }";
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isInternalServerError());

        // Flipped year in birthDateFrom
        payload = "{\"birthDateFrom\": \"01-01-2000\", \"birthDateTo\": \"2000-01-01\" }";
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isInternalServerError());
    }

    @Test
    void searchMembers_withBirthdateFromFiltersCorrectly() throws Exception {
        // Should list Members born after 01.01.1990 --> Basic Member (22.07.2020) and Full Member (15.05.1990))
        List<String> expectedIDs = List.of(FULL_MEMBER_ID.toString(), BASIC_MEMBER_ID.toString());

        String payload = createSearchPayload("", List.of(), LocalDate.of(1990, 1, 1), null, 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].id").value(in(expectedIDs)))
                .andExpect(jsonPath("$.content[1].id").value(in(expectedIDs)));
    }

    @Test
    void searchMembers_withBirthdateToFiltersCorrectly() throws Exception {
        // Should list Members born before 01.01.1990 --> Guardian Member (03.01.1983)
        List<String> expectedIDs = List.of(FULL_GUARDIAN_ID.toString());

        String payload = createSearchPayload("", List.of(), null, LocalDate.of(1990, 1, 1), 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(in(expectedIDs)));
    }

    @Test
    void searchMembers_withBirthdateFiltersCorrectly() throws Exception {
        // Should list Members born between 01.01.1980 and 01.01.2000--> Guardian Member (03.01.1983) and Full Member
        // (15.05.1990))
        List<String> expectedIDs = List.of(FULL_GUARDIAN_ID.toString(), FULL_MEMBER_ID.toString());

        String payload = createSearchPayload("", List.of(), LocalDate.of(1980, 1, 1), LocalDate.of(2000, 1, 1), 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].id").value(in(expectedIDs)))
                .andExpect(jsonPath("$.content[1].id").value(in(expectedIDs)));
    }

    @Test
    void searchMembers_returnsErrorOnInvalidPageValues() throws Exception {
        String payload = createSearchPayload("John", List.of(), null, null, -1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isBadRequest());

        payload = createSearchPayload("John", List.of(), null, null, 1, -10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isBadRequest());

        payload = createSearchPayload("John", List.of(), null, null, 0, -10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isBadRequest());

        payload = createSearchPayload("John", List.of(), null, null, 1, 0);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchMembers_searchMatchesFullTerm() throws Exception {
        String payload = createSearchPayload("John Doe", List.of(), null, null, 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].firstName").value("John"))
                .andExpect(jsonPath("$.content[0].lastName").value("Doe"));

        payload = createSearchPayload("Doe John", List.of(), null, null, 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].firstName").value("John"))
                .andExpect(jsonPath("$.content[0].lastName").value("Doe"));
    }

    @Test
    void searchMembers_emptySearchreturnsMembersOfGroup() throws Exception {
        String payload = createSearchPayload("", List.of("TST"), null, null, 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(totalGroupMembers));
    }

    @Test
    void searchMembers_worksWithSearchAndGroup() throws Exception {
        String payload = createSearchPayload("basic", List.of("TST"), null, null, 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].email").value("john.basic@example.com"));
    }

    @Test
    void searchMembers_onlySearchesWithinGroup() throws Exception {
        // Assumes that Guardian Member isn't in Test Group
        String payload = createSearchPayload("Guardian Member", List.of("TST"), null, null, 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void searchMembers_onlySearchesWithinGroup_Trainer() throws Exception {
        // Assumes that Guardian Member isn't in Trainer Group
        String payload = createSearchPayload("Guardian Member", List.of("TRG"), null, null, 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        // Should find Full Member John Doe in ETG2
        payload = createSearchPayload("John Doe", List.of("ETG2"), null, null, 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(FULL_MEMBER_ID.toString()));
    }

    @Test
    void searchMembers_filtersMultipleGroups() throws Exception {
        // Assumes that Guardian Member isn't in Test Group AND Trainer Group
        String payload = createSearchPayload("", List.of("TST", "TRG"), null, null, 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.content[*].id").value(not(hasItem(FULL_GUARDIAN_ID.toString()))));
    }

    @Test
    void searchMembers_filtersMultipleGroups_Trainer() throws Exception {
        // Trainer should see all members of Trainer Group
        String[] expectedIDs = {
            PATCH_TARGET_MEMBER_ID.toString(), TRAINER_MEMBER_ID.toString(), BASIC_MEMBER_ID.toString()
        };

        String payload = createSearchPayload("", List.of("TRG"), null, null, 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(TRAINER_MEMBER_ID, Role.TRAINER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(expectedIDs.length))
                .andExpect(jsonPath("$.content[*].id").value(containsInAnyOrder(expectedIDs)));

        // Trainer should see all members of Trainer Group but not from Test Group because they are not in that group
        // They should not see the Full Member because he is only in Test Group
        payload = createSearchPayload("", List.of("TRG", "TST"), null, null, 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(TRAINER_MEMBER_ID, Role.TRAINER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(expectedIDs.length))
                .andExpect(jsonPath("$.content[*].id").value(containsInAnyOrder(expectedIDs)))
                .andExpect(jsonPath("$.content[*].id").value(not(hasItem(FULL_MEMBER_ID.toString()))));
    }

    @Test
    void searchMembers_searchWorksWithinMultipleGroups() throws Exception {
        // Alex Trainer is only in Trainer Group but not in Test Group, so searching for him with both groups should
        // still find him
        String payload = createSearchPayload("Alex Trainer", List.of("TST", "TRG"), null, null, 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(TRAINER_MEMBER_ID.toString()));
    }

    @Test
    void searchMembers_multipleFiltersWorkWithinMultipleGroups() throws Exception {
        // The birthdate should limit the search to Full Member John Doe
        LocalDate birthDate = LocalDate.of(1990, 5, 15);
        String payload = createSearchPayload("John", List.of("TST", "TRG"), birthDate, birthDate, 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(FULL_MEMBER_ID.toString()));
    }

    private static String createSearchPayload(
            String searchString,
            List<String> groups,
            LocalDate birthDateFrom,
            LocalDate birthDateTo,
            int page,
            int size) {
        StringBuilder sb = new StringBuilder();
        sb.append('{');
        sb.append("\"searchString\": \"").append(searchString).append('\"').append(',');
        sb.append("\"groups\": ").append(toJsonArray(groups)).append(',');
        if (birthDateFrom != null) {
            sb.append("\"birthDateFrom\": \"")
                    .append(birthDateFrom)
                    .append('\"')
                    .append(',');
        }
        if (birthDateTo != null) {
            sb.append("\"birthDateTo\": \"").append(birthDateTo).append('\"').append(',');
        }
        sb.append("\"page\": \"").append(page).append('\"').append(',');
        sb.append("\"size\": \"").append(size).append('\"');
        sb.append('}');
        return sb.toString();
    }

    private static String toJsonArray(List<String> list) {
        ObjectMapper mapper = new ObjectMapper();
        try {
            return mapper.writeValueAsString(list);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    @Transactional
    void importMembersCsv_returnsBadRequest_whenNoFileUploaded() throws Exception {
        mockMvc.perform(multipart("/members/import")
                        .param("separator", ",")
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @Transactional
    void importMembersCsv_importsValidCsv_andReturnsCreatedCount_whenInputValid() throws Exception {
        String csv = String.join(
                "\n",
                "vorname,nachname,ahv,lizenznummer,geburtsdatum,email,telefon,strasse,land,stadt,"
                        + "postleitzahl,eintrittsdatum,geschlecht",
                "ImportOne,User,756.9217.0769.85,LIC-IMPORT-001,1990-01-01,import.one@example.com,"
                        + "+41 79 000 00 01,Strasse 1,CHE,Zürich,8000,2024-01-01,male",
                "ImportTwo,User,756.9217.0769.85,LIC-IMPORT-002,1991-02-02,import.two@example.com,"
                        + "+41 79 000 00 02,Strasse 2,CHE,Bern,3000,2024-01-02,female",
                "");

        MockMultipartFile file =
                new MockMultipartFile("file", "members.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/members/import")
                        .file(file)
                        .param("separator", ",")
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(2))
                .andExpect(jsonPath("$.errors").isArray())
                .andExpect(jsonPath("$.errors.length()").value(0));
    }

    @Test
    @Transactional
    void importMembersCsv_returnsErrors_whenRequiredFieldsMissingOrDuplicate() throws Exception {
        // missing email on line 2 -> will trigger No email and duplicate of row 3 and 4
        String csv = String.join(
                "\n",
                "vorname,nachname,ahv,lizenznummer,geburtsdatum,email,telefon,strasse,land,stadt,"
                        + "postleitzahl,eintrittsdatum,geschlecht",
                "NoEmail,User,756.3333.3333.33,LIC-MISSING-001,1992-03-03,,+41 79 000 00 03,"
                        + "Strasse 3,CHE,Lausanne,1000,2024-01-03,male",
                "Dup,User,756.9217.0769.85,LIC-DUP-001,1993-04-04,dup@example.com,+41 79 000 00 04,"
                        + "Strasse 4,CHE,Locarno,6600,2024-01-04,female",
                "Dup,User,756.9217.0769.85,LIC-DUP-001,1993-04-04,dup@example.com,+41 79 000 00 04,"
                        + "Strasse 4,CHE,Locarno,6600,2024-01-04,female",
                "");

        MockMultipartFile file =
                new MockMultipartFile("file", "members_invalid.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/members/import")
                        .file(file)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(0))
                .andExpect(jsonPath("$.errors").isArray())
                .andExpect(jsonPath("$.errors.length()").value(2))
                .andExpect(jsonPath("$.errors[0].message").value("No email in line 2"));
    }

    @Test
    @Transactional
    void importMembersCsv_returnsErrors_whenDuplicate() throws Exception {
        // duplicate of row 2 and 3
        String csv = String.join(
                "\n",
                "vorname,nachname,ahv,lizenznummer,geburtsdatum,email,telefon,strasse,land,stadt,"
                        + "postleitzahl,eintrittsdatum,geschlecht",
                "Dup,User,756.9217.0769.85,LIC-DUP-002,1993-04-04,dup@example.com,+41 79 000 00 04,"
                        + "Strasse 4,CHE,Locarno,6600,2024-01-04,female",
                "Dup,User,756.9217.0769.85,LIC-DUP-002,1993-04-04,dup@example.com,+41 79 000 00 04,"
                        + "Strasse 4,CHE,Locarno,6600,2024-01-04,female",
                "");

        MockMultipartFile file =
                new MockMultipartFile("file", "members_invalid.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/members/import")
                        .file(file)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(0))
                .andExpect(jsonPath("$.errors").isArray())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].message").value("Duplikat in Datei"));
    }

    @Test
    @Transactional
    void importMembersCsv_returnsError_whenAhvWrongFormat() throws Exception {
        String csv = String.join(
                "\n",
                "vorname,nachname,ahv,lizenznummer,geburtsdatum,email,telefon,strasse,land,stadt,"
                        + "postleitzahl,eintrittsdatum,geschlecht",
                "WrongAhv,User,123.4567.8901.23,LIC-WRONG-001,1992-03-03,wrong.ahv@example.com,"
                        + "+41 79 000 00 05,Strasse 5,CHE,Lausanne,1000,2024-01-05,male",
                "");

        MockMultipartFile file = new MockMultipartFile(
                "file", "members_wrong_ahv.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/members/import")
                        .file(file)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void exportMembersCsv_returnsCsvAndHeaders() throws Exception {
        String payload = createSearchPayload("", List.of(), null, null, 1, 10);

        mockMvc.perform(post("/members/export")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", matchesPattern(".*members\\.csv.*")))
                .andExpect(content().contentType("text/csv; charset=UTF-8"))
                .andExpect(content()
                        .string(containsString("vorname,nachname,ahv,lizenznummer,geburtsdatum,email,"
                                + "telefon,strasse,land,stadt,postleitzahl,"
                                + "eintrittsdatum,geschlecht,nationalitaet,kommentar")));
    }

    @Test
    void exportMembersCsv_forTrainer_hidesLicenseNumber() throws Exception {
        String payload = createSearchPayload("", List.of(), null, null, 1, 10);

        mockMvc.perform(post("/members/export")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(TRAINER_MEMBER_ID, Role.TRAINER)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", matchesPattern(".*members\\.csv.*")))
                .andExpect(content().contentType("text/csv; charset=UTF-8"))
                .andExpect(content().string(containsString("vorname,nachname,geburtsdatum,email,telefon,geschlecht")))
                .andExpect(content().string(not(containsString("ahv"))))
                .andExpect(content().string(not(containsString("lizenznummer"))));
    }

    @Test
    void exportMembersCsv_noLineBreaks() throws Exception {
        // Ensure that the exported CSV does not contain any unrendered linebreaks
        String payload = createSearchPayload("", List.of("TST", "TRG"), null, null, 1, 20);
        mockMvc.perform(post("/members/export")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(TRAINER_MEMBER_ID, Role.TRAINER)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\n")))
                .andExpect(content().string(not(containsString("\\n"))));

        mockMvc.perform(post("/members/export")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\n")))
                .andExpect(content().string(not(containsString("\\n"))));
    }

    @Test
    void exportMembersCsv_returnsBadRequest_whenPageOrSizeInvalid() throws Exception {
        String payload;

        payload = createSearchPayload("", List.of(), null, null, 0, 10);
        mockMvc.perform(post("/members/export")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isBadRequest());

        payload = createSearchPayload("", List.of(), null, null, -1, 10);
        mockMvc.perform(post("/members/export")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isBadRequest());

        payload = createSearchPayload("", List.of(), null, null, 1, 0);
        mockMvc.perform(post("/members/export")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isBadRequest());

        payload = createSearchPayload("", List.of(), null, null, 1, -5);
        mockMvc.perform(post("/members/export")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void exportMembersCsv_returnsBadRequest_whenPayloadNotJson() throws Exception {
        mockMvc.perform(post("/members/export")
                        .content("not JSON")
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @Transactional
    void updateMemberRole_forbidden_whenNotAdmin() throws Exception {
        String payload = "{\"role\":\"ADMIN\"}";
        mockMvc.perform(post("/members/{id}/role", BASIC_MEMBER_ID)
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(TRAINER_MEMBER_ID, Role.TRAINER)))
                .andExpect(status().isForbidden());
    }

    @Test
    @Transactional
    void updateMemberRole_forbidden_whenWrongIdn() throws Exception {
        String payload = "{\"role\":\"ADMIN\"}";
        mockMvc.perform(post("/members/{id}/role", "11111111-1111-1111-1111-111111111112")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.TRAINER)))
                .andExpect(status().isForbidden());
    }

    @Test
    @Transactional
    void updateMemberRole_changesRole_whenAdminAndDifferentRole() throws Exception {
        Member member = new Member("Test", "Member", "temporary@test.com");
        memberRepository.save(member);
        UserAccount userAccount =
                userAccountRepository.findByEmail("temporary@test.com").get();
        userAccount.setRole(Role.TRAINER);
        userAccountRepository.save(userAccount);

        String payload = "{\"role\":\"ADMIN\"}";
        mockMvc.perform(post("/members/{id}/role", member.getId())
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isNoContent());
        assertEquals(Role.ADMIN, userAccount.getRole());
    }

    @Test
    @Transactional
    void updateMemberRole_noChange_whenAdminAndSameRole() throws Exception {
        Member member = new Member("Test", "Member", "temporary@test.com");
        memberRepository.save(member);
        UserAccount userAccount =
                userAccountRepository.findByEmail("temporary@test.com").get();
        userAccount.setRole(Role.TRAINER);
        userAccountRepository.save(userAccount);

        String payload = "{\"role\":\"TRAINER\"}";
        mockMvc.perform(post("/members/{id}/role", member.getId())
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isBadRequest());
        assertEquals(Role.TRAINER, userAccount.getRole());
    }

    @Test
    @Transactional
    void createMember_returnsConflict_whenEmailAlreadyExists() throws Exception {
        mockMvc.perform(post("/members")
                        .content(CREATE_PAYLOAD)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/members")
                        .content(CREATE_PAYLOAD)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isConflict());
    }

    @Test
    @Transactional
    void memberListContainsRole() throws Exception {
        Member member = new Member("Role", "Member", "role.member@example.com");
        memberRepository.saveAndFlush(member);

        UserAccount userAccount =
                userAccountRepository.findByEmail("role.member@example.com").orElseThrow();
        userAccount.setRole(Role.TRAINER);
        userAccountRepository.saveAndFlush(userAccount);

        mockMvc.perform(get("/members")
                        .param("size", String.valueOf(totalElements + 1))
                        .with(testAuthHelper.authenticatedJwt(FULL_MEMBER_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.email == 'role.member@example.com')].role")
                        .value(hasItem("trainer")));
    }

    @Test
    void createMember_forbidden_whenNotAdmin() throws Exception {
        mockMvc.perform(post("/members")
                        .content(CREATE_PAYLOAD)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(TRAINER_MEMBER_ID, Role.TRAINER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/members")
                        .content(CREATE_PAYLOAD)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.MEMBER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/members")
                        .content(CREATE_PAYLOAD)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.NONE)))
                .andExpect(status().isForbidden());
    }

    @Test
    void getMember_forbidden_whenNotAdmin() throws Exception {
        mockMvc.perform(get("/members/{id}", BASIC_MEMBER_ID)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.TRAINER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/members/{id}", BASIC_MEMBER_ID)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.TRAINER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/members/{id}", BASIC_MEMBER_ID)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.NONE)))
                .andExpect(status().isForbidden());
    }

    @Test
    void listMembers_forbidden_whenMemberRole() throws Exception {
        mockMvc.perform(get("/members").with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.MEMBER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/members").with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.NONE)))
                .andExpect(status().isForbidden());
    }

    @Test
    void deleteMember_forbidden_whenNotAdmin() throws Exception {
        mockMvc.perform(delete("/members/{id}", BASIC_MEMBER_ID)
                        .with(testAuthHelper.authenticatedJwt(TRAINER_MEMBER_ID, Role.TRAINER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/members/{id}", BASIC_MEMBER_ID)
                        .with(testAuthHelper.authenticatedJwt(TRAINER_MEMBER_ID, Role.TRAINER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/members/{id}", BASIC_MEMBER_ID)
                        .with(testAuthHelper.authenticatedJwt(TRAINER_MEMBER_ID, Role.NONE)))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateMember_forbidden_whenNotAdmin() throws Exception {
        mockMvc.perform(patch("/members/{id}", PATCH_TARGET_MEMBER_ID)
                        .content(PATCH_PAYLOAD)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.TRAINER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/members/{id}", PATCH_TARGET_MEMBER_ID)
                        .content(PATCH_PAYLOAD)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.MEMBER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/members/{id}", PATCH_TARGET_MEMBER_ID)
                        .content(PATCH_PAYLOAD)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.NONE)))
                .andExpect(status().isForbidden());
    }

    @Test
    void searchMembers_forbidden_whenMemberRole() throws Exception {
        String payload = createSearchPayload("", List.of(), null, null, 1, 10);
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.MEMBER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/members/search")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.NONE)))
                .andExpect(status().isForbidden());
    }

    @Test
    void importMembersCsv_forbidden_whenNotAdmin() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "members.csv", "text/csv", "vorname,nachname\nA,B".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/members/import")
                        .file(file)
                        .param("separator", ",")
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.TRAINER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(multipart("/members/import")
                        .file(file)
                        .param("separator", ",")
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.MEMBER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(multipart("/members/import")
                        .file(file)
                        .param("separator", ",")
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.NONE)))
                .andExpect(status().isForbidden());
    }

    @Test
    void exportMembersCsv_forbidden_whenMemberRole() throws Exception {
        String payload = createSearchPayload("", List.of(), null, null, 1, 10);
        mockMvc.perform(post("/members/export")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.MEMBER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/members/export")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(BASIC_MEMBER_ID, Role.NONE)))
                .andExpect(status().isForbidden());
    }
}
