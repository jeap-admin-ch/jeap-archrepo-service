package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.message.MessageVersion;

/**
 * One version of the payload schema of an event or a command, as the message type registry describes it. The
 * schemas themselves are not included; the URLs lead to them.
 *
 * @param version           the version
 * @param known             whether the message type registry knows the version; a contract can name a version the
 *                          registry does not (yet) have, all other fields are then {@code null}
 * @param keySchemaName     name of the Avro schema of the message key, if the message has a key
 * @param keySchemaUrl      link to the Avro schema of the message key
 * @param valueSchemaName   name of the Avro schema of the message payload
 * @param valueSchemaUrl    link to the Avro schema of the message payload
 * @param compatibleVersion the version this one is declared compatible with, if any
 * @param compatibilityMode the declared compatibility mode, e.g. {@code BACKWARD}
 */
public record MessageSchemaVersion(String version,
                                   boolean known,
                                   String keySchemaName,
                                   String keySchemaUrl,
                                   String valueSchemaName,
                                   String valueSchemaUrl,
                                   String compatibleVersion,
                                   String compatibilityMode) {

    static MessageSchemaVersion of(String version, MessageVersion known) {
        if (known == null) {
            return new MessageSchemaVersion(version, false, null, null, null, null, null, null);
        }
        return new MessageSchemaVersion(version, true, known.getKeySchemaName(), known.getKeySchemaUrl(),
                known.getValueSchemaName(), known.getValueSchemaUrl(), known.getCompatibleVersion(),
                known.getCompatibilityMode());
    }
}
