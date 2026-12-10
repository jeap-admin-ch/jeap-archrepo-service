package ch.admin.bit.jeap.archrepo.persistence;

import ch.admin.bit.jeap.archrepo.metamodel.ContentHash;
import ch.admin.bit.jeap.archrepo.metamodel.System;
import ch.admin.bit.jeap.archrepo.metamodel.Team;
import ch.admin.bit.jeap.archrepo.metamodel.database.SystemComponentDatabaseSchema;
import ch.admin.bit.jeap.archrepo.metamodel.system.BackendService;
import ch.admin.bit.jeap.archrepo.metamodel.system.SystemComponent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.flyway.locations=classpath:db/migration/common")
class SystemComponentDatabaseSchemaRepositoryTest extends PostgresDataJpaTestBase {

    private static final String SYSTEM_NAME = "test-system";
    private static final String COMPONENT_NAME = "test-component";
    private static final String SCHEMA_VERSION = "1.2.3";
    private static final byte[] SERIALIZED_SCHEMA = "some-schema-content".getBytes();

    @Autowired
    private SystemComponentDatabaseSchemaRepository repository;

    @Autowired
    private SystemRepository systemRepository;

    @Autowired
    private TeamRepository teamRepository;

    @Test
    void testSaveAndFind() {
        final SystemComponent systemComponent = createPersistentSystemComponent();
        final SystemComponentDatabaseSchema dbSchema =
                createSystemComponentDatabaseSchema(systemComponent, SCHEMA_VERSION, SERIALIZED_SCHEMA);

        repository.saveAndFlush(dbSchema);
        List<SystemComponentDatabaseSchema> allDbSchemas = repository.findAll();

        assertThat(allDbSchemas).hasSize(1);
        SystemComponentDatabaseSchema dbSchemaRead = allDbSchemas.getFirst();
        assertThat(dbSchemaRead.getSystemComponent().getId()).isEqualTo(systemComponent.getId());
        assertThat(dbSchemaRead.getSystem().getId()).isEqualTo(systemComponent.getParent().getId());
        assertThat(dbSchemaRead.getSchemaVersion()).isEqualTo(SCHEMA_VERSION);
        assertThat(dbSchemaRead.getSchema()).isEqualTo(SERIALIZED_SCHEMA);
        assertThat(dbSchemaRead.getId()).isEqualTo(dbSchema.getId());
        assertThat(dbSchemaRead).isEqualTo(dbSchema);
    }

    @Test
    void testFindBySystemComponent() {
        final SystemComponent systemComponent = createPersistentSystemComponent();
        final SystemComponentDatabaseSchema dbSchema =
                createSystemComponentDatabaseSchema(systemComponent, SCHEMA_VERSION, SERIALIZED_SCHEMA);
        repository.saveAndFlush(dbSchema);
        assertThat(repository.findAll()).hasSize(1);

        Optional<SystemComponentDatabaseSchema> dbSchemaRead = repository.findBySystemComponent(systemComponent);

        assertThat(dbSchemaRead).contains(dbSchema);
    }

    @Test
    void testGetDatabaseSchemaVersions() {
        final String version1 = "1.2.3";
        final String version2 = "2.3.4";
        final String name1 = "name1";
        final  String name2 = "name2";
        repository.saveAndFlush(createSystemComponentDatabaseSchema(createPersistentSystemComponent("sys1", name1), version1, SERIALIZED_SCHEMA));
        repository.saveAndFlush(createSystemComponentDatabaseSchema(createPersistentSystemComponent("sys2", name2), version2, SERIALIZED_SCHEMA));

        List<DatabaseSchemaVersion> apiDocVersions = repository.getDatabaseSchemaVersions();
        assertThat(apiDocVersions).hasSize(2);
        assertDatabaseSchemaVersion(apiDocVersions.stream().filter(v -> v.getComponent().equalsIgnoreCase(name1)).findFirst().get(), "sys1", name1, version1);
        assertDatabaseSchemaVersion(apiDocVersions.stream().filter(v -> v.getComponent().equalsIgnoreCase(name2)).findFirst().get(), "sys2", name2, version2);
    }

    @Test
    void testGetDatabaseSchemaVersions_excludesUndeployedComponents() {
        final SystemComponent component = createPersistentSystemComponent();
        repository.saveAndFlush(createSystemComponentDatabaseSchema(component, SCHEMA_VERSION, SERIALIZED_SCHEMA));
        component.markUndeployed(ZonedDateTime.now());
        systemRepository.flush();

        assertThat(repository.getDatabaseSchemaVersions()).isEmpty();
    }

