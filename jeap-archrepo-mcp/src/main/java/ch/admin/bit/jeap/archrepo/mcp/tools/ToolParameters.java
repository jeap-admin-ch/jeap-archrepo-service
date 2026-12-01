package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.mcp.McpToolException;

import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

import static ch.admin.bit.jeap.archrepo.mcp.tools.ToolErrorCodes.INVALID_PARAMETER;

/**
 * Validation of the tool parameters. Values are trimmed; blank optional values count as absent.
 */
final class ToolParameters {

    /** Length of the name columns in the database. */
    static final int MAX_LENGTH = 255;
    /**
     * The canonical form only: {@link UUID#fromString} also accepts shortened groups such as {@code 1-2-3-4-5},
     * which would make a component named like that unreachable by its name.
     */
    private static final Pattern UUID_PATTERN =
            Pattern.compile("\\p{XDigit}{8}-\\p{XDigit}{4}-\\p{XDigit}{4}-\\p{XDigit}{4}-\\p{XDigit}{12}");

    private ToolParameters() {
    }

    static String required(String parameter, String value) {
        String trimmed = trimToNull(value);
        if (trimmed == null) {
            throw invalid("Parameter '%s' is required and must not be blank.".formatted(parameter));
        }
        return checked(parameter, trimmed);
    }

    static String optional(String parameter, String value) {
        String trimmed = trimToNull(value);
        return trimmed == null ? null : checked(parameter, trimmed);
    }

    static long offset(Integer value) {
        if (value == null) {
            return 0;
        }
        if (value < 0) {
            throw invalid("Parameter 'offset' must not be negative.");
        }
        return value;
    }

    static int limit(Integer value, int defaultLimit, int maxLimit) {
        if (value == null) {
            return defaultLimit;
        }
        if (value < 1 || value > maxLimit) {
            throw invalid("Parameter 'limit' must be between 1 and %d.".formatted(maxLimit));
        }
        return value;
    }

    /**
     * The value as an id, if it is a UUID in its canonical form.
     */
    static Optional<UUID> asId(String value) {
        return UUID_PATTERN.matcher(value).matches() ? Optional.of(UUID.fromString(value)) : Optional.empty();
    }

    /**
     * The tools about interfaces, dependencies and data models are asked about a system or a component, never both.
     */
    static void requireExactlyOneSubject(String system, String component) {
        if ((system == null) == (component == null)) {
            throw invalid("Pass exactly one of the parameters 'system' and 'component'.");
        }
    }

    static McpToolException invalid(String message) {
        return new McpToolException(INVALID_PARAMETER, message);
    }

    private static String checked(String parameter, String value) {
        if (value.length() > MAX_LENGTH) {
            throw invalid("Parameter '%s' must not be longer than %d characters.".formatted(parameter, MAX_LENGTH));
        }
        if (value.chars().anyMatch(Character::isISOControl)) {
            throw invalid("Parameter '%s' must not contain control characters.".formatted(parameter));
        }
        return value;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.strip();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
