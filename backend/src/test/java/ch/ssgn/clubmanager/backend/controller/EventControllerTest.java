package ch.ssgn.clubmanager.backend.controller;

import static ch.ssgn.clubmanager.backend.security.TestAuthHelper.TRAINER_MEMBER_ID;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.ssgn.clubmanager.backend.entity.Role;
import ch.ssgn.clubmanager.backend.security.TestAuthHelper;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * End-to-end tests for event endpoints.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EventControllerTest {
    /**
     * UUIDs used in test data. See docs/testing/event-test-data.md for further details.
     */
    private static final UUID EVENT_ID = UUID.fromString("e1111111-1111-1111-1111-111111111111");

    private static final UUID MEMBER_USER_ACCOUNT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID ADMIN_USER_ACCOUNT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID TRAINER_USER_ACCOUNT_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID OTHER_USER_ACCOUNT_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID TEST_GROUP_ID = UUID.fromString("50000001-0000-0000-0000-000000000001");
    private static final UUID EVENT_GROUP_ID = UUID.fromString("50000002-0000-0000-0000-000000000002");
    private static final UUID EVENT_GROUP_2_ID = UUID.fromString("50000003-0000-0000-0000-000000000003");
    private static final UUID EVENT_GROUP_3_ID = UUID.fromString("50000006-0000-0000-0000-000000000006");

    private static final String CREATE_EVENT =
            """
        {
            "name": "Annual Training",
            "description": "Intensive training session for all members",
            "date": "%s",
            "startTime": "09:00",
            "endTime": "17:00",
            "assemblyTime": "09:30",
            "registrationDeadline": "%s",
            "type": "TRAINING",
            "organiserId": "11111111-1111-1111-1111-111111111111",
            "invitedMemberIds": [],
            "invitedGroupIds": ["50000001-0000-0000-0000-000000000001"],
            "material": "Equipment list",
            "misc": "Important notes",
            "location": {
                "name": "Main Stadium",
                "street": "Test address",
                "postcode": "12345",
                "city": "Test City",
                "country": "Test Country"
            }
        }
        """.formatted(LocalDate.now().plusDays(30), LocalDate.now().plusDays(29));

    private static final String CREATE_EVENT_WITH_INVITED_MEMBERS =
            """
        {
          "name": "Team Meeting",
          "description": "Quarterly team sync-up",
          "date": "%s",
          "startTime": "14:00",
          "endTime": "16:00",
          "type": "MEETING",
          "organiserId": "11111111-1111-1111-1111-111111111111",
          "invitedMemberIds": ["22222222-2222-2222-2222-222222222222"],
          "invitedGroupIds": [],
          "location": {
            "name": "Main Stadium",
            "street": "Test address",
            "postcode": "12345",
            "city": "Test City",
            "country": "Test Country"
          }
        }
        """.formatted(LocalDate.now().plusDays(30));

    private static final String CREATE_EVENT_WITH_INVITED_GROUP =
            """
        {
          "name": "Group Competition",
          "description": "Annual group competition event",
          "date": "%s",
          "startTime": "10:00",
          "endTime": "18:00",
          "assemblyTime": "09:30",
          "type": "COMPETITION",
          "registrationDeadline": "%s",
          "organiserId": "11111111-1111-1111-1111-111111111111",
          "invitedGroupIds": ["50000001-0000-0000-0000-000000000001"],
          "material": "Equipment list",
          "misc": "Important notes",
          "location": {
            "name": "Main Stadium",
            "street": "Test address",
            "postcode": "12345",
            "city": "Test City",
            "country": "Test Country"
          }
        }
        """.formatted(LocalDate.now().plusDays(30), LocalDate.now().plusDays(29));

    private static final String CREATE_EVENT_PAST_DEADLINE =
            """
    {
      "name": "Deadline Test Event",
      "description": "Event for testing registration deadline",
      "date": "%s",
      "startTime": "09:00",
      "endTime": "10:00",
      "registrationDeadline": "2026-04-01",
      "type": "TRAINING",
      "organiserId": "11111111-1111-1111-1111-111111111111",
      "invitedMemberIds": ["11111111-1111-1111-1111-111111111111"],
      "invitedGroupIds": [],
      "location": {
        "name": "Main Stadium",
        "street": "Test address",
        "postcode": "12345",
        "city": "Test City",
        "country": "Test Country"
      }
    }
    """.formatted(LocalDate.now().plusDays(30));

    private static final String UPDATE_EVENT =
            """
        {
          "name": "Updated Training Tuesday",
          "description": "Updated weekly training",
          "date": "%s",
          "startTime": "17:15",
          "endTime": "19:00",
          "assemblyTime": "16:45",
          "registrationDeadline": "%s",
          "type": "MEETING",
          "organiserId": "33333333-3333-3333-3333-333333333333",
          "invitedMemberIds": [],
          "invitedGroupIds": ["50000001-0000-0000-0000-000000000001"],
          "material": "Updated equipment list",
          "misc": "Updated notes",
          "location": {
            "name": "Updated Arena",
            "street": "Updated Street",
            "postcode": "8048",
            "city": "Zurich",
            "country": "CH"
          }
        }
        """.formatted(LocalDate.now().plusDays(30), LocalDate.now().plusDays(29));

    private static final String UPDATE_EVENT_WITH_INVALID_GROUP =
            """
        {
          "name": "Updated Training Tuesday",
          "description": "Updated weekly training",
          "date": "%s",
          "startTime": "17:15",
          "endTime": "19:00",
          "assemblyTime": "16:45",
          "registrationDeadline": "%s",
          "type": "MEETING",
          "organiserId": "33333333-3333-3333-3333-333333333333",
          "invitedMemberIds": [],
          "invitedGroupIds": ["ffffffff-ffff-ffff-ffff-ffffffffffff"],
          "material": "Updated equipment list",
          "misc": "Updated notes",
          "location": {
            "name": "Updated Arena",
            "street": "Updated Street",
            "postcode": "8048",
            "city": "Zurich",
            "country": "CH"
          }
        }
        """.formatted(LocalDate.now().plusDays(30), LocalDate.now().plusDays(29));

    private static final String UPDATE_EVENT_WITH_INVALID_MEMBER =
            """
        {
          "name": "Updated Training Tuesday",
          "description": "Updated weekly training",
          "date": "%s",
          "startTime": "17:15",
          "endTime": "19:00",
          "assemblyTime": "16:45",
          "registrationDeadline": "%s",
          "type": "MEETING",
          "organiserId": "33333333-3333-3333-3333-333333333333",
          "invitedMemberIds": ["ffffffff-ffff-ffff-ffff-ffffffffffff"],
          "invitedGroupIds": [],
          "material": "Updated equipment list",
          "misc": "Updated notes",
          "location": {
            "name": "Updated Arena",
            "street": "Updated Street",
            "postcode": "8048",
            "city": "Zurich",
            "country": "CH"
          }
        }
        """.formatted(LocalDate.now().plusDays(30), LocalDate.now().plusDays(29));

    private int totalEvents;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TestAuthHelper testAuthHelper;

    @BeforeEach
    void setUp() {
        totalEvents = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM events", Integer.class);
    }

    @Test
    void getEvent_returnsBaseDetailsForMemberRole() throws Exception {
        mockMvc.perform(get("/events/{id}", EVENT_ID)
                        .with(testAuthHelper.authenticatedJwt(MEMBER_USER_ACCOUNT_ID, Role.MEMBER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(EVENT_ID.toString()))
                .andExpect(jsonPath("$.name").value("Training Tuesday"))
                .andExpect(jsonPath("$.description").value("Weekly training session"))
                .andExpect(jsonPath("$.date").value("2099-05-10"))
                .andExpect(jsonPath("$.startTime").value("16:30"))
                .andExpect(jsonPath("$.endTime").value("18:00"))
                .andExpect(jsonPath("$.location.name").value("Sporthalle Mitte"))
                .andExpect(jsonPath("$.myParticipation").value("accepted"))
                .andExpect(jsonPath("$.invitedGroups[0].id").value(EVENT_GROUP_ID.toString()))
                .andExpect(jsonPath("$.statistics").isEmpty())
                .andExpect(jsonPath("$.participants").isEmpty());
    }

    @Test
    void getEvent_returnsAdminFieldsForAdminRole() throws Exception {
        mockMvc.perform(get("/events/{id}", EVENT_ID)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.myParticipation").value("declined"))
                .andExpect(jsonPath("$.statistics.accepted").value(1))
                .andExpect(jsonPath("$.statistics.declined").value(1))
                .andExpect(jsonPath("$.statistics.open").value(0))
                .andExpect(jsonPath("$.statistics.totalInvited").value(2))
                .andExpect(jsonPath("$.participants.length()").value(2))
                .andExpect(jsonPath("$.participants[?(@.memberId=='11111111-1111-1111-1111-111111111111')].status")
                        .value(hasItem("accepted")))
                .andExpect(jsonPath("$.participants[?(@.memberId=='22222222-2222-2222-2222-222222222222')].status")
                        .value(hasItem("declined")));
    }

    @Test
    void getEventStatistics_returnsStatisticsForAdminRole() throws Exception {
        mockMvc.perform(get("/events/{id}/statistics", EVENT_ID)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accepted").value(1))
                .andExpect(jsonPath("$.declined").value(1))
                .andExpect(jsonPath("$.open").value(0))
                .andExpect(jsonPath("$.totalInvited").value(2));
    }

    @Test
    void getEventStatistics_returnsStatisticsForOrganiserTrainer() throws Exception {
        mockMvc.perform(get("/events/{id}/statistics", EVENT_ID)
                        .with(testAuthHelper.authenticatedJwt(TRAINER_USER_ACCOUNT_ID, Role.TRAINER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accepted").value(1))
                .andExpect(jsonPath("$.declined").value(1))
                .andExpect(jsonPath("$.open").value(0))
                .andExpect(jsonPath("$.totalInvited").value(2));
    }

    @Test
    void getEvent_returnsUnauthorizedWhenNoJwtIsPresent() throws Exception {
        mockMvc.perform(get("/events/{id}", EVENT_ID)).andExpect(status().isUnauthorized());
    }

    @Test
    void getEventStatistics_returnsUnauthorizedWhenNoJwtIsPresent() throws Exception {
        mockMvc.perform(get("/events/{id}/statistics", EVENT_ID)).andExpect(status().isUnauthorized());
    }

    @Test
    void getEvent_returnsForbiddenWhenRoleIsNotAllowed() throws Exception {
        mockMvc.perform(get("/events/{id}", EVENT_ID)
                        .with(testAuthHelper.authenticatedJwt(MEMBER_USER_ACCOUNT_ID, Role.NONE)))
                .andExpect(status().isForbidden());
    }

    @Test
    void getEventStatistics_returnsForbiddenWhenMemberIsNotEventOrganiser() throws Exception {
        mockMvc.perform(get("/events/{id}/statistics", EVENT_ID)
                        .with(testAuthHelper.authenticatedJwt(MEMBER_USER_ACCOUNT_ID, Role.MEMBER)))
                .andExpect(status().isForbidden());
    }

    @Test
    void getEventStatistics_returnsForbiddenWhenTrainerIsNotEventOrganiser() throws Exception {
        mockMvc.perform(get("/events/{id}/statistics", EVENT_ID)
                        .with(testAuthHelper.authenticatedJwt(OTHER_USER_ACCOUNT_ID, Role.TRAINER)))
                .andExpect(status().isForbidden());
    }

    @Test
    void getEvent_returnsNotFoundWhenEventDoesNotExist() throws Exception {
        mockMvc.perform(get("/events/{id}", UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"))
                        .with(testAuthHelper.authenticatedJwt(MEMBER_USER_ACCOUNT_ID, Role.MEMBER)))
                .andExpect(status().isNotFound());
    }

    @Test
    void getEvent_returnsNotFound_whenEventDoesNotExist() throws Exception {
        mockMvc.perform(get("/events/{id}", UUID.randomUUID())
                        .with(testAuthHelper.authenticatedJwt(MEMBER_USER_ACCOUNT_ID, Role.MEMBER)))
                .andExpect(status().isNotFound());
    }

    @Test
    void getEventStatistics_returnsNotFoundWhenEventDoesNotExist() throws Exception {
        mockMvc.perform(get("/events/{id}/statistics", UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"))
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void deleteEvent_deletesEvent_whenRequesterIsAdmin() throws Exception {
        mockMvc.perform(delete("/events/{id}", EVENT_ID)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/events/{id}", EVENT_ID)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void deleteEvent_deletesEvent_whenRequesterIsOrganiser() throws Exception {
        mockMvc.perform(delete("/events/{id}", EVENT_ID)
                        .with(testAuthHelper.authenticatedJwt(TRAINER_USER_ACCOUNT_ID, Role.TRAINER)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/events/{id}", EVENT_ID)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void deleteEvent_returnsForbidden_whenRequesterRoleIsNotAllowed() throws Exception {
        mockMvc.perform(delete("/events/{id}", EVENT_ID)
                        .with(testAuthHelper.authenticatedJwt(OTHER_USER_ACCOUNT_ID, Role.NONE)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/events/{id}", EVENT_ID)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk());
    }

    @Test
    void createEvent_returnsCreatedWithIdWhenInputValid() throws Exception {
        mockMvc.perform(post("/events")
                        .content(CREATE_EVENT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(notNullValue()))
                .andExpect(jsonPath("$.name").value("Annual Training"));
    }

    @Test
    @Transactional
    void createEvent_persistsAllFieldsWhenComplete() throws Exception {
        String responseBody = mockMvc.perform(post("/events")
                        .content(CREATE_EVENT_WITH_INVITED_GROUP)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String createdEventId =
                new ObjectMapper().readTree(responseBody).get("id").asText();

        mockMvc.perform(get("/events/{id}", createdEventId)
                        .with(testAuthHelper.authenticatedJwt(MEMBER_USER_ACCOUNT_ID, Role.MEMBER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(createdEventId))
                .andExpect(jsonPath("$.name").value("Group Competition"))
                .andExpect(jsonPath("$.type").value("COMPETITION"))
                .andExpect(jsonPath("$.description").value("Annual group competition event"))
                .andExpect(jsonPath("$.date").value(LocalDate.now().plusDays(30).toString()))
                .andExpect(jsonPath("$.startTime").value("10:00"))
                .andExpect(jsonPath("$.endTime").value("18:00"))
                .andExpect(jsonPath("$.assemblyTime").value("09:30"))
                .andExpect(jsonPath("$.registrationDeadline")
                        .value(LocalDate.now().plusDays(29).toString()))
                .andExpect(jsonPath("$.material").value("Equipment list"))
                .andExpect(jsonPath("$.misc").value("Important notes"))
                .andExpect(jsonPath("$.invitedGroups[0].id").value(TEST_GROUP_ID.toString()));
    }

    @Test
    @Transactional
    void createEvent_persistsInvitedMembersWhenProvided() throws Exception {
        String responseBody = mockMvc.perform(post("/events")
                        .content(CREATE_EVENT_WITH_INVITED_MEMBERS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.name").value("Team Meeting"))
                .andExpect(jsonPath("$.statistics.totalInvited").value(1))
                .andExpect(jsonPath("$.statistics.open").value(1))
                .andExpect(jsonPath("$.statistics.accepted").value(0))
                .andExpect(jsonPath("$.statistics.declined").value(0))
                .andReturn()
                .getResponse()
                .getContentAsString();

        String createdEventId =
                new ObjectMapper().readTree(responseBody).get("id").asText();

        mockMvc.perform(get("/events/{id}", createdEventId)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(createdEventId))
                .andExpect(jsonPath("$.name").value("Team Meeting"))
                .andExpect(jsonPath("$.statistics.totalInvited").value(1))
                .andExpect(jsonPath("$.statistics.open").value(1))
                .andExpect(jsonPath("$.statistics.accepted").value(0))
                .andExpect(jsonPath("$.statistics.declined").value(0))
                .andExpect(jsonPath("$.participants[0].memberId").value("22222222-2222-2222-2222-222222222222"))
                .andExpect(jsonPath("$.participants[0].status").value("open"));
    }

    @Test
    @Transactional
    void createEvent_persistsInvitedGroupsWhenProvided() throws Exception {
        String responseBody = mockMvc.perform(post("/events")
                        .content(CREATE_EVENT_WITH_INVITED_GROUP)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String createdEventId =
                new ObjectMapper().readTree(responseBody).get("id").asText();

        mockMvc.perform(get("/events/{id}", createdEventId)
                        .with(testAuthHelper.authenticatedJwt(MEMBER_USER_ACCOUNT_ID, Role.MEMBER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(createdEventId))
                .andExpect(jsonPath("$.invitedGroups").isArray())
                .andExpect(jsonPath("$.invitedGroups.length()").value(1))
                .andExpect(jsonPath("$.invitedGroups[0].id").value(TEST_GROUP_ID.toString()));
    }

    @Test
    @Transactional
    void updateEvent_returnsUpdatedEventAndPersistsChanges_forAdmin() throws Exception {
        // The PATCH response should already reflect the updated fields.
        mockMvc.perform(patch("/events/{id}", EVENT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_EVENT)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(EVENT_ID.toString()))
                .andExpect(jsonPath("$.name").value("Updated Training Tuesday"))
                .andExpect(jsonPath("$.location.name").value("Updated Arena"));

        // Loading the event again via the public API verifies persistence without hard-coded SQL assertions.
        mockMvc.perform(get("/events/{id}", EVENT_ID)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Training Tuesday"))
                .andExpect(jsonPath("$.description").value("Updated weekly training"))
                .andExpect(jsonPath("$.date").value(LocalDate.now().plusDays(30).toString()))
                .andExpect(jsonPath("$.startTime").value("17:15"))
                .andExpect(jsonPath("$.endTime").value("19:00"))
                .andExpect(jsonPath("$.assemblyTime").value("16:45"))
                .andExpect(jsonPath("$.type").value("MEETING"))
                .andExpect(jsonPath("$.registrationDeadline")
                        .value(LocalDate.now().plusDays(29).toString()))
                .andExpect(jsonPath("$.material").value("Updated equipment list"))
                .andExpect(jsonPath("$.misc").value("Updated notes"))
                .andExpect(jsonPath("$.location.name").value("Updated Arena"))
                .andExpect(jsonPath("$.invitedGroups.length()").value(1))
                .andExpect(jsonPath("$.invitedGroups[0].id").value(TEST_GROUP_ID.toString()))
                .andExpect(jsonPath("$.statistics.accepted").value(1))
                .andExpect(jsonPath("$.statistics.declined").value(1))
                .andExpect(jsonPath("$.statistics.open").value(0))
                .andExpect(jsonPath("$.statistics.totalInvited").value(2));
    }

    @Test
    @Transactional
    void updateEvent_returnsOk_whenAuthenticatedUserIsOrganiser() throws Exception {
        mockMvc.perform(patch("/events/{id}", EVENT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_EVENT)
                        .with(testAuthHelper.authenticatedJwt(TRAINER_USER_ACCOUNT_ID, Role.TRAINER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Training Tuesday"));
    }

    @Test
    void updateEvent_returnsForbidden_whenRequesterIsNotEventOrganiser() throws Exception {
        mockMvc.perform(patch("/events/{id}", EVENT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_EVENT)
                        .with(testAuthHelper.authenticatedJwt(MEMBER_USER_ACCOUNT_ID, Role.MEMBER)))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateEvent_returnsNotFound_whenEventDoesNotExist() throws Exception {
        mockMvc.perform(patch("/events/{id}", UUID.fromString("ffffffff-ffff-ffff-ffff-ffffffffffff"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_EVENT)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateEvent_returnsNotFound_whenInvitedGroupDoesNotExist() throws Exception {
        mockMvc.perform(patch("/events/{id}", EVENT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_EVENT_WITH_INVALID_GROUP)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateEvent_returnsNotFound_whenInvitedMemberDoesNotExist() throws Exception {
        mockMvc.perform(patch("/events/{id}", EVENT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_EVENT_WITH_INVALID_MEMBER)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @MethodSource("invalidCreateEventPayloads")
    @Transactional
    void createEvent_returnsBadRequestWhenInvalidPayload(String payload) throws Exception {
        mockMvc.perform(post("/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isBadRequest());
    }

    private static Stream<Arguments> invalidCreateEventPayloads() {
        return Stream.of(
                arguments("""
                {
                  "description": "Missing required fields"
                }
                """),
                arguments("""
                        {
                          "date": "%s",
                          "startTime": "09:00",
                          "organiserId": "11111111-1111-1111-1111-111111111111",
                          "location": {
                                "name": "Main Stadium",
                                "street": "Test address",
                                "postcode": "12345",
                                "city": "Test City",
                                "country": "Test Country"
                            }
                        }
                """.formatted(LocalDate.now().plusDays(30))),
                arguments("""
                        {
                          "name": "Test Event",
                          "startTime": "09:00",
                          "organiserId": "11111111-1111-1111-1111-111111111111",
                          "location": {
                                "name": "Main Stadium",
                                "street": "Test address",
                                "postcode": "12345",
                                "city": "Test City",
                                "country": "Test Country"
                            }
                        }
                """),
                arguments("""
                        {
                          "name": "Test Event",
                          "date": "%s",
                          "organiserId": "11111111-1111-1111-1111-111111111111",
                          "location": {
                                "name": "Main Stadium",
                                "street": "Test address",
                                "postcode": "12345",
                                "city": "Test City",
                                "country": "Test Country"
                            }
                        }
                """.formatted(LocalDate.now().plusDays(30))),
                arguments("""
                                {
                                  "name": "Past Event",
                                  "date": "2025-05-15",
                                  "startTime": "09:00",
                                  "location": {
                                        "name": "Main Stadium",
                                        "street": "Test address",
                                        "postcode": "12345",
                                        "city": "Test City",
                                        "country": "Test Country"
                                    }
                                }
                """),
                arguments("""
                                {
                                  "name": "",
                                  "date": "%s",
                                  "startTime": "09:00",
                                  "location": {
                                        "name": "Main Stadium",
                                        "street": "Test address",
                                        "postcode": "12345",
                                        "city": "Test City",
                                        "country": "Test Country"
                                    }
                                }
                """.formatted(LocalDate.now().plusDays(30))),
                arguments("""
                                {
                                  "name": "   ",
                                  "date": "%s",
                                  "startTime": "09:00",
                                  "location": {
                                        "name": "Main Stadium",
                                        "street": "Test address",
                                        "postcode": "12345",
                                        "city": "Test City",
                                        "country": "Test Country"
                                    }
                                }
                """.formatted(LocalDate.now().plusDays(30))),
                arguments("""
                                {
                                  "name": "Invalid start time hours",
                                  "date": "%s",
                                  "startTime": "25:00",
                                  "location": {
                                        "name": "Main Stadium",
                                        "street": "Test address",
                                        "postcode": "12345",
                                        "city": "Test City",
                                        "country": "Test Country"
                                    }
                                }
                """.formatted(LocalDate.now().plusDays(30))),
                arguments("""
                                {
                                  "name": "Invalid start time minutes",
                                  "date": "%s",
                                  "startTime": "09:60",
                                  "location": {
                                        "name": "Main Stadium",
                                        "street": "Test address",
                                        "postcode": "12345",
                                        "city": "Test City",
                                        "country": "Test Country"
                                    }
                                }
                """.formatted(LocalDate.now().plusDays(30))),
                arguments("""
                                {
                                  "name": "End time before start time",
                                  "date": "%s",
                                  "startTime": "09:00",
                                  "endTime": "08:00",
                                  "location": {
                                        "name": "Main Stadium",
                                        "street": "Test address",
                                        "postcode": "12345",
                                        "city": "Test City",
                                        "country": "Test Country"
                                    }
                                }
                """.formatted(LocalDate.now().plusDays(30))),
                arguments("""
                                {
                                  "name": "Location name missing",
                                  "date": "%s",
                                  "startTime": "09:00",
                                  "endTime": "08:00",
                                  "location": {
                                        "street": "Test address",
                                        "postcode": "12345",
                                        "city": "Test City",
                                        "country": "Test Country"
                                    }
                                }
                """.formatted(LocalDate.now().plusDays(30))),
                arguments("""
                                {
                                  "name": "Location street missing",
                                  "date": "%s",
                                  "startTime": "09:00",
                                  "endTime": "08:00",
                                  "location": {
                                        "name": "Main Stadium",
                                        "postcode": "12345",
                                        "city": "Test City",
                                        "country": "Test Country"
                                    }
                                }
                """.formatted(LocalDate.now().plusDays(30))),
                arguments("""
                                {
                                  "name": "Location postcode missing",
                                  "date": "%s",
                                  "startTime": "09:00",
                                  "endTime": "08:00",
                                  "location": {
                                        "name": "Main Stadium",
                                        "street": "Test address",
                                        "city": "Test City",
                                        "country": "Test Country"
                                    }
                                }
                """.formatted(LocalDate.now().plusDays(30))),
                arguments("""
                                {
                                  "name": "Location city missing",
                                  "date": "%s",
                                  "startTime": "09:00",
                                  "endTime": "08:00",
                                  "location": {
                                        "name": "Main Stadium",
                                        "street": "Test address",
                                        "postcode": "12345",
                                        "country": "Test Country"
                                    }
                                }
                """.formatted(LocalDate.now().plusDays(30))),
                arguments("""
                                {
                                  "name": "Location country missing",
                                  "date": "%s",
                                  "startTime": "09:00",
                                  "endTime": "08:00",
                                  "location": {
                                        "name": "Main Stadium",
                                        "street": "Test address",
                                        "postcode": "12345",
                                        "city": "Test City"
                                    }
                                }
                """.formatted(LocalDate.now().plusDays(30))));
    }

    @Test
    @Transactional
    void createEvent_returnsNotFoundWhenOrganizerIdNotFound() throws Exception {
        String payload = """
            {
              "name": "Test Event",
              "date": "%s",
              "startTime": "09:00",
              "organiserId": "99999999-9999-9999-9999-999999999999",
              "location": {
                "name": "Main Stadium",
                "street": "Test address",
                "postcode": "12345",
                "city": "Test City",
                "country": "Test Country"
              }
            }
            """.formatted(LocalDate.now().plusDays(30));

        mockMvc.perform(post("/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isNotFound());
    }

    @Test
    void createEvent_returnsIsNotFound_whenOrganizerIdNotFound() throws Exception {
        String invalidPayload = """
                {
                  "name": "Test Event",
                  "date": "%s",
                  "startTime": "09:00",
                  "organiserId": "99999999-9999-9999-9999-999999999999",
                  "location": {
                "name": "Main Stadium",
                "street": "Test address",
                "postcode": "12345",
                "city": "Test City",
                "country": "Test Country"
            }
                }
            """.formatted(LocalDate.now().plusDays(30));

        mockMvc.perform(post("/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isNotFound());
    }

    @Test
    void createEvent_returnsUnauthorizedWhenNoJwtIsPresent() throws Exception {
        mockMvc.perform(post("/events").content(CREATE_EVENT).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createEvent_returnsForbiddenWhenRoleIsNotAllowed() throws Exception {
        mockMvc.perform(post("/events")
                        .content(CREATE_EVENT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(MEMBER_USER_ACCOUNT_ID, Role.MEMBER)))
                .andExpect(status().isForbidden());
    }

    @Test
    @Transactional
    void listEvents_pagination_returnsCorrectPageSize() throws Exception {
        mockMvc.perform(get("/events")
                        .param("page", "1")
                        .param("size", "10")
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageSize").value(10))
                .andExpect(jsonPath("$.pageNumber").value(1))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));
    }

    @Test
    @Transactional
    void listEvents_pagination_limitSearchResults() throws Exception {
        // Admin can see all events, test that pagination limits results
        mockMvc.perform(get("/events")
                        .param("page", "1")
                        .param("size", "5")
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageSize").value(5))
                .andExpect(jsonPath("$.content.length()").value(5));

        // Request page 2
        mockMvc.perform(get("/events")
                        .param("page", "2")
                        .param("size", "5")
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageSize").value(5))
                .andExpect(jsonPath("$.content.length()").value(5));

        // Request page 3
        mockMvc.perform(get("/events")
                        .param("page", "3")
                        .param("size", "5")
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageSize").value(5))
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    @Transactional
    void listEvents_memberVisibility_showsOnlyInvitedEvents() throws Exception {
        /*
        Member 1111 is invited to events: e1111,e2222,e3333,e4444 and e9999 via group and event eAAAA directly
         */
        List<String> expectedEventIds = List.of(
                "e1111111-1111-1111-1111-111111111111",
                "e2222222-2222-2222-2222-222222222222",
                "e3333333-3333-3333-3333-333333333333",
                "e4444444-4444-4444-4444-444444444444",
                "e9999999-9999-9999-9999-999999999999",
                "eaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");

        String responseBody = mockMvc.perform(
                        get("/events").with(testAuthHelper.authenticatedJwt(MEMBER_USER_ACCOUNT_ID, Role.MEMBER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content.length()").value(expectedEventIds.size()))
                .andReturn()
                .getResponse()
                .getContentAsString();

        List<String> foundEvents =
                new ObjectMapper().readTree(responseBody).get("content").findValuesAsText("id");
        foundEvents.removeIf(id -> !id.startsWith("e"));

        for (String foundEvent : foundEvents) {
            assertTrue(expectedEventIds.contains(foundEvent));
        }
    }

    @Test
    @Transactional
    void listEvents_memberVisibility_hideEventsNotInvited() throws Exception {
        // Member 1111 is not invited to event e5555, so it should not be in the results
        mockMvc.perform(get("/events").with(testAuthHelper.authenticatedJwt(MEMBER_USER_ACCOUNT_ID, Role.MEMBER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content").value(not(hasEntry("id", "e5555555-5555-5555-5555-555555555555"))));
    }

    @Test
    @Transactional
    void listEvents_adminVisibility_seesAllEvents() throws Exception {
        // Admins should see all events regardless of group membership, except past events (currently 1)
        mockMvc.perform(get("/events").with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(totalEvents - 1))
                .andExpect(jsonPath("$.content[*].name").value(not(hasItem("Past Event"))));
    }

    @Test
    @Transactional
    void listEvents_trainerVisibility_seesAllEvents() throws Exception {
        // Trainers should see all events they are invited to or organise, except past events (currently 1)
        // Trainer 3333 organises all but 1 event and is invited to all but 1 event, so should see all but 2 events
        mockMvc.perform(get("/events").with(testAuthHelper.authenticatedJwt(TRAINER_USER_ACCOUNT_ID, Role.TRAINER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(totalEvents - 2))
                .andExpect(jsonPath("$.content[*].name").value(not(hasItem("Past Event"))));
    }

    @Test
    @Transactional
    void listEvents_trainerVisibility_OrganiserOnly() throws Exception {
        // Covers the edge case where a trainer is not invited to an event but organises it.
        // They should still be able to see this event. https://github.zhaw.ch/Zirkusverein/Clubmanager/issues/810
        String payload = """
            {
              "name": "Test Event",
              "date": "%s",
              "startTime": "09:00",
              "organiserId": "%s",
              "location": {
                "name": "Main Stadium",
                "street": "Test address",
                "postcode": "12345",
                "city": "Test City",
                "country": "Test Country"
              }
            }
            """.formatted(LocalDate.now().plusDays(30), TRAINER_MEMBER_ID);

        mockMvc.perform(post("/events")
                        .content(payload)
                        .contentType(MediaType.APPLICATION_JSON)
                        .with(testAuthHelper.authenticatedJwt(Role.TRAINER)))
                .andExpect(status().isCreated());

        // Trainer 555555 is not invited to any events, but organises 1 event. They should only see this event
        mockMvc.perform(get("/events").with(testAuthHelper.authenticatedJwt(TRAINER_MEMBER_ID, Role.TRAINER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Test Event"));
    }

    @Test
    @Transactional
    void listEvents_searchAndPagination_combined() throws Exception {
        // Search with pagination parameters
        mockMvc.perform(get("/events")
                        .param("searchString", "Training")
                        .param("page", "1")
                        .param("size", "10")
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageNumber").value(1))
                .andExpect(jsonPath("$.pageSize").value(10))
                .andExpect(jsonPath("$.content[*].name", hasItems(containsString("Training"))));
    }

    @Test
    @Transactional
    void searchEvents_searchByName_returnsMatchingEvents() throws Exception {
        // Event "Training Tuesday" exists in test data
        String requestBody = """
                 {
                     "searchString": "Training",
                     "page": 1,
                     "size": 20
                 }
                 """;
        mockMvc.perform(post("/events/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", hasItem(containsString("Training"))))
                .andExpect(jsonPath("$.pageNumber").value(1))
                .andExpect(jsonPath("$.pageSize").value(20));
    }

    @Test
    @Transactional
    void searchEvents_searchByName_caseInsensitive() throws Exception {
        // Search with different case
        String requestBody = """
                 {
                     "searchString": "minimum",
                     "page": 1,
                     "size": 20
                 }
                 """;
        mockMvc.perform(post("/events/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].location.name", hasItem(containsString("MINIMUM Flüela"))));
    }

    @Test
    @Transactional
    void searchEvents_searchByName_partialMatch() throws Exception {
        // Partial name match should work
        String requestBody = """
                 {
                     "searchString": "Tues",
                     "page": 1,
                     "size": 20
                 }
                 """;
        mockMvc.perform(post("/events/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", hasItem(containsString("Tuesday"))));
    }

    @Test
    @Transactional
    void searchEvents_searchByName_handlesSpecialChars() throws Exception {
        // The hyphen in "SwissLife-Arena" should not break the search
        String requestBody = """
                 {
                     "searchString": "SwissLife-Arena",
                     "page": 1,
                     "size": 20
                 }
                 """;
        mockMvc.perform(post("/events/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Curling World Championship"))
                .andExpect(jsonPath("$.content[0].location.name").value("SwissLife-Arena"));

        // The & should also work
        String requestBody2 = """
                 {
                     "searchString": "&",
                     "page": 1,
                     "size": 20
                 }
                 """;
        mockMvc.perform(post("/events/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody2)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Kids Training"));
    }

    @Test
    void searchEvents_searchByName_pastEvents() throws Exception {
        // Searching for past events should work
        String requestBody = """
                 {
                     "searchString": "Past Event",
                     "page": 1,
                     "size": 20
                 }
                 """;
        mockMvc.perform(post("/events/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].name", hasItem(containsString("Past Event"))));
    }

    @Test
    @Transactional
    void searchEvents_searchByLocation_returnsMatchingEvents() throws Exception {
        // Event has location "Sporthalle Mitte"
        String requestBody = """
                 {
                     "searchString": "Sporthalle",
                     "page": 1,
                     "size": 20
                 }
                 """;
        mockMvc.perform(post("/events/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].location.name", hasItem(containsString("Sporthalle"))));
    }

    @Test
    @Transactional
    void searchEvents_searchByLocation_caseInsensitive() throws Exception {
        // Location search case insensitive
        String requestBody = """
                 {
                     "searchString": "sporthalle",
                     "page": 1,
                     "size": 20
                 }
                 """;
        mockMvc.perform(post("/events/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].location.name", hasItem(containsString("Sporthalle"))));
    }

    @Test
    @Transactional
    void searchEvents_searchByLocation_partialMatch() throws Exception {
        // Partial location match
        String requestBody = """
                 {
                     "searchString": "Mitte",
                     "page": 1,
                     "size": 20
                 }
                 """;
        mockMvc.perform(post("/events/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].location.name", hasItem(containsString("Mitte"))));
    }

    @Test
    @Transactional
    void searchEvents_searchByType_returnsMatchingEvents() throws Exception {
        // Type match should work
        String requestBody = """
                 {
                     "types": ["TRAINING"],
                     "page": 1,
                     "size": 20
                 }
                 """;
        mockMvc.perform(post("/events/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].type").value(everyItem(is("TRAINING"))));
    }

    @Test
    @Transactional
    void searchEvents_searchByType_returnsMatchingEvents_Trainer() throws Exception {
        // Type match should work for trainers as well
        // This should only match e6666666-6666-6666-6666-666666666666
        String requestBody = """
                 {
                     "types": ["OTHER"],
                     "page": 1,
                     "size": 20
                 }
                 """;
        mockMvc.perform(post("/events/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(TRAINER_USER_ACCOUNT_ID, Role.TRAINER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].type").value("OTHER"))
                .andExpect(jsonPath("$.content[0].id").value("e6666666-6666-6666-6666-666666666666"));

        // Should match nothing, because e2222222-2222-2222-2222-222222222222 it the only meeting
        // and trainer is not invited
        requestBody = """
                 {
                     "types": ["MEETING"],
                     "page": 1,
                     "size": 20
                 }
                 """;
        mockMvc.perform(post("/events/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(TRAINER_USER_ACCOUNT_ID, Role.TRAINER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    @Transactional
    void searchEvents_searchByType_returnsMatchingEvents_multipleTypes() throws Exception {
        // 1 meeting and 5 trainings in the test data ==> 6 matches
        String requestBody = """
            {
                "types": ["TRAINING","MEETING"],
                "page": 1,
                "size": 20
            }
            """;
        mockMvc.perform(post("/events/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(6));
    }

    @Test
    @Transactional
    void searchEvents_searchByGroup_returnsMatchingEvents() throws Exception {
        /*
        Group 1 is invited to events: e1111,e2222,e3333,e4444 and e9999
         */
        List<String> expectedEventIds = List.of(
                "e1111111-1111-1111-1111-111111111111",
                "e2222222-2222-2222-2222-222222222222",
                "e3333333-3333-3333-3333-333333333333",
                "e4444444-4444-4444-4444-444444444444",
                "e9999999-9999-9999-9999-999999999999");

        String requestBody = """
                 {
                     "groupId": "%s"
                 }
                 """.formatted(EVENT_GROUP_ID);

        String responseBody = mockMvc.perform(post("/events/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String content =
                new ObjectMapper().readTree(responseBody).get("content").toString();
        List<String> foundEvents = new ObjectMapper().readTree(content).findValuesAsText("id");
        foundEvents.removeIf(id -> !id.startsWith("e"));

        for (String foundEvent : foundEvents) {
            assertTrue(expectedEventIds.contains(foundEvent));
        }
    }

    @Test
    @Transactional
    void searchEvents_memberWithSearch_onlySeesInvitedAndMatching() throws Exception {
        // Member should see only events they're invited to AND matching the search
        String requestBody = """
                 {
                     "searchString": "Training Tuesday",
                     "page": 1,
                     "size": 20
                 }
                 """;
        mockMvc.perform(post("/events/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(MEMBER_USER_ACCOUNT_ID, Role.MEMBER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));
    }

    @Test
    @Transactional
    void searchEvents_memberWithSearch_seesDirectInvite() throws Exception {
        // Member should see events they are invited to, even if none of their groups are invited
        String requestBody = """
                 {
                     "searchString": "Curling World Championship",
                     "page": 1,
                     "size": 20
                 }
                 """;
        mockMvc.perform(post("/events/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(MEMBER_USER_ACCOUNT_ID, Role.MEMBER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Curling World Championship"));
    }

    @Test
    @Transactional
    void searchEvents_memberWithSearch_doesNotSeeUninvitedEvents() throws Exception {
        // Member should not see existing event if they are not invited
        String requestBody1 = """
                 {
                     "searchString": "Morning Run",
                     "page": 1,
                     "size": 20
                 }
                 """;
        mockMvc.perform(post("/events/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody1)
                        .with(testAuthHelper.authenticatedJwt(MEMBER_USER_ACCOUNT_ID, Role.MEMBER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));

        // Member should not see events filtered by groups they are not part of
        String requestBody2 = """
                  {
                      "groupId": "%s",
                      "page": 1,
                      "size": 20
                  }
                  """.formatted(EVENT_GROUP_3_ID);
        mockMvc.perform(post("/events/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody2)
                        .with(testAuthHelper.authenticatedJwt(MEMBER_USER_ACCOUNT_ID, Role.MEMBER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));

        // Combo of both
        String requestBody3 = """
                 {
                     "searchString": "Morning Run",
                     "groupId": "%s",
                     "page": 1,
                     "size": 20
                 }
                 """.formatted(EVENT_GROUP_2_ID);
        mockMvc.perform(post("/events/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody3)
                        .with(testAuthHelper.authenticatedJwt(MEMBER_USER_ACCOUNT_ID, Role.MEMBER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    @Transactional
    void searchEvents_searchNameAndGroupAndPagination_combined() throws Exception {
        // The only Training Event Group 2 should see is e9999 --> Kids Training
        String requestBody = """
                 {
                     "searchString": "Training",
                     "groupId": "%s",
                     "page": 1,
                     "size": 20
                 }
                 """.formatted(EVENT_GROUP_2_ID);
        mockMvc.perform(post("/events/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Kids Training"));
    }

    @Test
    void listEvents_returnsUnauthorized_whenNoJwtPresent() throws Exception {
        mockMvc.perform(get("/events")).andExpect(status().isUnauthorized());
    }

    @Test
    void listEvents_returnsForbidden_whenRoleNotAllowed() throws Exception {
        mockMvc.perform(get("/events").with(testAuthHelper.authenticatedJwt(MEMBER_USER_ACCOUNT_ID, Role.NONE)))
                .andExpect(status().isForbidden());
    }

    @Test
    @Transactional
    void listEvents_defaultPageSize_is20() throws Exception {
        mockMvc.perform(get("/events").with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageSize").value(20));
    }

    @Test
    @Transactional
    void listEvents_defaultPage_is1() throws Exception {
        mockMvc.perform(get("/events").with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageNumber").value(1));
    }

    @Test
    @Transactional
    void listEvents_responseContainsRequiredFields() throws Exception {
        mockMvc.perform(get("/events").with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.pageNumber").isNotEmpty())
                .andExpect(jsonPath("$.pageSize").isNotEmpty())
                .andExpect(jsonPath("$.totalElements").isNotEmpty())
                .andExpect(jsonPath("$.totalPages").isNotEmpty());
    }

    @Test
    @Transactional
    void searchEvents_emptySearchResult_returnsEmptyContent() throws Exception {
        String requestBody = """
                 {
                     "searchString": "NonExistentEventName123456",
                     "page": 1,
                     "size": 20
                 }
                 """;
        mockMvc.perform(post("/events/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    @Transactional
    void setEventParticipation_acceptsParticipation_whenMemberSetsOwnStatus() throws Exception {
        String requestBody = """
                {
                    "status": "accepted"
                }
                """;

        mockMvc.perform(put("/events/{id}/participants/{memberId}", EVENT_ID, MEMBER_USER_ACCOUNT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(MEMBER_USER_ACCOUNT_ID, Role.MEMBER)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value("accepted"));
    }

    @Test
    @Transactional
    void setEventParticipation_declinesParticipation_whenMemberSetsOwnStatus() throws Exception {
        String requestBody = """
                {
                    "status": "declined"
                }
                """;

        mockMvc.perform(put("/events/{id}/participants/{memberId}", EVENT_ID, MEMBER_USER_ACCOUNT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(MEMBER_USER_ACCOUNT_ID, Role.MEMBER)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value("declined"));
    }

    @Test
    @Transactional
    void setEventParticipation_adminUpdatesOtherMemberStatus() throws Exception {
        String requestBody = """
                {
                    "status": "accepted"
                }
                """;

        mockMvc.perform(put("/events/{id}/participants/{memberId}", EVENT_ID, MEMBER_USER_ACCOUNT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value("accepted"));
    }

    @Test
    @Transactional
    void setEventParticipation_trainerUpdatesOtherMemberStatus() throws Exception {
        String requestBody = """
                {
                    "status": "declined"
                }
                """;

        mockMvc.perform(put("/events/{id}/participants/{memberId}", EVENT_ID, MEMBER_USER_ACCOUNT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(TRAINER_USER_ACCOUNT_ID, Role.TRAINER)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value("declined"));
    }

    @Test
    void setEventParticipation_returnsForbidden_whenMemberTriesUpdateOtherMemberStatus() throws Exception {
        String requestBody = """
                {
                    "status": "accepted"
                }
                """;

        mockMvc.perform(put("/events/{id}/participants/{memberId}", EVENT_ID, ADMIN_USER_ACCOUNT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(MEMBER_USER_ACCOUNT_ID, Role.MEMBER)))
                .andExpect(status().isForbidden());
    }

    @Test
    void setEventParticipation_returnsUnauthorized_whenNoJwtIsPresent() throws Exception {
        String requestBody = """
                {
                    "status": "accepted"
                }
                """;

        mockMvc.perform(put("/events/{id}/participants/{memberId}", EVENT_ID, MEMBER_USER_ACCOUNT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void setEventParticipation_returnsForbidden_whenRoleIsNotAllowed() throws Exception {
        String requestBody = """
                {
                    "status": "accepted"
                }
                """;

        mockMvc.perform(put("/events/{id}/participants/{memberId}", EVENT_ID, MEMBER_USER_ACCOUNT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(MEMBER_USER_ACCOUNT_ID, Role.NONE)))
                .andExpect(status().isForbidden());
    }

    @Test
    void setEventParticipation_returnsNotFound_whenEventDoesNotExist() throws Exception {
        String requestBody = """
                {
                    "status": "accepted"
                }
                """;

        mockMvc.perform(put("/events/{id}/participants/{memberId}", UUID.randomUUID(), MEMBER_USER_ACCOUNT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(MEMBER_USER_ACCOUNT_ID, Role.MEMBER)))
                .andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void setEventParticipation_returnsError_whenTrainerUpdatesAfterDeadline() throws Exception {
        String responseBody = mockMvc.perform(post("/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_EVENT_PAST_DEADLINE)
                        .with(testAuthHelper.authenticatedJwt(ADMIN_USER_ACCOUNT_ID, Role.ADMIN)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String createdEventId =
                new ObjectMapper().readTree(responseBody).get("id").asText();

        mockMvc.perform(put("/events/{id}/participants/{memberId}", createdEventId, MEMBER_USER_ACCOUNT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "status": "accepted"
                            }
                            """)
                        .with(testAuthHelper.authenticatedJwt(MEMBER_USER_ACCOUNT_ID, Role.TRAINER)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @Transactional
    void setEventParticipation_allowsAdminToUpdateAfterDeadline() throws Exception {
        String responseBody = mockMvc.perform(post("/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_EVENT_PAST_DEADLINE)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String createdEventId =
                new ObjectMapper().readTree(responseBody).get("id").asText();

        mockMvc.perform(put("/events/{id}/participants/{memberId}", createdEventId, MEMBER_USER_ACCOUNT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "status": "accepted"
                            }
                            """)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("accepted"));
    }
}
