# MCP OAuth - How to Call Books Tool

This guide explains how to call the `getBooks` tool from the MCP server with OAuth authentication using the MCP protocol.

## Architecture

```
┌─────────────┐      ┌──────────────────┐      ┌─────────────┐
│             │      │                  │      │             │
│  MCP Client │─────▶│  Auth Server     │      │  MCP Server │
│  (port 8081)│      │  (port 9000)     │      │  (port 8080)│
│             │◀─────│                  │      │             │
└─────────────┘      └──────────────────┘      └─────────────┘
       │                                              ▲
       │                                              │
       └──────────── Authenticated SSE ───────────────┘
              (Bearer Token + MCP Protocol)
```

## Components

### 1. Auth Server (port 9000)
- Issues JWT tokens for authenticated users
- Endpoint: `POST http://localhost:9000/token?username=mcpuser`

### 2. MCP Server (port 8080)
- Configured as OAuth2 Resource Server
- Validates JWT tokens from Auth Server
- Exposes tools via @Tool annotation and MCP protocol
- Endpoint: `GET http://localhost:8080/sse` (MCP SSE endpoint)
- Key File:
  - `BookTools.java` - Contains @Tool annotation for getBooks

### 3. MCP Client (port 8081)
- Obtains token from Auth Server
- Connects to MCP Server via SSE with Bearer token
- Discovers available tools via MCP protocol

## How to Run

### Step 1: Start Auth Server
```bash
cd D:\Dev\github\mcp-oauth\auth-server
./gradlew bootRun
```

The auth server will start on port 9000.

### Step 2: Start MCP Server
```bash
cd D:\Dev\github\mcp-oauth\mcp-server
./gradlew bootRun
```

The MCP server will start on port 8080 and will validate tokens issued by the auth server.

### Step 3: Run MCP Client
```bash
cd D:\Dev\github\mcp-oauth\mcp-client
./gradlew bootRun
```

The client will:
1. Request a token from the auth server
2. Connect to the MCP Server via SSE with Bearer token
3. Discover available tools via MCP protocol
4. Display tool information

## Expected Output

```
--- MCP Client Started ---
Requesting token from Auth Server...
Token obtained: eyJhbGciOiJIUzI1NiJ9...

Connecting to MCP Server via SSE...
Establishing SSE connection to MCP server...
  Received MCP event: {"jsonrpc":"2.0",...
  (SSE connection established and tools discovered via MCP protocol)
✓ Successfully connected to MCP Server!

Tools registered via @Tool annotation:
  - getBooks: Get the list of available books in the library

✓ Authentication and MCP protocol established successfully!

Note: The getBooks tool is now available via MCP protocol.
To call it, use an MCP client that integrates with Spring AI's
SyncMcpToolCallbackProvider or ChatClient.

--- MCP Client Finished ---
```

## Manual Testing with cURL

### 1. Get Token
```bash
curl -X POST "http://localhost:9000/token?username=mcpuser"
```

Response:
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9..."
}
```

### 2. Connect to MCP Server SSE Endpoint
```bash
curl -X GET "http://localhost:8080/sse" \
  -H "Authorization: Bearer YOUR_TOKEN_HERE"
