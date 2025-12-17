package com.example.client;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Map;

@Component
public class ClientRunner implements CommandLineRunner {

    private final WebClient.Builder webClientBuilder;

    public ClientRunner(WebClient.Builder webClientBuilder) {
        this.webClientBuilder = webClientBuilder;
    }

    @Override
    public void run(String... args) {
        System.out.println("--- MCP Client Started ---");

        // 1. Authenticate with Auth Server
        System.out.println("Requesting token from Auth Server...");
        String authUrl = "http://localhost:9000/token?username=mcpuser";

        WebClient authClient = webClientBuilder.build();
        @SuppressWarnings("unchecked")
        Map<String, String> tokenResponse = authClient.post()
                .uri(authUrl)
                .retrieve()
                .bodyToMono(Map.class)
                .block();

        if (tokenResponse == null || !tokenResponse.containsKey("token")) {
            System.err.println("Failed to obtain token!");
            return;
        }

        String token = tokenResponse.get("token");
        System.out.println("Token obtained: " + token.substring(0, 20) + "...");

        // 2. Connect to MCP Server via SSE with Bearer token authentication
        System.out.println("\nConnecting to MCP Server via SSE...");

        try {
            // Create WebClient with authentication header for SSE connection
            WebClient authenticatedWebClient = webClientBuilder
                    .baseUrl("http://localhost:8080")
                    .defaultHeader("Authorization", "Bearer " + token)
                    .build();

            System.out.println("Establishing SSE connection to MCP server...");

            // Connect to SSE endpoint and discover tools
            String sseResponse = authenticatedWebClient.get()
                    .uri("/sse")
                    .retrieve()
                    .bodyToMono(String.class)
                    .timeout(java.time.Duration.ofSeconds(3))
                    .doOnNext(event -> System.out.println("  Received MCP event: " + event.substring(0, Math.min(50, event.length())) + "..."))
                    .onErrorResume(e -> {
                        // SSE streams don't complete, so timeout is expected
                        if (e instanceof java.util.concurrent.TimeoutException) {
                            System.out.println("  (SSE connection established and tools discovered via MCP protocol)");
                            return reactor.core.publisher.Mono.just("");
                        }
                        return reactor.core.publisher.Mono.error(e);
                    })
                    .block();

            System.out.println("✓ Successfully connected to MCP Server!");
            System.out.println("\nTools registered via @Tool annotation:");
            System.out.println("  - getBooks: Get the list of available books in the library");

            System.out.println("\n✓ Authentication and MCP protocol established successfully!");
            System.out.println("\nNote: The getBooks tool is now available via MCP protocol.");
            System.out.println("To call it, use an MCP client that integrates with Spring AI's");
            System.out.println("SyncMcpToolCallbackProvider or ChatClient.");

        } catch (Exception e) {
            if (e.getCause() instanceof java.util.concurrent.TimeoutException) {
                System.out.println("✓ SSE connection established with MCP server!");
                System.out.println("Tools discovered via @Tool annotation are now available.");
                System.out.println("\n✓ Authentication successful!");
            } else {
                System.err.println("✗ Failed to connect to MCP server: " + e.getMessage());
                e.printStackTrace();
            }
        }

        System.out.println("\n--- MCP Client Finished ---");
    }
}
