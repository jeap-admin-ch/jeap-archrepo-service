package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.ArchitectureModel;
import ch.admin.bit.jeap.archrepo.metamodel.database.SystemComponentDatabaseSchema;
import ch.admin.bit.jeap.archrepo.metamodel.message.MessageType;
import ch.admin.bit.jeap.archrepo.metamodel.message.MessageVersion;
import ch.admin.bit.jeap.archrepo.metamodel.message.MessageVersionOrder;
import ch.admin.bit.jeap.archrepo.metamodel.system.SystemComponent;
import ch.admin.bit.jeap.archrepo.model.database.DatabaseSchema;
import ch.admin.bit.jeap.archrepo.persistence.ArchitectureModelRepository;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static java.util.Comparator.comparing;

/**
 * The query behind {@code get_data_models}, in one read-replica transaction like {@link ArchitectureQueries}.
 * <p>
 * The data models of a subject are the database schemas its components published - with the partitions of a table
 * reduced to one entry and the infrastructure tables left out, see {@link PartitionedTables} - and the payload
 * schemas of the events and commands its components have a contract with, or that the system asked about defines.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataModelQueries {

    static final Comparator<DataModelEntry> ORDER = comparing(DataModelEntry::type)
            .thenComparing(DataModelEntry::sortKey, String.CASE_INSENSITIVE_ORDER);

    private final ArchitectureModelRepository modelRepository;
    private final SourceProvider sources;

    /**
     * @param system    id, name or alias of the system; exactly one of system and component
     * @param component id or name of the component
     * @param type      optional filter
     * @param name      optional filter, part of the name of a table or a message type, ignoring case
     */
    @TransactionalReadReplica(timeoutString = QueryTimeouts.READ_TIMEOUT_SECONDS)
    @SuppressWarnings("java:S107")
    public DataModelPage getDataModels(String system, String component, DataModelType type, String name,
                                       long offset, int limit) {
        ArchitectureModel model = modelRepository.load();
        Subject subject = Subject.resolve(model, system, component);
        List<DatabaseSchemaSummary> summaries = new ArrayList<>();
        List<DataModelEntry> entries = new ArrayList<>();
        if (type != DataModelType.MESSAGE_SCHEMA) {
            databaseSchemas(subject).forEach(schema -> addDatabaseSchema(schema, name, summaries, entries));
            summaries.sort(comparing(summary -> summary.component().name(), String.CASE_INSENSITIVE_ORDER));
        }
        if (type != DataModelType.DATABASE_TABLE) {
            entries.addAll(messageSchemas(model, subject, name));
        }
        entries.sort(ORDER);
        return DataModelPage.of(subject, List.copyOf(summaries), entries, offset, limit, sources.current());
    }

    /** Database schemas move with their component, so the ones of the subject's components are on its system. */
    private static List<SystemComponentDatabaseSchema> databaseSchemas(Subject subject) {
        return subject.system().getDatabaseSchemas().stream()
                .filter(schema -> schema.getSystemComponent() != null
                                  && subject.covers(schema.getSystemComponent().getName()))
                .toList();
    }

    private static void addDatabaseSchema(SystemComponentDatabaseSchema stored, String name,
                                          List<DatabaseSchemaSummary> summaries, List<DataModelEntry> entries) {
        ComponentReference component = ComponentReference.of(stored.getSystemComponent());
        DatabaseSchema schema;
        try {
            schema = DatabaseSchema.fromJson(stored.getSchema());
        } catch (JacksonException e) {
            log.warn("The stored database schema of {} could not be read for an MCP tool call", component.name(), e);
            summaries.add(new DatabaseSchemaSummary(component, null, stored.getSchemaVersion(), false, 0, 0, List.of()));
            return;
        }
        PartitionedTables.Result tables = PartitionedTables.reduce(schema.tables());
        summaries.add(new DatabaseSchemaSummary(component, schema.name(), stored.getSchemaVersion(), true,
                tables.entries().size(), (int) tables.partitionedCount(), tables.hidden()));
        tables.entries().stream()
                .filter(table -> matches(table.name(), name))
                .map(table -> new DatabaseTable(component, schema.name(), stored.getSchemaVersion(), table))
                .forEach(entries::add);
    }

    private static List<MessageSchema> messageSchemas(ArchitectureModel model, Subject subject, String name) {
        Map<String, SystemComponent> components = ModelLookup.deployedComponentsByName(model);
        List<MessageSchema> schemas = new ArrayList<>();
        for (MessageType messageType : model.getAllMessageTypes()) {
            if (!matches(messageType.getMessageTypeName(), name)) {
                continue;
            }
            List<MessageParticipation> participants = MessageContracts.participations(messageType, subject, components);
            boolean definedBySubject = subject.isSystem() && messageType.getParent() != null
                                       && subject.system().getId().equals(messageType.getParent().getId());
            if (participants.isEmpty() && !definedBySubject) {
                continue;
            }
            schemas.add(new MessageSchema(MessageTypeReference.of(messageType), MessageContracts.typeOf(messageType),
                    relevantVersions(messageType, participants, definedBySubject)));
        }
        return schemas;
    }

    /**
     * The versions the subject's contracts cover, and every version the registry has of a message type the subject
     * defines - oldest first.
     */
    private static List<MessageSchemaVersion> relevantVersions(MessageType messageType,
                                                               List<MessageParticipation> participants,
                                                               boolean definedBySubject) {
        Map<String, MessageVersion> known = new HashMap<>();
        messageType.getMessageVersions().stream()
                .filter(version -> version.getVersion() != null)
                .forEach(version -> known.putIfAbsent(version.getVersion(), version));
        Set<String> versions = new LinkedHashSet<>();
        if (definedBySubject) {
            known.keySet().forEach(versions::add);
        }
        participants.forEach(participant -> versions.addAll(participant.versions()));
        return versions.stream()
                .sorted(MessageVersionOrder.INSTANCE)
                .map(version -> MessageSchemaVersion.of(version, known.get(version)))
                .toList();
    }

    private static boolean matches(String value, String part) {
        return part == null || value != null && value.toLowerCase(Locale.ROOT).contains(part.toLowerCase(Locale.ROOT));
    }
}
