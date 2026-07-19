package com.norwegiancorgi.panoptes;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.norwegiancorgi.panoptes.agent.AgentConfig;
import com.norwegiancorgi.panoptes.agent.AgentConfigRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Full-context integration tests backed by Testcontainers-managed Mongo and
 * RabbitMQ. Skipped automatically if Docker is not reachable (including cases
 * where {@code docker} CLI works but Testcontainers' API probe fails, e.g. some
 * Docker Desktop builds).
 */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class PanoptesApplicationTests {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7");

    @Container
    @ServiceConnection
    static RabbitMQContainer rabbit = new RabbitMQContainer("rabbitmq:3.13-management");

    @Autowired
    AgentConfigRepository repository;

    @Autowired
    ObjectMapper mapper;

    @AfterEach
    void cleanUp() {
        repository.deleteAll();
    }

    @Test
    void contextLoads() {
    }

    @Test
    void agentConfigRoundTripsJsonNodeFieldsThroughMongo() throws Exception {
        JsonNode schema = mapper.readTree("""
                {"type":"object","properties":{"m":{"type":"string"}},"required":["m"]}
                """);
        JsonNode params = mapper.readTree("{\"greeting\":\"hi\",\"retries\":3}");

        AgentConfig saved = repository.save(AgentConfig.builder()
                .name("integration-agent")
                .description("integration test")
                .jarFile("dummy.jar")
                .className("com.example.X")
                .parameters(params)
                .inputSchema(schema)
                .outputSchema(schema)
                .subscribesTo(List.of("e.one", "e.two"))
                .createdBy("root")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build());

        AgentConfig loaded = repository.findById(saved.getId()).orElseThrow();

        assertThat(loaded.getName()).isEqualTo("integration-agent");
        assertThat(loaded.getParameters()).isEqualTo(params);
        assertThat(loaded.getInputSchema()).isEqualTo(schema);
        assertThat(loaded.getOutputSchema()).isEqualTo(schema);
        assertThat(loaded.getSubscribesTo()).containsExactly("e.one", "e.two");
    }
}
