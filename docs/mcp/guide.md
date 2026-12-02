# MCP Server Guide

The Feature Management Platform includes a **Model Context Protocol (MCP)** server that exposes your feature toggles and environments as tools for AI assistants (Claude Desktop, Cursor, IDE MCP clients, etc.).

## Overview

- **Protocol**: Streamable HTTP (SSE is deprecated in Spring AI 2.x)
- **Endpoint**: `http://localhost:8080/mcp`
- **Server Name**: Featurix
- **Server Version**: 1.0.0

The MCP server runs inside the same Spring Boot WebFlux application. No separate service is required.

---
ing.ai.mcp.server.name` | MCP server identity advertised to clients | `Featurix` |
| `spring.ai.mcp.server.version` | MCP server version advertised to clients | `1.0.0` |
| `spring.ai.mcp.server.protocol` | Transport protocol: `STREAMABLE` (recommended), `STATELESS`, or `SSE` (deprecated) | `STREAMABLE` |
| `spring.ai.mcp.server.streamable-http.mcp-endpoint` | The single MCP endpoint path | `/mcp` |

> **Note**: `SSE` is deprecated since Spring AI 2.0.0 and marked for removal. Use `STREAMABLE` for new implementations.

---


## Available MCP Tools

The server exposes **14 tools** across two adapter classes:

### Feature Tools (`FeatureMcpAdapter`)

| Tool Name | Description | Parameters |
|-----------|-------------|------------|
| `create_feature` | Create a new feature toggle and return its UUID | `FeatureCreateRequest` (name, description, configuration, owners, enabled, workspaceId, workflowId) |
| `get_all_features` | List all feature toggles with pagination and sorting | `page`, `size`, `sort` (optional) |
| `get_all_feature_strategies` | Retrieve all available feature toggle strategies | None |
| `get_feature_by_id` | Retrieve a single feature by UUID | `id` (UUID), `environmentId` (optional UUID) |
| `add_owner_to_feature` | Assign an owner to a feature | `featureId` (UUID), `owner` (String) |
| `remove_owner_from_feature` | Remove an owner from a feature | `featureId` (UUID), `owner` (String) |
| `propagate_feature` | Propagate a feature to the next environment in its workflow | `featureId` (UUID) |
| `get_propagation_history` | Retrieve propagation/audit history for a feature | `featureId` (UUID) |

### Environment Tools (`EnvironmentMcpAdapter`)

| Tool Name | Description | Parameters |
|-----------|-------------|------------|
| `create_environment` | Create a new feature-toggle environment and return its UUID | `EnvironmentRequest` (name, description, owners) |
| `get_environment_by_id` | Retrieve a single environment by UUID | `id` (UUID) |
| `get_features_by_environment_id` | List features for an environment with pagination | `id` (UUID), `page`, `size` |
| `get_all_environments` | List all environments with pagination and sorting | `page`, `size`, `sort` (optional) |
| `add_owner_to_environment` | Assign an owner to an environment | `envId` (UUID), `owner` (String) |
| `remove_owner_from_environment` | Remove an owner from an environment | `envId` (UUID), `owner` (String) |

> **Note**: `update` and `delete` operations are intentionally excluded from MCP exposure for safety.

---

## How to Test

### Option 1: MCP Inspector (Recommended)

The [MCP Inspector](https://github.com/modelcontextprotocol/inspector) is a standalone UI for testing MCP servers.

```bash
npx @modelcontextprotocol/inspector
```

Then configure:
- **Transport**: Streamable HTTP
- **URL**: `http://localhost:8080/mcp`

Click **Connect**, then **List tools** to see all 14 available tools. You can invoke any tool directly from the UI.

### Option 2: Claude Desktop

Add to your Claude Desktop config (`claude_desktop_config.json`):

```json
{
  "mcpServers": {
    "featurix": {
      "command": "npx",
      "args": ["-y", "@modelcontextprotocol/mcp-remote", "http://localhost:8080/mcp"]
    }
  }
}
```

Or use the Streamable HTTP URL directly if your client supports it natively.

### Option 3: Cursor / Other IDE MCP Clients

Add the server URL `http://localhost:8080/mcp` with Streamable HTTP transport in your IDE's MCP settings.

---

## Architecture

The MCP layer follows the existing server architecture:

```
MCP Client (Claude/Cursor/Inspector)
        ↓
   Streamable HTTP
        ↓
   http://localhost:8080/mcp
        ↓
   Spring AI MCP Auto-configuration
        ↓
   FeatureMcpAdapter (@Component)
   EnvironmentMcpAdapter (@Component)
        ↓
   FeatureServiceInterface / EnvironmentServiceInterface
        ↓
   Existing Business Logic & Repositories
```

Key design decisions:
- **Adapter pattern**: MCP adapters are thin `@Component` classes that delegate to existing business services. They contain no business logic themselves.
- **No REST controllers**: MCP tools are not exposed through REST controllers. Spring AI auto-configures the `/mcp` endpoint.
- **Reactive return types**: All MCP methods return `Mono<T>` or `Flux<T>` consistent with the rest of the reactive codebase.
- **No `ResponseEntity`**: MCP has no concept of HTTP status codes; adapters return plain domain types (`Mono<UUID>`, `Mono<Void>`, `Flux<T>`, etc.).

---

## Running the Server

```bash
cd server
mvn spring-boot:run
```

The MCP endpoint will be available at `http://localhost:8080/mcp` once the application starts.

---

## Security

MCP tool registration should be treated as an exposure decision. The `/mcp` endpoint is unauthenticated by default. Place a security boundary (Spring Security, reverse proxy, or network policy) in front of it if deployed beyond localhost.

See [Spring AI MCP Security](https://docs.spring.io/spring-ai/reference/api/mcp/mcp-server-boot-starter-docs.html#securing-the-mcp-server) for details.

---

## Related Documentation

- [Architecture Overview](../architecture/overview.md)
- [API Reference](../api/overview.md)
- [Java SDK Guide](../sdk/java/usage.md)
