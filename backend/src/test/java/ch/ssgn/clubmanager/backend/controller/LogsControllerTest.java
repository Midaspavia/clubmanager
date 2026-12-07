package ch.ssgn.clubmanager.backend.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.ssgn.clubmanager.backend.entity.Role;
import ch.ssgn.clubmanager.backend.security.TestAuthHelper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LogsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestAuthHelper testAuthHelper;

    @Test
    void searchLogs_wrongRole_returnsForbidden() throws Exception {
        String requestBody = """
                 {
                     "page": 1,
                     "size": 20
                 }
                 """;

        mockMvc.perform(post("/logs/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(Role.MEMBER)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/logs/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(Role.TRAINER)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/logs/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(Role.NONE)))
                .andExpect(status().isForbidden());
    }

    @Test
    void searchLogs_returnsOk() throws Exception {
        String requestBody = """
                 {
                     "page": 1,
                     "size": 20
                 }
                 """;
        mockMvc.perform(post("/logs/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").exists());
    }

    @Test
    void searchLogs_withDefaultSize_returnsOk() throws Exception {
        String requestBody = """
                 {
                     "page": 1
                 }
                 """;
        mockMvc.perform(post("/logs/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(20));
    }

    @Test
    void searchLogs_withCustomSize_returnsOk() throws Exception {
        String requestBody = """
                 {
                     "page": 1,
                     "size": 10
                 }
                 """;
        mockMvc.perform(post("/logs/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(10));
    }

    @Test
    void searchLogs_withDefaultPage_returnsOk() throws Exception {
        String requestBody = """
                 {
                     "size": 20
                 }
                 """;
        mockMvc.perform(post("/logs/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageNumber").value(1));
    }

    @Test
    void searchLogs_withCustomPage_returnsOk() throws Exception {
        String requestBody = """
                 {
                     "page": 2,
                     "size": 20
                 }
                 """;
        mockMvc.perform(post("/logs/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pageNumber").value(2));
    }

    @Test
    void searchLogs_withType_returnsOk() throws Exception {
        String requestBodyError = """
                 {
                     "type": "error",
                     "page": 1,
                     "size": 20
                 }
                 """;
        mockMvc.perform(post("/logs/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBodyError)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].type").value("error"))
                .andExpect(jsonPath("$.totalErrors").value(3))
                .andExpect(jsonPath("$.content.size()").value(3));

        String requestBodyInfo = """
                 {
                     "type": "info",
                     "page": 1,
                     "size": 20
                 }
                 """;
        mockMvc.perform(post("/logs/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBodyInfo)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].type").value("info"))
                .andExpect(jsonPath("$.totalInfos").value(12))
                .andExpect(jsonPath("$.content.size()").value(12));

        String requestBodyWarn = """
                 {
                     "type": "warn",
                     "page": 1,
                     "size": 20
                 }
                 """;
        mockMvc.perform(post("/logs/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBodyWarn)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].type").value("warn"))
                .andExpect(jsonPath("$.totalWarnings").value(6))
                .andExpect(jsonPath("$.content.size()").value(6));
    }

    @Test
    void searchLogs_withDateAfter_returnsOk() throws Exception {
        String requestBody = """
                 {
                     "from": "2023-01-01T00:00:00Z",
                     "page": 1,
                     "size": 30
                 }
                 """;
        mockMvc.perform(post("/logs/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.size()").value(25));
    }

    @Test
    void searchLogs_withDateAfter_returnsNoResult() throws Exception {
        String requestBody = """
                 {
                     "from": "2027-01-01T00:00:00Z",
                     "page": 1,
                     "size": 30
                 }
                 """;
        mockMvc.perform(post("/logs/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.size()").value(0));
    }

    @Test
    void searchLogs_withDateBefore_returnsOk() throws Exception {
        String requestBody = """
                 {
                     "to": "2027-01-01T00:00:00Z",
                     "page": 1,
                     "size": 30
                 }
                 """;
        mockMvc.perform(post("/logs/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.size()").value(25));
    }

    @Test
    void searchLogs_withDateBefore_returnsNoResult() throws Exception {
        String requestBody = """
                 {
                     "to": "2020-01-01T00:00:00Z",
                     "page": 1,
                     "size": 30
                 }
                 """;
        mockMvc.perform(post("/logs/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.size()").value(0));
    }

    @Test
    void searchLogs_withDateAfterAndBefore_returnsOk() throws Exception {
        String requestBody = """
                 {
                     "from": "2026-05-08T00:00:00Z",
                     "to": "2026-05-08T08:10:00Z",
                     "page": 1,
                     "size": 30
                 }
                 """;
        mockMvc.perform(post("/logs/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.size()").value(11));
    }

    @Test
    void searchLogs_withSearchString_returnsOk() throws Exception {
        String requestBody = """
                 {
                     "searchString": "john",
                     "page": 1,
                     "size": 30
                 }
                 """;
        mockMvc.perform(post("/logs/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.size()").value(2))
                .andExpect(jsonPath("$.content[0].message").value("User session created for john.doe@example.com"))
                .andExpect(jsonPath("$.content[1].message")
                        .value("Member record updated: John Doe (id: 22222222-2222-2222-2222-222222222222)"));
    }

    @Test
    void searchLogs_withSearchString_returnsNoResult() throws Exception {
        String requestBody = """
                 {
                     "searchString": "neverinhellwouldanyonesearchastringthislongandcomplicated",
                     "page": 1,
                     "size": 30
                 }
                 """;
        mockMvc.perform(post("/logs/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.size()").value(0));
    }

    @Test
    void searchLogs_descOrder() throws Exception {
        String requestBody = """
                 {
                     "page": 1,
                     "size": 30
                 }
                 """;
        mockMvc.perform(post("/logs/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(testAuthHelper.authenticatedJwt(Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].timestamp").value("2026-05-08T08:24:00Z"))
                .andExpect(jsonPath("$.content[1].timestamp").value("2026-05-08T08:23:00Z"))
                .andExpect(jsonPath("$.content[2].timestamp").value("2026-05-08T08:22:00Z"));
    }
}
