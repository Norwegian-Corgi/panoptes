package com.norwegiancorgi.panoptes.agents;

import com.norwegiancorgi.panoptes.agents.builtin.HelloAgent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AgentTypesController.class)
@AutoConfigureMockMvc(addFilters = false)
@WithMockUser("root")
class AgentTypesControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AgentTypeRegistry registry;

    @Test
    void list_returnsAllAgentTypes() throws Exception {
        AgentTypeDefinition def = new AgentTypeDefinition(
                "hello", "Hello", "Returns a greeting",
                HelloAgent.class, null, null, null);
        when(registry.list()).thenReturn(List.of(def));

        mockMvc.perform(get("/api/agent-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value("hello"))
                .andExpect(jsonPath("$[0].displayName").value("Hello"))
                .andExpect(jsonPath("$[0].description").value("Returns a greeting"));
    }

    @Test
    void list_returnsEmptyArray_whenNoTypesRegistered() throws Exception {
        when(registry.list()).thenReturn(List.of());

        mockMvc.perform(get("/api/agent-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void list_returnsMultipleTypes() throws Exception {
        when(registry.list()).thenReturn(List.of(
                new AgentTypeDefinition("hello", "Hello", "Greeting", HelloAgent.class, null, null, null),
                new AgentTypeDefinition("http-get", "HTTP GET", "Makes a GET request", HelloAgent.class, null, null, null)
        ));

        mockMvc.perform(get("/api/agent-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value("hello"))
                .andExpect(jsonPath("$[1].id").value("http-get"));
    }
}
