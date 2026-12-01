package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.mcp.McpIntegrationTestBase;
import ch.admin.bit.jeap.archrepo.metamodel.Importer;
import ch.admin.bit.jeap.archrepo.metamodel.System;
import ch.admin.bit.jeap.archrepo.metamodel.Team;
import ch.admin.bit.jeap.archrepo.metamodel.system.BackendService;
import ch.admin.bit.jeap.archrepo.metamodel.system.Frontend;
import ch.admin.bit.jeap.archrepo.persistence.SchedulerRunRepository;
import ch.admin.bit.jeap.archrepo.persistence.SystemRepository;
import ch.admin.bit.jeap.archrepo.persistence.TeamRepository;
import ch.admin.bit.jeap.mcp.config.McpProperties;
import ch.admin.bit.jeap.mcp.test.McpTestClient;
import ch.admin.bit.jeap.mcp.test.McpTestTokens;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.util.TestSocketUtils;
import org.springframework.transaction.interceptor.TransactionAttribute;
import org.springframework.transaction.interceptor.TransactionAttributeSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.lang.reflect.Method;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * Tests what only the assembled application shows: the published tools and their schemas, reading real data from
 * PostgreSQL inside the tool call (the lazy components are loaded on the tool's own thread), the serialized results,
 * the error contract on the wire and the protective defaults reaching the starter and the query transactions. The
 * security of the endpoint is covered by {@code ArchRepoMcpSecurityIT}, the tool logic by the unit tests.
 */
class ArchRepoMcpToolsIT extends McpIntegrationTestBase {

    private static final int PORT = TestSocketUtils.findAvailableTcpPort();
    private static final LocalDateTime LAST_MODEL_UPDATE = LocalDateTime.parse("2026-12-01T06:30:00");
    private static final ZonedDateTime LAST_SEEN = ZonedDateTime.parse("2026-11-30T09:12:44+01:00");

    @Autowired
    private McpTestTokens tokens;
    @Autowired
    private TeamRepository teamRepository;
    @Autowired
    private SystemRepository systemRepository;
    @Autowired
    private SchedulerRunRepository schedulerRunRepository;
    @Autowired
    private McpProperties mcpProperties;
    @Autowired
    private TransactionAttributeSource transactionAttributeSource;

    private final JsonMapper json = JsonMapper.builder().build();

    // Nothing is rolled back between the calls over HTTP, so each test seeds a landscape of its own
    private String suffix;
    private System system;
    private System otherSystem;
    private BackendService service;
    private Frontend ui;

    @DynamicPropertySource
    static void server(DynamicPropertyRegistry registry) {
        serveOn(registry, PORT);
    }

    @BeforeEach
    void seed() {
        suffix = UUID.randomUUID().toString().substring(0, 8);
        Team team = teamRepository.save(Team.builder().name("Team Blue " + suffix).contactAddress("blue@example.com").build());
        Team otherTeam = teamRepository.save(Team.builder().name("Team Red " + suffix).build());
        service = BackendService.builder().id(UUID.randomUUID()).name("order-service-" + suffix)
                .description("Takes the orders").ownedBy(otherTeam).importer(Importer.DEPLOYMENT_LOG)
                .createdAt(ZonedDateTime.now()).lastSeen(LAST_SEEN).build();
        // A stored component always has a team; a new one starts with the default owner of its system
        ui = Frontend.builder().id(UUID.randomUUID()).name("order-ui-" + suffix).ownedBy(team)
                .importer(Importer.GRAFANA).createdAt(ZonedDateTime.now()).build();
        BackendService undeployed = BackendService.builder().id(UUID.randomUUID()).name("legacy-service-" + suffix)
                .ownedBy(team).createdAt(ZonedDateTime.now()).build();
        undeployed.markUndeployed(LAST_SEEN);
        system = systemRepository.saveAndFlush(System.builder().name("orders-" + suffix).description("Orders " + suffix)
                .aliases(List.of("ord-" + suffix)).defaultOwner(team)
                .systemComponents(List.of(service, ui, undeployed)).build());
        otherSystem = systemRepository.saveAndFlush(System.builder().name("billing-" + suffix)
                .description("Bills the orders " + suffix).defaultOwner(otherTeam).build());
        schedulerRunRepository.saveLastRunDateTime(SchedulerRunRepository.MODEL_UPDATE_JOB, LAST_MODEL_UPDATE);
    }

    @Test
    void listTools_publishesTheSystemAndComponentToolsAsReadOnly_withTheirParameters() {
        try (McpTestClient client = connect(tokens.withRoles(READ_ROLE))) {
            Map<String, McpSchema.Tool> tools = new HashMap<>();
            client.listTools().forEach(tool -> tools.put(tool.name(), tool));

            // The integration tools are covered by ArchRepoMcpIntegrationToolsIT
            assertThat(tools).containsOnlyKeys("find_systems", "get_system", "get_component",
                    "get_dependencies", "get_interfaces", "get_data_models");
            tools.keySet().retainAll(List.of("find_systems", "get_system", "get_component"));
            assertThat(schemaProperties(tools.get("find_systems")))
                    .containsOnlyKeys("query", "team", "componentName", "offset", "limit");
            assertThat(requiredParameters(tools.get("find_systems"))).isEmpty();
            assertThat(schemaProperties(tools.get("get_system"))).containsOnlyKeys("system");
            assertThat(requiredParameters(tools.get("get_system"))).containsExactly("system");
            assertThat(schemaProperties(tools.get("get_component"))).containsOnlyKeys("component", "system");
            assertThat(requiredParameters(tools.get("get_component"))).containsExactly("component");
            tools.values().forEach(tool -> {
                assertThat(tool.annotations().readOnlyHint()).as(tool.name()).isTrue();
                assertThat(tool.annotations().destructiveHint()).as(tool.name()).isFalse();
                assertThat(tool.annotations().idempotentHint()).as(tool.name()).isTrue();
            });
        }
    }

    @Test
    void findSystems_returnsTheMatchingSystemsByName_withTheirSummaryAndSource() {
        JsonNode page = callSuccessfully("find_systems", Map.of("query", suffix));

        assertThat(page.get("total").asLong()).isEqualTo(2);
        assertThat(page.get("nextOffset").isNull()).isTrue();
        List<JsonNode> items = elements(page.get("items"));
        assertThat(items).extracting(item -> item.get("name").asString())
                .containsExactly("billing-" + suffix, "orders-" + suffix);
        JsonNode orders = items.get(1);
        assertThat(orders.get("id").asString()).isEqualTo(system.getId().toString());
        assertThat(orders.get("ownerTeam").asString()).isEqualTo("Team Blue " + suffix);
        assertThat(orders.get("componentCount").asInt()).as("the undeployed component is not counted").isEqualTo(2);
        assertSource(page.get("source"));
    }

    @Test
    void findSystems_filtersByTeamAndComponent_andPages() {
        JsonNode byTeam = callSuccessfully("find_systems", Map.of("team", "Team Red " + suffix));
        assertThat(elements(byTeam.get("items"))).extracting(item -> item.get("name").asString())
                .as("the default owner of billing, the team of a component of orders")
                .containsExactly("billing-" + suffix, "orders-" + suffix);
        JsonNode byComponent = callSuccessfully("find_systems", Map.of("componentName", "ui-" + suffix));
        assertThat(elements(byComponent.get("items"))).extracting(item -> item.get("name").asString())
                .containsExactly("orders-" + suffix);

        JsonNode firstPage = callSuccessfully("find_systems", Map.of("query", suffix, "limit", 1));
        assertThat(elements(firstPage.get("items"))).hasSize(1);
        assertThat(firstPage.get("nextOffset").asLong()).isEqualTo(1);
        JsonNode secondPage = callSuccessfully("find_systems", Map.of("query", suffix, "limit", 1, "offset", 1));
        assertThat(elements(secondPage.get("items"))).extracting(item -> item.get("name").asString())
                .containsExactly("orders-" + suffix);
        assertThat(secondPage.get("nextOffset").isNull()).isTrue();
    }

    @Test
    void getSystem_byAlias_returnsTheSystemWithItsDeployedComponents() {
        JsonNode details = callSuccessfully("get_system", Map.of("system", "ORD-" + suffix));

        assertThat(details.get("id").asString()).isEqualTo(system.getId().toString());
        assertThat(details.get("name").asString()).isEqualTo("orders-" + suffix);
        assertThat(details.get("ownerTeam").get("contactAddress").asString()).isEqualTo("blue@example.com");
        List<JsonNode> components = elements(details.get("components"));
        assertThat(components).extracting(component -> component.get("name").asString())
                .containsExactly("order-service-" + suffix, "order-ui-" + suffix);
        JsonNode orderService = components.getFirst();
        assertThat(orderService.get("id").asString()).isEqualTo(service.getId().toString());
        assertThat(orderService.get("type").asString()).isEqualTo("BACKEND_SERVICE");
        assertThat(orderService.get("ownerTeam").asString()).isEqualTo("Team Red " + suffix);
        assertThat(orderService.get("importer").asString()).isEqualTo("DEPLOYMENT_LOG");
        assertThat(OffsetDateTime.parse(orderService.get("lastSeen").asString()).toInstant())
                .isEqualTo(LAST_SEEN.toInstant());
        assertThat(components.get(1).get("ownerTeam").asString()).isEqualTo("Team Blue " + suffix);
        assertSource(details.get("source"));
    }

    @Test
    void getSystem_byId() {
        JsonNode details = callSuccessfully("get_system", Map.of("system", otherSystem.getId().toString()));

        assertThat(details.get("name").asString()).isEqualTo("billing-" + suffix);
        assertThat(elements(details.get("components"))).isEmpty();
        assertThat(details.get("ownerTeam").get("name").asString()).isEqualTo("Team Red " + suffix);
    }

    @Test
    void getComponent_byNameAndById_returnsTheDetails() {
        JsonNode byName = callSuccessfully("get_component", Map.of("component", "ORDER-UI-" + suffix));
        JsonNode byId = callSuccessfully("get_component",
                Map.of("component", ui.getId().toString(), "system", "orders-" + suffix));

        for (JsonNode details : List.of(byName, byId)) {
            assertThat(details.get("id").asString()).isEqualTo(ui.getId().toString());
            assertThat(details.get("name").asString()).isEqualTo("order-ui-" + suffix);
            assertThat(details.get("type").asString()).isEqualTo("FRONTEND");
            assertThat(details.get("system").get("id").asString()).isEqualTo(system.getId().toString());
            assertThat(details.get("system").get("name").asString()).isEqualTo("orders-" + suffix);
            assertThat(details.get("ownerTeam").get("name").asString()).isEqualTo("Team Blue " + suffix);
            assertThat(details.get("importer").asString()).isEqualTo("GRAFANA");
            assertThat(details.get("createdAt").isNull()).isFalse();
            assertThat(details.get("lastSeen").isNull()).isTrue();
            assertSource(details.get("source"));
        }
    }

    @Test
    void errors_reachTheClientWithTheirCodeAndMessage() {
        assertError("get_system", Map.of("system", "unknown-" + suffix), "SYSTEM_NOT_FOUND", "find_systems");
        assertError("get_component", Map.of("component", "legacy-service-" + suffix), "COMPONENT_NOT_FOUND",
                "No deployed component");
        assertError("get_component", Map.of("component", "order-ui-" + suffix, "system", "billing-" + suffix),
                "COMPONENT_NOT_FOUND", "has no deployed component");
        assertError("get_system", Map.of("system", " "), "INVALID_PARAMETER", "must not be blank");
        assertError("find_systems", Map.of("limit", 500), "INVALID_PARAMETER", "between 1 and 200");
    }

    @Test
    void protectiveDefaults_reachTheStarter_andTheQueryTransactions() throws NoSuchMethodException {
        assertThat(mcpProperties.getLimits().getMaxConcurrentCalls()).isEqualTo(4);
        assertThat(mcpProperties.getTools().get("find_systems").getMaxConcurrentCalls()).isEqualTo(2);
        assertThat(mcpProperties.getTools().get("find_systems").getTimeout()).isEqualTo(Duration.ofSeconds(10));
        assertThat(mcpProperties.getTools().get("get_system").getTimeout()).isEqualTo(Duration.ofSeconds(5));
        assertThat(mcpProperties.getTools().get("get_component").getTimeout()).isEqualTo(Duration.ofSeconds(5));
        for (Method query : List.of(
                ArchitectureQueries.class.getMethod("findSystems", SystemFilters.class, long.class, int.class),
                ArchitectureQueries.class.getMethod("getSystem", String.class),
                ArchitectureQueries.class.getMethod("getComponent", String.class, String.class))) {
            TransactionAttribute attribute = transactionAttributeSource.getTransactionAttribute(query, ArchitectureQueries.class);
            assertThat(attribute).as(query.getName()).isNotNull();
            assertThat(attribute.isReadOnly()).as("%s: read-only", query.getName()).isTrue();
            assertThat(attribute.getQualifier()).as("%s: on the read replica", query.getName())
                    .isEqualTo("readReplicaTransactionManager");
            assertThat(attribute.getTimeout()).as("%s: timeout placeholder resolved", query.getName()).isEqualTo(4);
        }
    }

    private void assertSource(JsonNode source) {
        assertThat(source.get("name").asString()).isEqualTo("archrepo");
        assertThat(OffsetDateTime.parse(source.get("retrievedAt").asString()))
                .isCloseTo(OffsetDateTime.now(), within(Duration.ofMinutes(1)));
        assertThat(OffsetDateTime.parse(source.get("modelUpdatedAt").asString()).toInstant())
                .isEqualTo(LAST_MODEL_UPDATE.atZone(ZoneId.systemDefault()).toInstant());
    }

    private JsonNode callSuccessfully(String tool, Map<String, Object> arguments) {
        McpTestClient.ToolResult result = call(tool, arguments);
        assertThat(result.isError()).as("%s failed: %s", tool, result.text()).isFalse();
        return json.readTree(result.text());
    }

    private void assertError(String tool, Map<String, Object> arguments, String code, String message) {
        McpTestClient.ToolResult result = call(tool, arguments);
        assertThat(result.isError()).as("%s %s", tool, arguments).isTrue();
        assertThat(result.errorCode()).as("%s %s", tool, arguments).isEqualTo(code);
        assertThat(result.text()).as("%s %s", tool, arguments).contains(message);
    }

    private McpTestClient.ToolResult call(String tool, Map<String, Object> arguments) {
        try (McpTestClient client = connect(tokens.withRoles(READ_ROLE))) {
            return client.call(tool, arguments);
        }
    }

    private static List<JsonNode> elements(JsonNode array) {
        List<JsonNode> elements = new ArrayList<>();
        array.forEach(elements::add);
        return elements;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> schemaProperties(McpSchema.Tool tool) {
        return (Map<String, Object>) tool.inputSchema().get("properties");
    }

    @SuppressWarnings("unchecked")
    private static List<String> requiredParameters(McpSchema.Tool tool) {
        Object required = tool.inputSchema().get("required");
        return required == null ? List.of() : (List<String>) required;
    }
}
