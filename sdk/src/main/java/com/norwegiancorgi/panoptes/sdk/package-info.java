/**
 * Public SDK for building Panoptes agents.
 *
 * <p>An agent implements {@link com.norwegiancorgi.panoptes.sdk.Agent} and is
 * packaged as a JAR that the platform loads on demand. The contract is strictly
 * JSON-in / JSON-out: agents receive a {@link com.fasterxml.jackson.databind.JsonNode}
 * input and return a {@link com.fasterxml.jackson.databind.JsonNode} output, both
 * validated against JSON Schemas declared in the agent's registration config.
 *
 * <p>Runtime metadata (agent name, configured parameters, logger) is exposed via
 * {@link com.norwegiancorgi.panoptes.sdk.AgentContext}, which the platform passes
 * to each invocation.
 */
package com.norwegiancorgi.panoptes.sdk;
