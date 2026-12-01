package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.message.Command;
import ch.admin.bit.jeap.archrepo.metamodel.message.Event;
import ch.admin.bit.jeap.archrepo.metamodel.message.MessageContract;
import ch.admin.bit.jeap.archrepo.metamodel.message.MessageType;
import ch.admin.bit.jeap.archrepo.metamodel.system.SystemComponent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static java.util.Comparator.comparing;

/**
 * The contracts of a message type, as {@link MessageParticipation}s with their role.
 */
final class MessageContracts {

    private static final Comparator<MessageParticipation> ORDER =
            comparing((MessageParticipation participation) -> participation.component().name(), String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(MessageParticipation::role);

    private MessageContracts() {
    }

    static InterfaceType typeOf(MessageType messageType) {
        return messageType instanceof Command ? InterfaceType.COMMAND : InterfaceType.EVENT;
    }

    /** The contracts of the subject's components with the message type, sorted by component and role. */
    static List<MessageParticipation> participations(MessageType messageType, Subject subject,
                                                     Map<String, SystemComponent> components) {
        List<MessageParticipation> participations = new ArrayList<>();
        switch (messageType) {
            case Event event -> {
                add(participations, event.getPublisherContracts(), "PUBLISHER", subject, components);
                add(participations, event.getConsumerContracts(), "CONSUMER", subject, components);
            }
            case Command command -> {
                add(participations, command.getSenderContracts(), "SENDER", subject, components);
                add(participations, command.getReceiverContracts(), "RECEIVER", subject, components);
            }
            default -> {
                // A message type of no known kind has no contracts to show
            }
        }
        participations.sort(ORDER);
        return participations;
    }

    /** The versions a contract covers; an empty entry of the stored list is no version. */
    static List<String> versionsOf(MessageContract contract) {
        if (contract.getVersions() == null) {
            return List.of();
        }
        return contract.versionList().stream().map(String::strip).filter(version -> !version.isEmpty()).toList();
    }

    private static void add(List<MessageParticipation> participations, List<MessageContract> contracts, String role,
                            Subject subject, Map<String, SystemComponent> components) {
        if (contracts == null) {
            return;
        }
        contracts.stream()
                .filter(contract -> subject.covers(contract.getComponentName()))
                .map(contract -> new MessageParticipation(
                        ComponentReference.named(contract.getComponentName(), components), role,
                        versionsOf(contract), contract.getTopic()))
                .forEach(participations::add);
    }
}
