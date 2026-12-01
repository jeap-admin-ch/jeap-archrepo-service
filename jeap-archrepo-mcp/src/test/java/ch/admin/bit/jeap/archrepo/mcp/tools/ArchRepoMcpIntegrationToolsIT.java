package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.mcp.McpIntegrationTestBase;
import ch.admin.bit.jeap.archrepo.metamodel.Importer;
import ch.admin.bit.jeap.archrepo.metamodel.System;
import ch.admin.bit.jeap.archrepo.metamodel.Team;
import ch.admin.bit.jeap.archrepo.metamodel.database.SystemComponentDatabaseSchema;
import ch.admin.bit.jeap.archrepo.metamodel.message.Command;
import ch.admin.bit.jeap.archrepo.metamodel.message.Event;
import ch.admin.bit.jeap.archrepo.metamodel.message.MessageContract;
import ch.admin.bit.jeap.archrepo.metamodel.message.MessageVersion;
import ch.admin.bit.jeap.archrepo.metamodel.relation.CommandRelation;
import ch.admin.bit.jeap.archrepo.metamodel.relation.EventRelation;
import ch.admin.bit.jeap.archrepo.metamodel.relation.RelationStatus;
import ch.admin.bit.jeap.archrepo.metamodel.relation.RestApiRelation;
import ch.admin.bit.jeap.archrepo.metamodel.restapi.OpenApiSpec;
import ch.admin.bit.jeap.archrepo.metamodel.restapi.RestApi;
import ch.admin.bit.jeap.archrepo.metamodel.system.BackendService;
import ch.admin.bit.jeap.archrepo.metamodel.system.Frontend;
import ch.admin.bit.jeap.archrepo.metamodel.system.SystemComponent;
import ch.admin.bit.jeap.archrepo.model.database.DatabaseSchema;
import ch.admin.bit.jeap.archrepo.model.database.Table;
import ch.admin.bit.jeap.archrepo.model.database.TableColumn;
import ch.admin.bit.jeap.archrepo.model.database.TableForeignKey;
import ch.admin.bit.jeap.archrepo.model.database.TablePrimaryKey;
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
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.util.TestSocketUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.interceptor.TransactionAttribute;
import org.springframework.transaction.interceptor.TransactionAttributeSource;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@code get_dependencies}, {@code get_interfaces} and {@code get_data_models} on the assembled application: over
 * HTTP with the MCP client, against a landscape stored in PostgreSQL and read inside the tool call. It covers the
 * published schemas, what each tool selects for a system and for a component, the direction and roles of every kind
 * of dependency (a command is stored the other way round), the stable ids, the reduction of partitioned tables, the
 * relevant message versions, the paging and the errors.
 * <p>
 * The landscape, seeded per test with names of its own:
 * <pre>
 * shop:    shop-api (provides GET /orders/{id} and POST /orders, OpenAPI spec 1.2.0, database schema with
 *                    partitions), shop-worker, shop-ui, shop-legacy (undeployed)
 * billing: billing-service
 *
 * REST     shop-ui         -> shop-api  GET /orders/{id}   (Pact)      INTERNAL to shop
 * REST     external-client -> shop-api  GET /orders/{id}               no component of the landscape
 * REST     shop-legacy     -> shop-api  GET /orders/{id}               undeployed, never shown
 * REST     billing-service -> shop-api  GET /orders/{id}   (deleted)   never shown
 * REST     billing-service -> shop-api  POST /orders
 * EVENT    OrderPlacedEvent (shop): published by shop-api (1.1.0, 2.0.0), consumed by billing-service (1.1.0, 3.0.0)
 * COMMAND  ChargeCommand (billing): sent by shop-worker, received by billing-service (1.0.0)
 * </pre>
 */
class ArchRepoMcpIntegrationToolsIT extends McpIntegrationTestBase {

    private static final int PORT = TestSocketUtils.findAvailableTcpPort();
    private static final ZonedDateTime LAST_SEEN = ZonedDateTime.parse("2026-11-30T09:12:44+01:00");

    @Autowired
    private McpTestTokens tokens;
    @Autowired
    private TeamRepository teamRepository;
    @Autowired
    private SystemRepository systemRepository;
    @Autowired
    private PlatformTransactionManager transactionManager;
    @Autowired
    private McpProperties mcpProperties;
    @Autowired
    private TransactionAttributeSource transactionAttributeSource;

