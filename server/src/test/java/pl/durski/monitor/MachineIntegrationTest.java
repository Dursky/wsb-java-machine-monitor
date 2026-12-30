package pl.durski.monitor;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(properties = {"app.admin.email=admin@example.com", "app.admin.password=admin-password"})
@AutoConfigureMockMvc
@Testcontainers
class MachineIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer database = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Test
    void managesMachineAndAcceptsMeasurements() throws Exception {
        String admin = login("admin@example.com", "admin-password");
        String machine = """
                {"name":"server-1","hostname":"server-1.local"}
                """;
        String samples = """
                {"samples":[{"metricType":"CPU","value":42.5}]}
                """;

        String created = mockMvc.perform(post("/api/v1/machines")
                        .header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(machine))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(created, "$.machine.id");
        String apiKey = JsonPath.read(created, "$.apiKey");

        mockMvc.perform(post("/api/v1/measurements")
                        .header("X-Api-Key", apiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(samples))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/measurements")
                        .header("X-Api-Key", "wrong-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(samples))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/machines").header("X-Api-Key", apiKey))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/machines/{id}/measurements", id)
                        .param("metric", "CPU")
                        .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].value").value(42.5));
        mockMvc.perform(delete("/api/v1/machines/{id}", id).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/machines/{id}", id).header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isNotFound());
    }

    @Test
    void deniesMachineCreationToViewer() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials("viewer@example.com", "viewer-password")))
                .andExpect(status().isCreated());
        String viewer = login("viewer@example.com", "viewer-password");

        mockMvc.perform(post("/api/v1/machines")
                        .header(HttpHeaders.AUTHORIZATION, viewer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"server-2","hostname":"server-2.local"}
                                """))
                .andExpect(status().isForbidden());
    }

    private String login(String email, String password) throws Exception {
        String response = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(response, "$.accessToken");
        return "Bearer " + token;
    }

    private String credentials(String email, String password) {
        return "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password);
    }
}
