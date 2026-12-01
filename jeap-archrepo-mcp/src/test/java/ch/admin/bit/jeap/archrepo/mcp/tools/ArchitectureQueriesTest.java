package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.Importer;
import ch.admin.bit.jeap.archrepo.metamodel.system.SystemComponentType;
import ch.admin.bit.jeap.archrepo.persistence.ArchitectureModelRepository;
import ch.admin.bit.jeap.mcp.McpToolException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ArchitectureQueriesTest {

    private static final Source SOURCE = new Source("archrepo", OffsetDateTime.parse("2026-12-01T10:00:00+01:00"),
            OffsetDateTime.parse("2026-12-01T06:00:00+01:00"));
    private static final SystemFilters NO_FILTER = new SystemFilters(null, null, null);

    private final TestLandscape landscape = new TestLandscape();
    private ArchitectureQueries queries;

    @BeforeEach
    void setUp() {
        ArchitectureModelRepository modelRepository = mock(ArchitectureModelRepository.class);
        when(modelRepository.load()).thenReturn(landscape.model);
        SourceProvider sources = mock(SourceProvider.class);
        when(sources.current()).thenReturn(SOURCE);
        queries = new ArchitectureQueries(modelRepository, sources);
    }

    @Test
    void findSystems_listsTheMatchingSystemsByNameIgnoringCase_withTheirSummary() {
        ResultPage<SystemSummary> page = queries.findSystems(NO_FILTER, 0, 50);

        assertThat(page.items()).extracting(SystemSummary::name).containsExactly("wvs", "Xenon", "zoll");
        assertThat(page.total()).isEqualTo(3);
        assertThat(page.nextOffset()).isNull();
        assertThat(page.source()).isEqualTo(SOURCE);
        assertThat(page.items().getFirst()).isEqualTo(new SystemSummary(landscape.wvs.getId(), "wvs",
                "Warenverkehrssystem", List.of("WVS-NEU", "Waren"), "Team Blue", 2));
    }

    @Test
    void findSystems_appliesTheFilters() {
        ResultPage<SystemSummary> page = queries.findSystems(new SystemFilters(null, "red", null), 0, 50);

        assertThat(page.items()).extracting(SystemSummary::name).containsExactly("wvs", "Xenon");
        assertThat(page.total()).isEqualTo(2);
    }

    @Test
    void findSystems_pages() {
        ResultPage<SystemSummary> first = queries.findSystems(NO_FILTER, 0, 2);
        ResultPage<SystemSummary> second = queries.findSystems(NO_FILTER, first.nextOffset(), 2);

        assertThat(first.items()).extracting(SystemSummary::name).containsExactly("wvs", "Xenon");
        assertThat(first.nextOffset()).isEqualTo(2L);
        assertThat(second.items()).extracting(SystemSummary::name).containsExactly("zoll");
        assertThat(second.total()).isEqualTo(3);
        assertThat(second.nextOffset()).isNull();
    }

    @Test
    void getSystem_returnsTheSystemWithItsDeployedComponentsSortedByName() {
        SystemDetails details = queries.getSystem("wvs");

        assertThat(details.id()).isEqualTo(landscape.wvs.getId());
        assertThat(details.aliases()).containsExactly("WVS-NEU", "Waren");
        assertThat(details.confluenceLink()).isEqualTo("https://confluence.example.com/WVS");
        assertThat(details.ownerTeam()).isEqualTo(new TeamInfo("Team Blue", "blue@example.com",
                "https://jira.example.com/BLUE", "https://confluence.example.com/BLUE"));
        assertThat(details.components()).extracting(ComponentSummary::name)
                .as("the undeployed component is left out").containsExactly("wvs-order-service", "wvs-ui");
        assertThat(details.source()).isEqualTo(SOURCE);
    }

    @Test
    void getSystem_namesTheEffectiveOwnerAndTheSourceOfEachComponent() {
        SystemDetails details = queries.getSystem("wvs");

        assertThat(details.components().getFirst()).isEqualTo(new ComponentSummary(landscape.orderService.getId(),
                "wvs-order-service", SystemComponentType.BACKEND_SERVICE, "Takes the orders", "Team Red",
                Importer.DEPLOYMENT_LOG, TestLandscape.LAST_SEEN.toOffsetDateTime()));
        assertThat(details.components().get(1).ownerTeam()).as("inherited from the system").isEqualTo("Team Blue");
        assertThat(details.components().get(1).lastSeen()).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"wvs", "WVS", "Waren", "wvs-neu"})
    void getSystem_resolvesByNameOrAlias_ignoringCase_andANameWinsOverAnotherSystemsAlias(String reference) {
        // zoll holds the alias "wvs", which is the name of another system
        assertThat(queries.getSystem(reference).name()).isEqualTo("wvs");
    }

    @Test
    void getSystem_resolvesById() {
        assertThat(queries.getSystem(landscape.zoll.getId().toString()).name()).isEqualTo("zoll");
    }

    @Test
    void getSystem_reportsAnUnknownSystem() {
        assertError(() -> queries.getSystem("unknown"), "SYSTEM_NOT_FOUND", "find_systems");
        assertError(() -> queries.getSystem(UUID.randomUUID().toString()), "SYSTEM_NOT_FOUND", "find_systems");
    }

    @Test
    void getComponent_returnsTheDetails() {
        ComponentDetails details = queries.getComponent("WVS-Order-Service", null);

        assertThat(details).isEqualTo(new ComponentDetails(landscape.orderService.getId(), "wvs-order-service",
                SystemComponentType.BACKEND_SERVICE, "Takes the orders",
                new SystemReference(landscape.wvs.getId(), "wvs"),
                new TeamInfo("Team Red", "red@example.com", null, null), Importer.DEPLOYMENT_LOG,
                TestLandscape.CREATED_AT.toOffsetDateTime(), TestLandscape.LAST_SEEN.toOffsetDateTime(), SOURCE));
    }

    @Test
    void getComponent_byId_fallsBackToTheDefaultOwnerOfTheSystem() {
        ComponentDetails details = queries.getComponent(landscape.ui.getId().toString(), null);

        assertThat(details.name()).isEqualTo("wvs-ui");
        assertThat(details.ownerTeam().name()).isEqualTo("Team Blue");
    }

    @Test
    void getComponent_withoutAnyOwner() {
        ComponentDetails details = queries.getComponent("zoll-gateway", null);

        assertThat(details.ownerTeam()).isNull();
        assertThat(details.type()).isEqualTo(SystemComponentType.GATEWAY);
    }

    @Test
    void getComponent_withASystem_requiresTheComponentToBelongToIt() {
        assertThat(queries.getComponent("wvs-ui", "Waren").name()).isEqualTo("wvs-ui");
        assertError(() -> queries.getComponent("wvs-ui", "zoll"), "COMPONENT_NOT_FOUND",
                "System 'zoll' has no deployed component");
        assertError(() -> queries.getComponent("wvs-ui", "unknown"), "SYSTEM_NOT_FOUND", "find_systems");
    }

    @Test
    void getComponent_neverReturnsAnUndeployedComponent() {
        assertError(() -> queries.getComponent("wvs-legacy-service", null), "COMPONENT_NOT_FOUND", "No deployed component");
        assertError(() -> queries.getComponent(landscape.undeployedService.getId().toString(), "wvs"),
                "COMPONENT_NOT_FOUND", "has no deployed component");
    }

    private static void assertError(Runnable query, String code, String message) {
        assertThatThrownBy(query::run)
                .isInstanceOfSatisfying(McpToolException.class, e -> assertThat(e.getCode()).isEqualTo(code))
                .hasMessageContaining(message);
    }
}
