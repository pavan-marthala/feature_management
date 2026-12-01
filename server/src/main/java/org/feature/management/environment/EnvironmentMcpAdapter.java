package org.feature.management.environment;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.feature.management.models.Environment;
import org.feature.management.models.EnvironmentRequest;
import org.feature.management.models.EnvironmentResponse;
import org.feature.management.models.FeatureResponse;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RequiredArgsConstructor
@Slf4j
@Component
public class EnvironmentMcpAdapter {

    private final EnvironmentService environmentService;

    @McpTool(
            name = "create_environment",
            description = "Create a new feature-toggle environment and return its generated UUID"
    )
    public Mono<UUID> createEnvironment(@McpToolParam(description = "Environment details including name, description, and owner") EnvironmentRequest env) {
        log.debug("Creating environment inside MCP adapter: {}", env);
        return environmentService.createEnvironment(env)
                .doOnSuccess(uuid -> log.info("Environment {} created with ID {}", env.getName(), uuid));
    }

    @McpTool(
            name = "get_environment_by_id",
            description = "Retrieve a single environment by its unique UUID"
    )
    public Mono<Environment> getEnvironmentById(@McpToolParam(description = "Unique UUID of the environment to retrieve") UUID id) {
        log.debug("Getting environment inside MCP adapter by id: {}", id);
        return environmentService.getById(id);
    }

    @McpTool(
            name = "get_features_by_environment_id",
            description = "List all features belonging to a specific environment with pagination"
    )
    public Mono<FeatureResponse> getFeaturesByEnvironmentId(
            @McpToolParam(description = "UUID of the environment whose features to list") UUID id,
            @McpToolParam(description = "Page number (zero-based)") Integer page,
            @McpToolParam(description = "Number of items per page") Integer size) {
        log.debug("Getting features for environment inside MCP adapter by id: {}", id);
        return environmentService.getFeaturesByEnvironmentId(id, page, size)
                .map(featuresPage -> FeatureResponse.builder()
                        .totalPages(featuresPage.getTotalPages())
                        .totalItems((int) featuresPage.getTotalElements())
                        .page(page)
                        .size(size)
                        .items(featuresPage.getContent())
                        .build());
    }

    @McpTool(
            name = "get_all_environments",
            description = "List all feature-toggle environments with pagination and optional sorting"
    )
    public Mono<EnvironmentResponse> getAllEnvironments(
            @McpToolParam(description = "Page number (zero-based)") Integer page,
            @McpToolParam(description = "Number of items per page") Integer size,
            @McpToolParam(description = "Sort field and direction (e.g., 'name,asc')", required = false) String sort) {
        log.debug("Getting all environments inside MCP adapter");
        return environmentService.getAllEnvironments(page, size, sort)
                .map(environmentsPage -> EnvironmentResponse.builder()
                        .totalPages(environmentsPage.getTotalPages())
                        .totalItems((int) environmentsPage.getTotalElements())
                        .page(page)
                        .size(size)
                        .items(environmentsPage.getContent())
                        .build());
    }

    @McpTool(
            name = "add_owner_to_environment",
            description = "Assign an owner to a specific environment"
    )
    public Mono<Void> addOwnerToEnvironment(
            @McpToolParam(description = "UUID of the environment to add the owner to") UUID envId,
            @McpToolParam(description = "Name of the owner to assign") String owner) {
        log.debug("Adding owner {} to environment {} inside MCP adapter", owner, envId);
        return environmentService.assignOwnerToEnvironment(envId, owner);
    }

    @McpTool(
            name = "remove_owner_from_environment",
            description = "Remove an owner from a specific environment"
    )
    public Mono<Void> removeOwnerFromEnvironment(
            @McpToolParam(description = "UUID of the environment to remove the owner from") UUID envId,
            @McpToolParam(description = "Name of the owner to remove") String owner) {
        log.debug("Removing owner {} from environment {} inside MCP adapter", owner, envId);
        return environmentService.removeOwnerFromEnvironment(envId, owner);
    }

    @McpTool(
            name = "update_environment_by_id",
            description = "Update an existing environment's details by its unique UUID"
    )
    public Mono<Void> updateEnvironment(
            @McpToolParam(description = "UUID of the environment to update") UUID id,
            @McpToolParam(description = "Updated environment details") EnvironmentRequest request) {
        log.debug("Updating environment {} inside MCP adapter", id);
        return environmentService.updateEnvironment(id, request);
    }

    @McpTool(
            name = "delete_environment_by_id",
            description = "Delete an environment by its unique UUID"
    )
    public Mono<Void> deleteEnvironment(@McpToolParam(description = "UUID of the environment to delete") UUID id) {
        log.debug("Deleting environment {} inside MCP adapter", id);
        return environmentService.deleteById(id);
    }
}