    @Test
    void testGetDatabaseSchemaVersions_keepsDeployedComponentsNextToUndeployedOnes() {
        final SystemComponent deployed = createPersistentSystemComponent("sys1", "deployed");
        final SystemComponent undeployed = createPersistentSystemComponent("sys2", "undeployed");
        repository.saveAndFlush(createSystemComponentDatabaseSchema(deployed, "1.0.0", SERIALIZED_SCHEMA));
        repository.saveAndFlush(createSystemComponentDatabaseSchema(undeployed, "2.0.0", SERIALIZED_SCHEMA));
        undeployed.markUndeployed(ZonedDateTime.now());
        systemRepository.flush();

        List<DatabaseSchemaVersion> versions = repository.getDatabaseSchemaVersions();

        assertThat(versions).hasSize(1);
        assertDatabaseSchemaVersion(versions.getFirst(), "sys1", "deployed", "1.0.0");
    }

    @Test
    void testGetDatabaseSchemaVersions_includesRedeployedComponent() {
        final SystemComponent component = createPersistentSystemComponent();
        repository.saveAndFlush(createSystemComponentDatabaseSchema(component, SCHEMA_VERSION, SERIALIZED_SCHEMA));
        component.markUndeployed(ZonedDateTime.now());
        component.markDeployed();
        systemRepository.flush();

        assertThat(repository.getDatabaseSchemaVersions()).hasSize(1);
    }

    private void assertDatabaseSchemaVersion(DatabaseSchemaVersion databaseSchemaVersion, String system, String name, String version) {
        assertThat(databaseSchemaVersion.getSystem()).isEqualTo(system);
        assertThat(databaseSchemaVersion.getComponent()).isEqualTo(name);
        assertThat(databaseSchemaVersion.getVersion()).isEqualTo(version);
    }

    @SuppressWarnings("SameParameterValue")
    private SystemComponentDatabaseSchema createSystemComponentDatabaseSchema(SystemComponent component, String version, byte[] schema) {
        return SystemComponentDatabaseSchema.builder()
                .systemComponent(component)
                .schemaVersion(version)
                .schema(schema)
                .build();
    }

    private SystemComponent createPersistentSystemComponent() {
        return createPersistentSystemComponent(SYSTEM_NAME, COMPONENT_NAME);
    }

    private SystemComponent createPersistentSystemComponent(String systemName, String componentName) {
        Team team = teamRepository.save(Team.builder().name(componentName + "_team").build());
        System system = System.builder().name(systemName).defaultOwner(team).build();
        SystemComponent systemComponent = BackendService.builder()
                .id(UUID.randomUUID())
                .name(componentName)
                .ownedBy(team)
                .build();
        ReflectionTestUtils.setField(systemComponent, "createdAt", ZonedDateTime.now());
        system.addSystemComponent(systemComponent);
        systemRepository.save(system);
        return systemComponent;
    }

    @Test
    void findIndexEntries_returnsHashAndVersionPerComponent() {
        final SystemComponent systemComponent = createPersistentSystemComponent();
        repository.saveAndFlush(
                createSystemComponentDatabaseSchema(systemComponent, SCHEMA_VERSION, SERIALIZED_SCHEMA));

        List<ArtifactIndexEntry> entries = repository.findIndexEntries();

        assertThat(entries).hasSize(1);
        ArtifactIndexEntry entry = entries.getFirst();
        assertThat(entry.getSystem()).isEqualTo(SYSTEM_NAME);
        assertThat(entry.getComponent()).isEqualTo(COMPONENT_NAME);
        assertThat(entry.getVersion()).isEqualTo(SCHEMA_VERSION);
        assertThat(entry.getContentHash()).isEqualTo(ContentHash.of(SERIALIZED_SCHEMA));
        assertThat(entry.getLastModifiedAt()).isNotNull();
    }

    @Test
    void findIndexEntries_isEmptyWithoutSchemas() {
        createPersistentSystemComponent();

        assertThat(repository.findIndexEntries()).isEmpty();
    }

    @Test
    void findIndexEntriesBySystemName_filtersIgnoringCase() {
        final SystemComponent systemComponent = createPersistentSystemComponent();
        repository.saveAndFlush(
                createSystemComponentDatabaseSchema(systemComponent, SCHEMA_VERSION, SERIALIZED_SCHEMA));

        assertThat(repository.findIndexEntriesBySystemName(SYSTEM_NAME.toUpperCase())).hasSize(1);
        assertThat(repository.findIndexEntriesBySystemName("no-such-system")).isEmpty();
    }

}
