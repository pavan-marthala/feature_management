package org.feature.management.feature;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.feature.management.models.Feature;
import org.feature.management.models.FeatureCreateRequest;
import org.feature.management.models.FeaturePromotionResponse;
import org.feature.management.models.FeatureResponse;
import org.feature.management.models.FeatureStrategyResponseInner;
import org.feature.management.models.IdType;
import org.feature.management.models.PropagationHistory;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RequiredArgsConstructor
@Slf4j
@Component
public class FeatureMcpAdapter {

    private final FeatureServiceInterface featureService;

    @McpTool(
            name = "create_feature",
            description = "Create a new feature toggle and return its generated UUID"
    )
    public Mono<UUID> createFeature(@McpToolParam(description = "Feature details including name, description, workflow, and configuration") FeatureCreateRequest request) {
        log.debug("Creating feature inside MCP adapter: {}", request);
        return featureService.createFeature(request)
                .doOnSuccess(id -> log.info("Feature created with ID {}", id));
    }

    @McpTool(
            name = "get_all_features",
            description = "List all feature toggles with pagination and optional sorting"
    )
    public Mono<FeatureResponse> getAllFeatures(
            @McpToolParam(description = "Page number (zero-based)") Integer page,
            @McpToolParam(description = "Number of items per page") Integer size,
            @McpToolParam(description = "Sort field and direction (e.g., 'name,asc')", required = false) String sort) {
        log.debug("Getting all features inside MCP adapter");
        return featureService.getAllFeatures(page, size, sort)
                .map(featuresPage -> FeatureResponse.builder()
                        .totalPages(featuresPage.getTotalPages())
                        .totalItems((int) featuresPage.getTotalElements())
                        .page(page)
                        .size(size)
                        .items(featuresPage.getContent())
                        .build());
    }

    @McpTool(
            name = "get_all_feature_strategies",
            description = "Retrieve all available feature toggle strategies"
    )
    public Flux<FeatureStrategyResponseInner> getAllFeatureStrategies() {
        log.debug("Getting all feature strategies inside MCP adapter");
        return featureService.getAllFeatureStrategies();
    }

    @McpTool(
            name = "get_feature_by_id",
            description = "Retrieve a single feature toggle by its unique UUID"
    )
    public Mono<Feature> getFeatureById(
            @McpToolParam(description = "Unique UUID of the feature to retrieve") UUID id,
            @McpToolParam(description = "UUID of the environment the feature belongs to", required = false) UUID environmentId) {
        log.debug("Getting feature inside MCP adapter by id: {}", id);
        return featureService.getById(id.toString(), IdType.ID, environmentId);
    }

    @McpTool(
            name = "add_owner_to_feature",
            description = "Assign an owner to a specific feature toggle"
    )
    public Mono<Void> addOwnerToFeature(
            @McpToolParam(description = "UUID of the feature to add the owner to") UUID featureId,
            @McpToolParam(description = "Name of the owner to assign") String owner) {
        log.debug("Adding owner {} to feature {} inside MCP adapter", owner, featureId);
        return featureService.assignOwnerToFeature(featureId, owner);
    }

    @McpTool(
            name = "remove_owner_from_feature",
            description = "Remove an owner from a specific feature toggle"
    )
    public Mono<Void> removeOwnerFromFeature(
            @McpToolParam(description = "UUID of the feature to remove the owner from") UUID featureId,
            @McpToolParam(description = "Name of the owner to remove") String owner) {
        log.debug("Removing owner {} from feature {} inside MCP adapter", owner, featureId);
        return featureService.removeOwnerFromFeature(featureId, owner);
    }

    @McpTool(
            name = "propagate_feature",
            description = "Propagate a feature toggle to the next environment in its workflow"
    )
    public Mono<FeaturePromotionResponse> propagateFeature(
            @McpToolParam(description = "UUID of the feature to propagate") UUID featureId) {
        log.debug("Propagating feature {} inside MCP adapter", featureId);
        return featureService.propagateFeature(featureId);
    }

    @McpTool(
            name = "get_propagation_history",
            description = "Retrieve the propagation history for a feature toggle"
    )
    public Flux<PropagationHistory> getPropagationHistory(
            @McpToolParam(description = "UUID of the feature whose propagation history to retrieve") UUID featureId) {
        log.debug("Getting propagation history for feature {} inside MCP adapter", featureId);
        return featureService.getPropagationHistory(featureId);
    }
}
