package pl.durski.monitor;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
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
class AlertIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer database = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Test
    void measurementOpensAndResolvesAlert() throws Exception {
        String admin = login("admin@example.com", "admin-password");
        String created = create("/api/v1/machines", admin, """
                {"name":"alert-server","hostname":"alert-server.local"}
                """);
        Number machineId = JsonPath.read(created, "$.machine.id");
        String apiKey = JsonPath.read(created, "$.apiKey");
        create("/api/v1/alert-rules", admin, """
                {"machineId":%d,"metricType":"CPU","operator":"GREATER_THAN","threshold":80,"enabled":true}
                """.formatted(machineId.longValue()));

        send(apiKey, 95);
        send(apiKey, 97);
        String open = mockMvc.perform(get("/api/v1/alerts")
                        .param("status", "OPEN")
                        .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].value").value(95.0))
                .andReturn().getResponse().getContentAsString();
        Number alertId = JsonPath.read(open, "$[0].id");

        acknowledge(admin, alertId, 200);
        acknowledge(admin, alertId, 409);
        send(apiKey, 10);
        mockMvc.perform(get("/api/v1/alerts")
                        .param("status", "RESOLVED")
                        .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void streamRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/stream")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/stream")
                        .header(HttpHeaders.AUTHORIZATION, login("admin@example.com", "admin-password")))
                .andExpect(request().asyncStarted());
    }

    private String create(String path, String token, String body) throws Exception {
        return mockMvc.perform(post(path)
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
    }

    private void send(String apiKey, int value) throws Exception {
        mockMvc.perform(post("/api/v1/measurements")
                        .header("X-Api-Key", apiKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"samples\":[{\"metricType\":\"CPU\",\"value\":%d}]}".formatted(value)))
                .andExpect(status().isCreated());
    }

    private void acknowledge(String token, Number alertId, int expectedStatus) throws Exception {
        mockMvc.perform(patch("/api/v1/alerts/{id}", alertId)
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"ACKNOWLEDGED"}
                                """))
                .andExpect(status().is(expectedStatus));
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
