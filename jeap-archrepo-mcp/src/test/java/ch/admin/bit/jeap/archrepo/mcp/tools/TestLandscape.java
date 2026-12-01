package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.ArchitectureModel;
import ch.admin.bit.jeap.archrepo.metamodel.Importer;
import ch.admin.bit.jeap.archrepo.metamodel.System;
import ch.admin.bit.jeap.archrepo.metamodel.Team;
import ch.admin.bit.jeap.archrepo.metamodel.system.BackendService;
import ch.admin.bit.jeap.archrepo.metamodel.system.Frontend;
import ch.admin.bit.jeap.archrepo.metamodel.system.Gateway;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

/**
 * An in-memory landscape covering the rules of the tools:
 * <ul>
 *     <li>{@code wvs}: a default owner, two aliases, a component with a team of its own, one inheriting the default
 *     owner and an undeployed one (with a team of its own that nothing else has)</li>
 *     <li>{@code zoll}: holds the alias {@code wvs} - the name of another system, which must win - and a component
 *     without any owner</li>
 *     <li>{@code Xenon}: sorts between {@code wvs} and {@code zoll} only when ordered case-insensitively</li>
 * </ul>
 */
final class TestLandscape {

    static final ZonedDateTime CREATED_AT = ZonedDateTime.parse("2026-01-15T08:00:00+01:00[Europe/Zurich]");
    static final ZonedDateTime LAST_SEEN = ZonedDateTime.parse("2026-11-30T09:12:44+01:00[Europe/Zurich]");

    final Team blue = Team.builder().name("Team Blue").contactAddress("blue@example.com")
            .jiraLink("https://jira.example.com/BLUE").confluenceLink("https://confluence.example.com/BLUE").build();
    final Team red = Team.builder().name("Team Red").contactAddress("red@example.com").build();
    final Team legacy = Team.builder().name("Team Legacy").build();

    final BackendService orderService = BackendService.builder()
            .id(UUID.randomUUID()).name("wvs-order-service").description("Takes the orders")
            .ownedBy(red).importer(Importer.DEPLOYMENT_LOG).createdAt(CREATED_AT).lastSeen(LAST_SEEN).build();
    final Frontend ui = Frontend.builder()
            .id(UUID.randomUUID()).name("wvs-ui").importer(Importer.GRAFANA).createdAt(CREATED_AT).build();
    final BackendService undeployedService = BackendService.builder()
            .id(UUID.randomUUID()).name("wvs-legacy-service").ownedBy(legacy).importer(Importer.DEPLOYMENT_LOG)
            .createdAt(CREATED_AT).build();
    final Gateway gateway = Gateway.builder()
            .id(UUID.randomUUID()).name("zoll-gateway").createdAt(CREATED_AT).build();

    final System wvs;
    final System zoll;
    final System xenon;
    final ArchitectureModel model;

    TestLandscape() {
        undeployedService.markUndeployed(LAST_SEEN);
        wvs = System.builder().name("wvs").description("Warenverkehrssystem").aliases(List.of("WVS-NEU", "Waren"))
                .confluenceLink("https://confluence.example.com/WVS").defaultOwner(blue)
                .systemComponents(List.of(undeployedService, ui, orderService)).build();
        zoll = System.builder().name("zoll").description("Customs").aliases(List.of("wvs"))
                .systemComponents(List.of(gateway)).build();
        xenon = System.builder().name("Xenon").defaultOwner(red).build();
        model = ArchitectureModel.builder()
                .teams(List.of(blue, red, legacy))
                .systems(List.of(zoll, xenon, wvs))
                .build();
    }
}
