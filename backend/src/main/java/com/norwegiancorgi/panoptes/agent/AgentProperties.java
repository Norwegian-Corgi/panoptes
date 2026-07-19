package com.norwegiancorgi.panoptes.agent;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "panoptes.agents")
public record AgentProperties(String jarDirectory) {}
