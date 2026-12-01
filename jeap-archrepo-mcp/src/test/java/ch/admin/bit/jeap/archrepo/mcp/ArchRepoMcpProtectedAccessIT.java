package ch.admin.bit.jeap.archrepo.mcp;

import ch.admin.bit.jeap.archrepo.mcp.tools.ArchRepoMcpIntegrationTools;
import ch.admin.bit.jeap.archrepo.mcp.tools.ArchRepoMcpTools;
import ch.admin.bit.jeap.mcp.test.McpTestClient;
import ch.admin.bit.jeap.mcp.test.McpTestTokens;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.util.TestSocketUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The MCP endpoint with authentication switched on ({@code jeap.mcp.security.anonymous-access=false}), on the
 * running application under a context path. Three filter chains serve it: the basic-auth chain of {@code /api/**}
 * (order 100), the stateless chain of the jEAP MCP starter for {@code /mcp} and the protected resource metadata
 * (order {@code LOWEST_PRECEDENCE - 100}), and the jEAP resource server chain for everything else, {@code /docs-api}
 * included (order {@code LOWEST_PRECEDENCE}, with CSRF protection). This shows each request lands on the chain meant
 * for it, that the tools then require the role, and that the MCP endpoint changes nothing for the other two chains.
 */
@TestPropertySource(properties = "jeap.mcp.security.anonymous-access=false")
class ArchRepoMcpProtectedAccessIT extends McpIntegrationTestBase {

    private static final int PORT = TestSocketUtils.findAvailableTcpPort();
    private static final String METADATA_PATH = CONTEXT_PATH + "/.well-known/oauth-protected-resource";
    private static final Pattern RESOURCE_METADATA = Pattern.compile("resource_metadata=\"([^\"]+)\"");
    private static final String API_BASIC_CREDENTIALS = "Basic "
            + Base64.getEncoder().encodeToString("archrepo-admin:secret".getBytes(StandardCharsets.UTF_8));

    private final JsonMapper json = JsonMapper.builder().build();

    @Autowired
    private McpTestTokens tokens;

    @DynamicPropertySource
    static void server(DynamicPropertyRegistry registry) {
        serveOn(registry, PORT);
    }

    @Test
    void mcpWithoutToken_isUnauthorized_withAChallengePointingToTheMetadataUnderTheContextPath() throws Exception {
        HttpResponse<String> response = postMcp(null);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.headers().firstValue("WWW-Authenticate")).hasValueSatisfying(challenge -> assertThat(challenge)
                .startsWith("Bearer")
                .contains("resource_metadata=\"" + serverUrl() + METADATA_PATH + "\""));
    }

    @Test
    void protectedResourceMetadata_isPublic_andNamesTheConfiguredResourceAndIssuer() throws Exception {
        // Follow the challenge the way an MCP client discovers where to obtain a token
        HttpResponse<String> response = get(resourceMetadataUrl(postMcp(null)), null);

        assertThat(response.statusCode()).isEqualTo(200);
        JsonNode metadata = json.readTree(response.body());
        assertThat(metadata.get("resource").asString()).isEqualTo("http://localhost/archrepo/mcp");
        List<String> authorizationServers = new ArrayList<>();
        metadata.get("authorization_servers").forEach(server -> authorizationServers.add(server.asString()));
        assertThat(authorizationServers).containsExactly("http://localhost/auth");
    }

    static Stream<Arguments> invalidTokens() {
        return Stream.of(
                Arguments.of("expired", (Function<McpTestTokens, String>) t -> t.expired(READ_ROLE)),
                Arguments.of("for another audience", (Function<McpTestTokens, String>) t -> t.forAudience("other-service", READ_ROLE)),
                Arguments.of("signed by an unknown key", (Function<McpTestTokens, String>) t -> t.signedByUnknownKey(READ_ROLE)),
                Arguments.of("from an unknown issuer", (Function<McpTestTokens, String>) t -> t.fromUnknownIssuer(READ_ROLE)));
    }

    @ParameterizedTest(name = "a token {0} is rejected with 401")
    @MethodSource("invalidTokens")
    void mcpWithAnInvalidToken_isUnauthorized(String description, Function<McpTestTokens, String> token) throws Exception {
        assertThat(postMcp("Bearer " + token.apply(tokens)).statusCode()).isEqualTo(401);
    }

    @Test
    void mcpWithTheBasicCredentialsOfTheApi_isUnauthorized() throws Exception {
        assertThat(postMcp(API_BASIC_CREDENTIALS).statusCode()).isEqualTo(401);
    }

    @Test
    void readerCanInitializeListAndCallTools_withoutACsrfToken() {
        // The client's POSTs carry no CSRF token: on the CSRF-protected jEAP default chain they would be a 403
        try (McpTestClient client = connect(tokens.withRoles(READ_ROLE))) {
            assertThat(client.listTools()).extracting(McpSchema.Tool::name).containsExactlyInAnyOrder(
                    ArchRepoMcpTools.FIND_SYSTEMS, ArchRepoMcpTools.GET_SYSTEM, ArchRepoMcpTools.GET_COMPONENT,
                    ArchRepoMcpIntegrationTools.GET_DEPENDENCIES, ArchRepoMcpIntegrationTools.GET_INTERFACES,
                    ArchRepoMcpIntegrationTools.GET_DATA_MODELS);
            assertThat(client.call(ArchRepoMcpTools.FIND_SYSTEMS).isError()).isFalse();
            // Reaching the tool is what counts: an unknown system is a business error, not FORBIDDEN
            assertThat(client.call(ArchRepoMcpIntegrationTools.GET_DATA_MODELS, Map.of("system", "unknown")).errorCode())
                    .isEqualTo("SYSTEM_NOT_FOUND");
        }
    }

    @ParameterizedTest(name = "roles [{0}] cannot call a tool")
    @ValueSource(strings = {"", "testsystem_@architecture-model_#write", "othersystem_@architecture-model_#read",
            "testsystem_@deployment_#read"})
    void callerWithoutTheReadRole_isAuthenticatedButForbiddenFromEveryTool(String role) {
        String token = role.isEmpty() ? tokens.withRoles() : tokens.withRoles(role);
        try (McpTestClient client = connect(token)) {
            Map<String, Map<String, Object>> calls = Map.of(
                    ArchRepoMcpTools.FIND_SYSTEMS, Map.of(),
                    ArchRepoMcpTools.GET_SYSTEM, Map.of("system", "any"),
                    ArchRepoMcpTools.GET_COMPONENT, Map.of("component", "any"),
                    ArchRepoMcpIntegrationTools.GET_DEPENDENCIES, Map.of("system", "any"),
                    ArchRepoMcpIntegrationTools.GET_INTERFACES, Map.of("system", "any"),
                    ArchRepoMcpIntegrationTools.GET_DATA_MODELS, Map.of("system", "any"));
            calls.forEach((tool, arguments) -> {
                McpTestClient.ToolResult result = client.call(tool, arguments);
                assertThat(result.isError()).as(tool).isTrue();
                assertThat(result.errorCode()).as(tool).isEqualTo("FORBIDDEN");
            });
        }
    }

    @Test
    void apiChain_isUnchanged() throws Exception {
        assertThat(get("/api/model", null).statusCode()).as("a public read of /api").isEqualTo(200);
        HttpResponse<String> withoutCredentials = get("/api/not-mapped", null);
        assertThat(withoutCredentials.statusCode()).isEqualTo(401);
        assertThat(withoutCredentials.headers().firstValue("WWW-Authenticate")).hasValueSatisfying(challenge ->
                assertThat(challenge).startsWith("Basic"));
        assertThat(get("/api/not-mapped", API_BASIC_CREDENTIALS).statusCode())
                .as("authorized by basic auth, then not found").isEqualTo(404);
        assertThat(get("/api/not-mapped", "Bearer " + tokens.withRoles(READ_ROLE)).statusCode())
                .as("a bearer token does not open /api").isEqualTo(401);
    }

    @Test
    void docsApiChain_isUnchanged_andAcceptsTheSameRole() throws Exception {
        assertThat(get("/docs-api/systems", null).statusCode()).isEqualTo(401);
        assertThat(get("/docs-api/systems", API_BASIC_CREDENTIALS).statusCode()).isEqualTo(401);
        assertThat(get("/docs-api/systems", "Bearer " + tokens.withRoles()).statusCode()).isEqualTo(403);
        assertThat(get("/docs-api/systems", "Bearer " + tokens.withRoles(READ_ROLE)).statusCode()).isEqualTo(200);
    }

    private static String resourceMetadataUrl(HttpResponse<String> unauthorized) {
        String challenge = unauthorized.headers().firstValue("WWW-Authenticate").orElseThrow();
        Matcher matcher = RESOURCE_METADATA.matcher(challenge);
        assertThat(matcher.find()).as("resource_metadata in " + challenge).isTrue();
        return matcher.group(1);
    }
}