    private final JsonMapper json = JsonMapper.builder().build();

    private String suffix;
    private System shop;
    private System billing;
    private BackendService api;
    private BackendService worker;
    private Frontend ui;
    private BackendService billingService;
    private RestApi getOrder;
    private RestApi placeOrder;
    private Event orderPlaced;
    private Command charge;

    @DynamicPropertySource
    static void server(DynamicPropertyRegistry registry) {
        serveOn(registry, PORT);
    }

    @BeforeEach
    void seed() {
        // One transaction: a relation stored with billing refers to a REST API stored with shop
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> seedLandscape());
    }

    @Test
    void listTools_publishesTheIntegrationToolsAsReadOnly_withTheirParameters() {
        try (McpTestClient client = connect(tokens.withRoles(READ_ROLE))) {
            Map<String, McpSchema.Tool> tools = new HashMap<>();
            client.listTools().forEach(tool -> tools.put(tool.name(), tool));

            McpSchema.Tool dependencies = tools.get("get_dependencies");
            assertThat(schemaProperties(dependencies))
                    .containsOnlyKeys("system", "component", "direction", "type", "offset", "limit");
            assertThat(enumOf(dependencies, "direction")).containsExactlyInAnyOrder("OUTGOING", "INCOMING", "INTERNAL");
            assertThat(enumOf(dependencies, "type")).containsExactlyInAnyOrder("REST_API", "EVENT", "COMMAND");
            McpSchema.Tool interfaces = tools.get("get_interfaces");
            assertThat(schemaProperties(interfaces)).containsOnlyKeys("system", "component", "type", "offset", "limit");
            assertThat(enumOf(interfaces, "type")).containsExactlyInAnyOrder("REST_API", "EVENT", "COMMAND");
            McpSchema.Tool dataModels = tools.get("get_data_models");
            assertThat(schemaProperties(dataModels))
                    .containsOnlyKeys("system", "component", "type", "name", "offset", "limit");
            assertThat(enumOf(dataModels, "type")).containsExactlyInAnyOrder("DATABASE_TABLE", "MESSAGE_SCHEMA");
            for (McpSchema.Tool tool : List.of(dependencies, interfaces, dataModels)) {
                // Exactly one of system and component is checked by the tool, so the schema requires neither
                assertThat(requiredParameters(tool)).as(tool.name()).isEmpty();
                assertThat(tool.annotations().readOnlyHint()).as(tool.name()).isTrue();
                assertThat(tool.annotations().destructiveHint()).as(tool.name()).isFalse();
            }
        }
    }

    @Test
    void getDependencies_ofASystem_inEveryDirection_withoutDeletedOrUndeployedOnes() {
        JsonNode page = callSuccessfully("get_dependencies", Map.of("system", shop.getName()));

        assertSubject(page.get("subject"), "SYSTEM", shop.getId(), shop.getName());
        assertThat(page.get("total").asLong()).isEqualTo(5);
        List<JsonNode> items = elements(page.get("items"));
        assertThat(items).extracting(ArchRepoMcpIntegrationToolsIT::dependencyLine).containsExactly(
                "REST_API INCOMING billing-service-%s -> shop-api-%s".formatted(suffix, suffix),
                "REST_API INCOMING external-client-%s -> shop-api-%s".formatted(suffix, suffix),
                "REST_API INTERNAL shop-ui-%s -> shop-api-%s".formatted(suffix, suffix),
                "EVENT INCOMING billing-service-%s -> shop-api-%s".formatted(suffix, suffix),
                "COMMAND OUTGOING shop-worker-%s -> billing-service-%s".formatted(suffix, suffix));
        items.forEach(item -> assertThat(UUID.fromString(item.get("id").asString())).isNotNull());

        JsonNode internal = items.get(2);
        assertEndpoint(internal.get("consumer"), "CLIENT", ui, shop);
        assertEndpoint(internal.get("provider"), "SERVER", api, shop);
        assertThat(internal.get("restApi").get("id").asString()).isEqualTo(getOrder.getId().toString());
        assertThat(internal.get("restApi").get("method").asString()).isEqualTo("GET");
        assertThat(internal.get("restApi").get("path").asString()).isEqualTo("/orders/{id}");
        assertThat(internal.get("pactUrl").asString()).isEqualTo("https://pact.example.ch/shop-ui");
        assertThat(OffsetDateTime.parse(internal.get("lastSeen").asString()).toInstant()).isEqualTo(LAST_SEEN.toInstant());
        assertThat(internal.get("messageType").isNull()).isTrue();

        JsonNode external = items.get(1);
        assertThat(external.get("consumer").get("id").isNull()).as("no component of the landscape").isTrue();
        assertThat(external.get("consumer").get("system").isNull()).isTrue();

        JsonNode event = items.get(3);
        assertEndpoint(event.get("consumer"), "CONSUMER", billingService, billing);
        assertEndpoint(event.get("provider"), "PUBLISHER", api, shop);
        assertThat(event.get("messageType").get("id").asString()).isEqualTo(orderPlaced.getId().toString());
        assertThat(event.get("messageType").get("definingSystem").get("id").asString()).isEqualTo(shop.getId().toString());
        assertThat(event.get("restApi").isNull()).isTrue();

        // Stored with the sender as provider; served in the dependency direction - the sender depends
        JsonNode command = items.get(4);
        assertEndpoint(command.get("consumer"), "SENDER", worker, shop);
        assertEndpoint(command.get("provider"), "RECEIVER", billingService, billing);
        assertThat(command.get("messageType").get("id").asString()).isEqualTo(charge.getId().toString());
        assertThat(command.get("messageType").get("definingSystem").get("name").asString()).isEqualTo(billing.getName());
    }

    @Test
    void getDependencies_ofAComponent_byNameOrId_filteredByDirectionAndType() {
        JsonNode outgoing = callSuccessfully("get_dependencies",
                Map.of("component", billingService.getName(), "direction", "OUTGOING"));
        assertSubject(outgoing.get("subject"), "COMPONENT", billingService.getId(), billingService.getName());
        assertThat(outgoing.get("subject").get("system").get("name").asString()).isEqualTo(billing.getName());
        assertThat(elements(outgoing.get("items"))).extracting(ArchRepoMcpIntegrationToolsIT::dependencyLine).containsExactly(
                "REST_API OUTGOING billing-service-%s -> shop-api-%s".formatted(suffix, suffix),
                "EVENT OUTGOING billing-service-%s -> shop-api-%s".formatted(suffix, suffix));
        assertThat(elements(outgoing.get("items")).getFirst().get("restApi").get("id").asString())
                .isEqualTo(placeOrder.getId().toString());

        JsonNode commands = callSuccessfully("get_dependencies",
                Map.of("component", billingService.getId().toString(), "type", "COMMAND"));
        assertThat(elements(commands.get("items"))).extracting(ArchRepoMcpIntegrationToolsIT::dependencyLine)
                .containsExactly("COMMAND INCOMING shop-worker-%s -> billing-service-%s".formatted(suffix, suffix));
    }

    @Test
    void getDependencies_pages() {
        JsonNode first = callSuccessfully("get_dependencies", Map.of("system", shop.getId().toString(), "limit", 2));
        JsonNode second = callSuccessfully("get_dependencies", Map.of("system", shop.getName(), "limit", 2, "offset", 2));
        JsonNode last = callSuccessfully("get_dependencies", Map.of("system", shop.getName(), "limit", 2, "offset", 4));

        assertThat(elements(first.get("items"))).hasSize(2);
        assertThat(first.get("nextOffset").asLong()).isEqualTo(2);
        assertThat(elements(second.get("items"))).extracting(ArchRepoMcpIntegrationToolsIT::dependencyLine).containsExactly(
                "REST_API INTERNAL shop-ui-%s -> shop-api-%s".formatted(suffix, suffix),
                "EVENT INCOMING billing-service-%s -> shop-api-%s".formatted(suffix, suffix));
        assertThat(second.get("nextOffset").asLong()).isEqualTo(4);
        assertThat(elements(last.get("items"))).hasSize(1);
        assertThat(last.get("nextOffset").isNull()).isTrue();
        assertThat(last.get("total").asLong()).isEqualTo(5);
    }

    @Test
    void getInterfaces_ofASystem_restEndpointsAndTheMessagesItsComponentsTakePartIn() {
        JsonNode page = callSuccessfully("get_interfaces", Map.of("system", shop.getName()));

        assertThat(page.get("total").asLong()).isEqualTo(4);
        List<JsonNode> items = elements(page.get("items"));
        assertThat(items).extracting(item -> item.get("type").asString()).containsExactly("REST_API", "REST_API", "EVENT", "COMMAND");

        JsonNode post = items.getFirst();
        assertThat(post.get("id").asString()).isEqualTo(placeOrder.getId().toString());
        assertThat(post.get("method").asString() + " " + post.get("path").asString()).isEqualTo("POST /orders");
        assertThat(post.get("provider").get("id").asString()).isEqualTo(api.getId().toString());
        assertThat(post.get("provider").get("system").get("id").asString()).isEqualTo(shop.getId().toString());
        assertThat(post.get("openApi").get("version").asString()).isEqualTo("1.2.0");
        assertThat(post.get("openApi").get("serverUrl").asString()).isEqualTo("https://shop.example.ch");
        assertThat(items.get(1).get("path").asString()).isEqualTo("/orders/{id}");

        JsonNode event = items.get(2);
        assertThat(event.get("id").asString()).isEqualTo(orderPlaced.getId().toString());
        assertThat(event.get("definingSystem").get("id").asString()).isEqualTo(shop.getId().toString());
        assertThat(event.get("topic").asString()).isEqualTo("shop-order-placed");
        assertThat(event.get("scope").asString()).isEqualTo("public");
        assertThat(elements(event.get("participants"))).as("only the shop's own components")
                .extracting(ArchRepoMcpIntegrationToolsIT::participationLine)
                .containsExactly("shop-api-%s PUBLISHER [1.1.0, 2.0.0]".formatted(suffix));

        JsonNode command = items.get(3);
        assertThat(command.get("id").asString()).isEqualTo(charge.getId().toString());
        assertThat(command.get("definingSystem").get("name").asString()).isEqualTo(billing.getName());
        assertThat(elements(command.get("participants"))).extracting(ArchRepoMcpIntegrationToolsIT::participationLine)
                .containsExactly("shop-worker-%s SENDER [1.0.0]".formatted(suffix));
    }

    @Test
    void getInterfaces_ofAComponent_withItsRoles_andFilteredByType() {
        JsonNode page = callSuccessfully("get_interfaces", Map.of("component", billingService.getName()));

        List<JsonNode> items = elements(page.get("items"));
        assertThat(items).extracting(item -> item.get("type").asString() + " " + item.get("name").asString())
                .containsExactly("EVENT " + orderPlaced.getMessageTypeName(), "COMMAND " + charge.getMessageTypeName());
        assertThat(elements(items.getFirst().get("participants"))).extracting(ArchRepoMcpIntegrationToolsIT::participationLine)
                .containsExactly("billing-service-%s CONSUMER [1.1.0, 3.0.0]".formatted(suffix));
        assertThat(elements(items.get(1).get("participants"))).extracting(ArchRepoMcpIntegrationToolsIT::participationLine)
                .containsExactly("billing-service-%s RECEIVER [1.0.0]".formatted(suffix));

        JsonNode restOnly = callSuccessfully("get_interfaces", Map.of("component", billingService.getName(), "type", "REST_API"));
        assertThat(restOnly.get("total").asLong()).as("billing-service provides no REST endpoint").isZero();
    }

    @Test
    void getDataModels_ofAComponent_reducesPartitionedTables_andLeavesOutInfrastructureTables() {
        JsonNode page = callSuccessfully("get_data_models", Map.of("component", api.getName()));

        List<JsonNode> schemas = elements(page.get("databaseSchemas"));
        assertThat(schemas).hasSize(1);
        JsonNode schema = schemas.getFirst();
        assertThat(schema.get("component").get("id").asString()).isEqualTo(api.getId().toString());
        assertThat(schema.get("name").asString()).isEqualTo("data");
        assertThat(schema.get("version").asString()).isEqualTo("3.4.0");
        assertThat(schema.get("readable").asBoolean()).isTrue();
        assertThat(schema.get("tableCount").asInt()).isEqualTo(3);
        assertThat(schema.get("partitionedTables").asInt()).isEqualTo(2);
        assertThat(elements(schema.get("hiddenTables"))).extracting(JsonNode::asString)
                .containsExactly("flyway_schema_history", "shedlock");

        List<JsonNode> items = elements(page.get("items"));
        assertThat(items).extracting(item -> item.get("type").asString() + " " + name(item)).containsExactly(
                "DATABASE_TABLE audit_*", "DATABASE_TABLE order_item", "DATABASE_TABLE orders",
                "MESSAGE_SCHEMA " + orderPlaced.getMessageTypeName());

        JsonNode audit = items.getFirst();
        assertThat(audit.get("partitions").get("count").asInt()).isEqualTo(2);
        assertThat(audit.get("partitions").get("firstSuffix").asString()).isEqualTo("_p1");
        assertThat(audit.get("partitions").get("lastSuffix").asString()).isEqualTo("_p2");
        assertThat(elements(audit.get("primaryKey").get("columnNames"))).extracting(JsonNode::asString).containsExactly("id");

        JsonNode orderItem = items.get(1);
        assertThat(orderItem.get("partitions").isNull()).isTrue();
        assertThat(elements(orderItem.get("foreignKeys"))).extracting(key -> key.get("referencedTableName").asString())
                .as("a key into a partition names the table the partitions were reduced to").containsExactly("orders");

        JsonNode orders = items.get(2);
        assertThat(orders.get("component").get("id").asString()).isEqualTo(api.getId().toString());
        assertThat(orders.get("schemaName").asString()).isEqualTo("data");
        assertThat(orders.get("schemaVersion").asString()).isEqualTo("3.4.0");
        assertThat(orders.get("partitions").get("count").asInt()).as("reduced to the partitioned table itself").isEqualTo(2);
        assertThat(orders.get("partitions").get("firstSuffix").asString()).isEqualTo("_2025");
        assertThat(orders.get("partitions").get("lastSuffix").asString()).isEqualTo("_2026");
        assertThat(elements(orders.get("columns"))).extracting(column -> column.get("name").asString())
                .containsExactly("id", "placed_at");

        // Not the defining system's view: only the versions shop-api's contract covers
        JsonNode messageSchema = items.get(3);
        assertThat(messageSchema.get("messageType").get("id").asString()).isEqualTo(orderPlaced.getId().toString());
        assertThat(messageSchema.get("kind").asString()).isEqualTo("EVENT");
        assertThat(versionsOf(messageSchema)).containsExactly("1.1.0", "2.0.0");
        JsonNode version = elements(messageSchema.get("versions")).getFirst();
        assertThat(version.get("known").asBoolean()).isTrue();
        assertThat(version.get("valueSchemaName").asString()).isEqualTo("OrderPlaced_1.1.0");
        assertThat(version.get("valueSchemaUrl").asString()).isEqualTo("https://registry.example.ch/1.1.0.avsc");
        assertThat(version.get("compatibilityMode").asString()).isEqualTo("BACKWARD");
        assertThat(version.has("valueSchemaResolved")).as("no Avro inline").isFalse();
    }

    @Test
    void getDataModels_ofTheDefiningSystem_listsEveryVersion_andOfAComponent_theVersionsItsContractCovers() {
        JsonNode system = callSuccessfully("get_data_models", Map.of("system", shop.getName(), "type", "MESSAGE_SCHEMA"));
        assertThat(elements(system.get("databaseSchemas"))).as("only message schemas asked for").isEmpty();
        List<JsonNode> systemSchemas = elements(system.get("items"));
        assertThat(systemSchemas).extracting(ArchRepoMcpIntegrationToolsIT::name)
                .containsExactly(charge.getMessageTypeName(), orderPlaced.getMessageTypeName());
        assertThat(versionsOf(systemSchemas.getFirst())).as("sent by shop-worker").containsExactly("1.0.0");
        assertThat(versionsOf(systemSchemas.get(1))).as("defined by shop").containsExactly("1.0.0", "1.1.0", "2.0.0");

        JsonNode component = callSuccessfully("get_data_models", Map.of("component", billingService.getName()));
        assertThat(elements(component.get("databaseSchemas"))).as("billing-service published none").isEmpty();
        JsonNode consumed = elements(component.get("items")).get(1);
        assertThat(name(consumed)).isEqualTo(orderPlaced.getMessageTypeName());
        List<JsonNode> versions = elements(consumed.get("versions"));
        assertThat(versionsOf(consumed)).containsExactly("1.1.0", "3.0.0");
        assertThat(versions.get(1).get("known").asBoolean()).as("named by the contract, unknown to the registry").isFalse();
        assertThat(versions.get(1).get("valueSchemaName").isNull()).isTrue();
    }

    @Test
    void getDataModels_filtersByName_andKeepsTheSchemaSummary() {
        JsonNode page = callSuccessfully("get_data_models", Map.of("system", shop.getName(), "name", "AUDIT"));

        assertThat(elements(page.get("items"))).extracting(ArchRepoMcpIntegrationToolsIT::name).containsExactly("audit_*");
        assertThat(elements(page.get("databaseSchemas"))).hasSize(1);
    }

    @Test
    void errors_reachTheClientWithTheirCodeAndMessage() {
        assertError("get_dependencies", Map.of(), "INVALID_PARAMETER", "exactly one of the parameters 'system' and 'component'");
        assertError("get_interfaces", Map.of("system", shop.getName(), "component", api.getName()), "INVALID_PARAMETER",
                "exactly one");
        assertError("get_interfaces", Map.of("system", "unknown-" + suffix), "SYSTEM_NOT_FOUND", "find_systems");
        assertError("get_data_models", Map.of("component", "unknown-" + suffix), "COMPONENT_NOT_FOUND", "No deployed component");
        assertError("get_dependencies", Map.of("component", "shop-legacy-" + suffix), "COMPONENT_NOT_FOUND", "No deployed component");
        assertError("get_dependencies", Map.of("system", shop.getName(), "limit", 500), "INVALID_PARAMETER", "between 1 and 200");
        assertError("get_data_models", Map.of("system", shop.getName(), "limit", 101), "INVALID_PARAMETER", "between 1 and 100");
    }

    @Test
    void protectiveDefaults_reachTheStarter_andTheQueryTransactions() throws NoSuchMethodException {
        for (String tool : List.of("get_dependencies", "get_interfaces", "get_data_models")) {
            assertThat(mcpProperties.getTools().get(tool).getTimeout()).as(tool).isEqualTo(Duration.ofSeconds(10));
            assertThat(mcpProperties.getTools().get(tool).getMaxConcurrentCalls()).as(tool).isEqualTo(2);
        }
        Map<Class<?>, Method> queries = Map.of(
                DependencyQueries.class, DependencyQueries.class.getMethod("getDependencies", String.class, String.class,
                        Direction.class, InterfaceType.class, long.class, int.class),
                InterfaceQueries.class, InterfaceQueries.class.getMethod("getInterfaces", String.class, String.class,
                        InterfaceType.class, long.class, int.class),
                DataModelQueries.class, DataModelQueries.class.getMethod("getDataModels", String.class, String.class,
                        DataModelType.class, String.class, long.class, int.class));
        queries.forEach((type, query) -> {
            TransactionAttribute attribute = transactionAttributeSource.getTransactionAttribute(query, type);
            assertThat(attribute).as(query.getName()).isNotNull();
            assertThat(attribute.isReadOnly()).as("%s: read-only", query.getName()).isTrue();
            assertThat(attribute.getQualifier()).as("%s: on the read replica", query.getName())
                    .isEqualTo("readReplicaTransactionManager");
            assertThat(attribute.getTimeout()).as("%s: timeout placeholder resolved", query.getName()).isEqualTo(4);
        });
    }

    private void seedLandscape() {
        suffix = UUID.randomUUID().toString().substring(0, 8);
        Team team = teamRepository.save(Team.builder().name("Team Shop " + suffix).build());
        Team otherTeam = teamRepository.save(Team.builder().name("Team Billing " + suffix).build());
        api = backendService("shop-api-" + suffix, team);
        worker = backendService("shop-worker-" + suffix, team);
        ui = Frontend.builder().id(UUID.randomUUID()).name("shop-ui-" + suffix).ownedBy(team)
                .createdAt(ZonedDateTime.now()).build();
        BackendService legacy = backendService("shop-legacy-" + suffix, team);
        legacy.markUndeployed(ZonedDateTime.now());
        billingService = backendService("billing-service-" + suffix, otherTeam);
        shop = System.builder().name("shop-" + suffix).defaultOwner(team)
                .systemComponents(List.of(api, worker, ui, legacy)).build();
        billing = System.builder().name("billing-" + suffix).defaultOwner(otherTeam)
                .systemComponents(List.of(billingService)).build();

        getOrder = RestApi.builder().provider(api).method("GET").path("/orders/{id}").importer(Importer.OPEN_API).build();
        placeOrder = RestApi.builder().provider(api).method("POST").path("/orders").importer(Importer.OPEN_API).build();
        shop.addRestApi(getOrder);
        shop.addRestApi(placeOrder);
        shop.addOpenApiSpec(OpenApiSpec.builder().provider(api).version("1.2.0").serverUrl("https://shop.example.ch")
                .content("{}".getBytes(StandardCharsets.UTF_8)).build());
        shop.addDatabaseSchema(SystemComponentDatabaseSchema.builder().systemComponent(api)
                .schema(databaseSchema().toJson()).schemaVersion("3.4.0").build());

        orderPlaced = Event.builder().id(UUID.randomUUID()).messageTypeName("OrderPlacedEvent" + suffix)
                .scope("public").topic("shop-order-placed").description("An order was placed")
                .descriptorUrl("https://registry.example.ch/OrderPlacedEvent.json")
                .messageVersions(List.of(messageVersion("OrderPlaced", "1.0.0"), messageVersion("OrderPlaced", "1.1.0"),
                        messageVersion("OrderPlaced", "2.0.0")))
                .build();
        orderPlaced.addPublisherContract(contract(api, "shop-order-placed", "1.1.0", "2.0.0"));
        orderPlaced.addConsumerContract(contract(billingService, "shop-order-placed", "1.1.0", "3.0.0"));
        shop.addEvent(orderPlaced);

        charge = Command.builder().id(UUID.randomUUID()).messageTypeName("ChargeCommand" + suffix)
                .scope("internal").topic("billing-charge").descriptorUrl("https://registry.example.ch/ChargeCommand.json")
                .messageVersions(List.of(messageVersion("Charge", "1.0.0")))
                .build();
        charge.addSenderContract(contract(worker, "billing-charge", "1.0.0"));
        charge.addReceiverContract(contract(billingService, "billing-charge", "1.0.0"));
        billing.addCommand(charge);

        shop.addRelation(RestApiRelation.builder().consumerName(ui.getName()).restApi(getOrder)
                .importer(Importer.PACT_BROKER).pactUrl("https://pact.example.ch/shop-ui").lastSeen(LAST_SEEN).build());
        shop.addRelation(RestApiRelation.builder().consumerName("external-client-" + suffix).restApi(getOrder)
                .importer(Importer.GRAFANA).build());
        shop.addRelation(RestApiRelation.builder().consumerName(legacy.getName()).restApi(getOrder)
                .importer(Importer.GRAFANA).build());
        RestApiRelation deleted = RestApiRelation.builder().consumerName(billingService.getName()).restApi(getOrder)
                .importer(Importer.PACT_BROKER).build();
        ReflectionTestUtils.setField(deleted, "status", RelationStatus.DELETED);
        shop.addRelation(deleted);
        billing.addRelation(RestApiRelation.builder().consumerName(billingService.getName()).restApi(placeOrder)
                .importer(Importer.PACT_BROKER).build());
        billing.addRelation(EventRelation.builder().providerName(api.getName()).consumerName(billingService.getName())
                .eventName(orderPlaced.getMessageTypeName()).importer(Importer.MESSAGE_TYPE_REGISTRY).build());
        // Stored as the message flows, the way the importer stores it: the sender as provider
        shop.addRelation(CommandRelation.builder().providerName(worker.getName()).consumerName(billingService.getName())
                .commandName(charge.getMessageTypeName()).importer(Importer.MESSAGE_TYPE_REGISTRY).build());

        systemRepository.save(shop);
        systemRepository.save(billing);
    }

    /**
     * {@code orders} partitioned by year, with the partitioned table itself; {@code audit} partitioned by bucket
     * without it; a child pointing at a partition; and the tables of Flyway and ShedLock.
     */
    private static DatabaseSchema databaseSchema() {
        List<TableColumn> orderColumns = List.of(column("id", "uuid", false), column("placed_at", "timestamptz", true));
        List<TableColumn> auditColumns = List.of(column("id", "bigint", false), column("entry", "text", true));
        return DatabaseSchema.builder().name("data").version("3.4.0").tables(List.of(
                table("orders", orderColumns, "id", List.of()),
                table("orders_2025", orderColumns, "id", List.of()),
                table("orders_2026", orderColumns, "id", List.of()),
                table("audit_p1", auditColumns, "id", List.of()),
                table("audit_p2", auditColumns, "id", List.of()),
                table("order_item", List.of(column("id", "uuid", false), column("order_id", "uuid", false)), "id",
                        List.of(new TableForeignKey("order_item_order_fk", List.of("order_id"), "orders_2026", List.of("id")))),
                table("flyway_schema_history", List.of(column("installed_rank", "integer", false)), "installed_rank", List.of()),
                table("shedlock", List.of(column("name", "varchar", false)), "name", List.of())
        )).build();
    }

    private static Table table(String name, List<TableColumn> columns, String primaryKey, List<TableForeignKey> foreignKeys) {
        // Each partition has a primary key of its own name; only the columns count
        return new Table(name, columns, foreignKeys, new TablePrimaryKey(name + "_pkey", List.of(primaryKey)));
    }

    private static TableColumn column(String name, String type, boolean nullable) {
        return new TableColumn(name, type, nullable);
    }

    private static BackendService backendService(String name, Team team) {
        return BackendService.builder().id(UUID.randomUUID()).name(name).ownedBy(team)
                .importer(Importer.DEPLOYMENT_LOG).createdAt(ZonedDateTime.now()).build();
    }

    private static MessageVersion messageVersion(String schema, String version) {
        return MessageVersion.builder().version(version)
                .valueSchemaName(schema + "_" + version)
                .valueSchemaUrl("https://registry.example.ch/" + version + ".avsc")
                .valueSchemaResolved("{\"type\":\"record\",\"name\":\"" + schema + "\"}")
                .compatibilityMode("BACKWARD")
                .build();
    }

    private static MessageContract contract(SystemComponent component, String topic, String... versions) {
        return MessageContract.builder().componentName(component.getName()).topic(topic).version(List.of(versions)).build();
    }

    private static String dependencyLine(JsonNode dependency) {
        return dependency.get("type").asString() + " " + dependency.get("direction").asString() + " "
               + dependency.get("consumer").get("name").asString() + " -> " + dependency.get("provider").get("name").asString();
    }

    private static String participationLine(JsonNode participation) {
        List<String> versions = new ArrayList<>();
        participation.get("versions").forEach(version -> versions.add(version.asString()));
        return participation.get("component").get("name").asString() + " " + participation.get("role").asString()
               + " " + versions;
    }

    private static String name(JsonNode entry) {
        return entry.has("messageType") ? entry.get("messageType").get("name").asString() : entry.get("name").asString();
    }

    private static List<String> versionsOf(JsonNode messageSchema) {
        return elements(messageSchema.get("versions")).stream().map(version -> version.get("version").asString()).toList();
    }

    private static void assertSubject(JsonNode subject, String kind, UUID id, String name) {
        assertThat(subject.get("kind").asString()).isEqualTo(kind);
        assertThat(subject.get("id").asString()).isEqualTo(id.toString());
        assertThat(subject.get("name").asString()).isEqualTo(name);
    }

    private static void assertEndpoint(JsonNode endpoint, String role, SystemComponent component, System system) {
        assertThat(endpoint.get("role").asString()).isEqualTo(role);
        assertThat(endpoint.get("id").asString()).isEqualTo(component.getId().toString());
        assertThat(endpoint.get("name").asString()).isEqualTo(component.getName());
        assertThat(endpoint.get("system").get("id").asString()).isEqualTo(system.getId().toString());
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
    private static List<String> enumOf(McpSchema.Tool tool, String parameter) {
        return (List<String>) ((Map<String, Object>) schemaProperties(tool).get(parameter)).get("enum");
    }

    @SuppressWarnings("unchecked")
    private static List<String> requiredParameters(McpSchema.Tool tool) {
        Object required = tool.inputSchema().get("required");
        return required == null ? List.of() : (List<String>) required;
    }
}
