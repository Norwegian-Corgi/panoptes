package com.norwegiancorgi.panoptes.agent;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface AgentConfigRepository extends MongoRepository<AgentConfig, String> {
    Optional<AgentConfig> findByName(String name);

    boolean existsByName(String name);

    List<AgentConfig> findBySubscribesToContaining(String eventType);

    List<AgentConfig> findByScheduleNotNull();
}