```

The response will be a streaming SSE connection that provides MCP protocol messages for tool discovery and execution.

## Code Structure

### MCP Server

**BookTools.java** - Defines tools with @Tool annotation
```java
@Component
public class BookTools {
    @Tool(description = "Get the list of available books in the library")
    public List<String> getBooks() {
        return List.of(
            "The Great Gatsby",
            "1984",
            "To Kill a Mockingbird",
            "Pride and Prejudice",
            "The Catcher in the Rye"
        );
    }
}
```

The `@Tool` annotation automatically:
- Registers the method as an MCP tool
- Makes it discoverable via the MCP SSE protocol
- Includes the description for tool documentation
- Enables Spring AI integration

**SecurityConfig.java** - Configures OAuth2 Resource Server
```java
@Configuration
public class SecurityConfig {
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(authorize -> authorize
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> {}));
        return http.build();
    }
}
```

### MCP Client

**ClientRunner.java** - Implements OAuth flow and MCP connection
```java
@Component
public class ClientRunner implements CommandLineRunner {
    @Override
    public void run(String... args) {
        // 1. Get token from auth server
        Map<String, String> tokenResponse = authClient.post()
            .uri("http://localhost:9000/token?username=mcpuser")
            .retrieve()
            .bodyToMono(Map.class)
            .block();
        
        String token = tokenResponse.get("token");
        
        // 2. Connect to MCP server via SSE with Bearer token
        WebClient authenticatedWebClient = webClientBuilder
            .baseUrl("http://localhost:8080")
            .defaultHeader("Authorization", "Bearer " + token)
            .build();
        
        authenticatedWebClient.get()
            .uri("/sse")
            .retrieve()
            .bodyToMono(String.class)
            .block();
    }
}
```

## MCP Protocol Details

When you connect to the `/sse` endpoint with a valid Bearer token, the server:

1. **Authenticates** the request using the Bearer token
2. **Discovers** all @Tool annotated methods in components
3. **Sends** tool definitions via MCP protocol (SSE)
4. **Listens** for tool invocation requests from clients
5. **Executes** requested tools with provided arguments
6. **Returns** results via MCP protocol

## Using Tools with Spring AI ChatClient

To actually invoke tools (not just discover them), integrate with Spring AI's ChatClient:

```java
@Bean
public ChatClient chatClient(ChatModel chatModel, SyncMcpToolCallbackProvider toolProvider) {
    return ChatClient.builder(chatModel)
        .defaultToolCallbacks(toolProvider.getToolCallbacks())
        .build();
}

// Then ask the AI to use the tool:
String response = chatClient.prompt()
    .user("What books are available in the library?")
    .call()
    .content();
```

The ChatClient will automatically invoke the getBooks tool when appropriate.

## Troubleshooting

### 401 Unauthorized Error
- Ensure auth server is running on port 9000
- Verify the token is valid and not expired
- Check MCP server's `application.properties` for correct issuer URI

### 403 Forbidden Error
- Ensure Bearer token is included in the Authorization header
- Verify the token was issued by the correct auth server

### 404 Not Found Error
- Verify the MCP server is running on port 8080
- Ensure the /sse endpoint is accessible
- Check that BookTools is in a component-scanned package

### Connection Refused
- Make sure all servers are started in the correct order:
  1. Auth Server (9000)
  2. MCP Server (8080)
  3. MCP Client (8081)

### No Tools Discovered
- Verify BookTools.java has @Component annotation
- Ensure @Tool annotation is present on the getBooks() method
- Check that Spring is scanning the correct packages

## Adding More Tools

To add more tools to the MCP server:

1. Add method to `BookTools.java` (or create new tool class)
```java
@Tool(description = "Search for books by author")
public List<String> searchByAuthor(@ToolParam(description = "The author name") String author) {
    // Implementation
}
```

2. Tools are automatically available via MCP protocol - no additional REST controllers needed!

3. Update client or ChatClient to invoke the new tool

## Benefits of @Tool Annotation

✅ **Automatic MCP Registration**: Tools are automatically exposed via MCP protocol
✅ **No REST Controllers Needed**: MCP protocol handles tool exposure
✅ **Spring AI Integration**: Seamlessly integrates with ChatClient and AI models
✅ **OAuth Protection**: All tool invocations require valid Bearer token
✅ **Clean Architecture**: Tool logic separated from HTTP concerns
✅ **Type Safety**: Method signatures are preserved and validated

## Notes

- The `@Tool` annotation is the recommended way to expose tools in Spring AI MCP servers
- Tokens are short-lived for security (default: 1 hour)
- The MCP protocol handles all tool discovery and invocation via the SSE endpoint
- No need for separate REST controllers for tool exposure
- Spring AI's ChatClient can seamlessly invoke these tools for AI-powered applications

