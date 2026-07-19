package com.norwegiancorgi.panoptes.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.norwegiancorgi.panoptes.agent.exception.AgentAlreadyExistsException;
import com.norwegiancorgi.panoptes.agent.exception.AgentExecutionException;
import com.norwegiancorgi.panoptes.agent.exception.AgentNotFoundException;
import com.norwegiancorgi.panoptes.agent.exception.InvalidAgentConfigException;
import com.norwegiancorgi.panoptes.agent.exception.InvalidAgentInputException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AgentRegistryController.class)
@AutoConfigureMockMvc(addFilters = false)
@WithMockUser("root")
class AgentRegistryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper mapper;

    @MockBean
    private AgentRegistryService service;

    @MockBean
    private AgentExecutor executor;

    @Test
    void create_returns201_whenValid() throws Exception {
        AgentConfig saved = fixture("id1", "hello");
        when(service.create(any())).thenReturn(saved);

        mockMvc.perform(post("/api/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestJson("hello")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/api/agents/id1")))
                .andExpect(jsonPath("$.id").value("id1"))
                .andExpect(jsonPath("$.name").value("hello"))
                .andExpect(jsonPath("$.createdBy").value("root"));
    }

    @Test
    void create_returns400_whenNameIsInvalid() throws Exception {
        String body = validRequestJson("Invalid Name With Spaces");

        mockMvc.perform(post("/api/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.name").exists());
    }

    @Test
    void create_returns400_whenBodyMalformed() throws Exception {
        mockMvc.perform(post("/api/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed JSON request body"));
    }

    @Test
    void create_returns409_whenNameAlreadyExists() throws Exception {
        when(service.create(any())).thenThrow(new AgentAlreadyExistsException("hello"));

        mockMvc.perform(post("/api/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestJson("hello")))
                .andExpect(status().isConflict());
    }

    @Test
    void create_returns400_whenServiceReportsInvalidConfig() throws Exception {
        when(service.create(any())).thenThrow(new InvalidAgentConfigException("JAR not found"));

        mockMvc.perform(post("/api/agents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestJson("hello")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("JAR not found"));
    }

    @Test
    void list_returnsAllAgents() throws Exception {
        when(service.findAll()).thenReturn(List.of(fixture("id1", "one"), fixture("id2", "two")));

        mockMvc.perform(get("/api/agents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("one"))
                .andExpect(jsonPath("$[1].name").value("two"));
    }

    @Test
    void getById_returnsAgent() throws Exception {
        when(service.findById("id1")).thenReturn(fixture("id1", "hello"));

        mockMvc.perform(get("/api/agents/id1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("id1"));
    }

    @Test
    void getById_returns404_whenMissing() throws Exception {
        when(service.findById("missing")).thenThrow(new AgentNotFoundException("missing"));

        mockMvc.perform(get("/api/agents/missing"))
                .andExpect(status().isNotFound());
    }

    @Test
    void update_returnsUpdatedAgent() throws Exception {
        when(service.update(eq("id1"), any())).thenReturn(fixture("id1", "hello"));

        mockMvc.perform(put("/api/agents/id1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestJson("hello")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("id1"));
    }

    @Test
    void delete_returns204() throws Exception {
        mockMvc.perform(delete("/api/agents/id1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void delete_returns404_whenMissing() throws Exception {
        doThrow(new AgentNotFoundException("missing")).when(service).delete("missing");

        mockMvc.perform(delete("/api/agents/missing"))
                .andExpect(status().isNotFound());
    }

    @Test
    void trigger_returnsAgentOutput() throws Exception {
        JsonNode output = mapper.readTree("{\"message\":\"hi, world\"}");
        when(executor.execute(eq("id1"), any(), any())).thenReturn(output);

        mockMvc.perform(post("/api/agents/id1/trigger")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"world\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("hi, world"));
    }

    @Test
    void trigger_returns400_whenInputSchemaViolated() throws Exception {
        when(executor.execute(eq("id1"), any(), any())).thenThrow(
                new InvalidAgentInputException("hello", java.util.Set.of()));

        mockMvc.perform(post("/api/agents/id1/trigger")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void trigger_returns500_whenAgentThrows() throws Exception {
        when(executor.execute(eq("id1"), any(), any())).thenThrow(
                new AgentExecutionException("hello", new RuntimeException("boom")));

        mockMvc.perform(post("/api/agents/id1/trigger")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"x\"}"))
                .andExpect(status().isInternalServerError());
    }

    @Test
    void trigger_returns404_whenAgentNotFound() throws Exception {
        when(executor.execute(eq("missing"), any(), any())).thenThrow(
                new AgentNotFoundException("missing"));

        mockMvc.perform(post("/api/agents/missing/trigger")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isNotFound());
    }

    private AgentConfig fixture(String id, String name) {
        return AgentConfig.builder()
                .id(id)
                .name(name)
                .jarFile("hello.jar")
                .className("com.example.TestAgent")
                .createdBy("root")
                .build();
    }

    private String validRequestJson(String name) throws Exception {
        ObjectNode root = mapper.createObjectNode();
        root.put("name", name);
        root.put("description", "test agent");
        root.put("jarFile", "hello.jar");
        root.put("className", "com.example.TestAgent");
        JsonNode schema = mapper.readTree("""
                {"type":"object","properties":{"m":{"type":"string"}}}
                """);
        root.set("inputSchema", schema);
        root.set("outputSchema", schema);
        root.putArray("subscribesTo");
        return mapper.writeValueAsString(root);
    }
}
