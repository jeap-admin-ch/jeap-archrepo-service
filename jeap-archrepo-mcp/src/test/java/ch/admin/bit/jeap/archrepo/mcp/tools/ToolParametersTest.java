package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.mcp.McpToolException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ToolParametersTest {

    @Test
    void required_isTrimmed() {
        assertThat(ToolParameters.required("system", "  wvs \t")).isEqualTo("wvs");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "\t"})
    void required_rejectsMissingAndBlankValues(String value) {
        assertInvalid(() -> ToolParameters.required("system", value), "Parameter 'system' is required");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void optional_treatsMissingAndBlankValuesAsAbsent(String value) {
        assertThat(ToolParameters.optional("team", value)).isNull();
    }

    @Test
    void rejectsValuesLongerThanTheNameColumns() {
        assertThat(ToolParameters.optional("query", "x".repeat(255))).hasSize(255);
        assertInvalid(() -> ToolParameters.optional("query", "x".repeat(256)), "must not be longer than 255");
    }

    @Test
    void rejectsControlCharacters() {
        assertInvalid(() -> ToolParameters.required("component", "wvs\u0000service"), "control characters");
    }

    @Test
    void offset_defaultsToZero_andMustNotBeNegative() {
        assertThat(ToolParameters.offset(null)).isZero();
        assertThat(ToolParameters.offset(7)).isEqualTo(7);
        assertInvalid(() -> ToolParameters.offset(-1), "must not be negative");
    }

    @Test
    void limit_hasADefault_andBounds() {
        assertThat(ToolParameters.limit(null, 50, 200)).isEqualTo(50);
        assertThat(ToolParameters.limit(1, 50, 200)).isEqualTo(1);
        assertThat(ToolParameters.limit(200, 50, 200)).isEqualTo(200);
        assertInvalid(() -> ToolParameters.limit(0, 50, 200), "between 1 and 200");
        assertInvalid(() -> ToolParameters.limit(201, 50, 200), "between 1 and 200");
    }

    @Test
    void asId_acceptsTheCanonicalUuidForm_inEitherCase() {
        UUID id = UUID.randomUUID();

        assertThat(ToolParameters.asId(id.toString())).contains(id);
        assertThat(ToolParameters.asId(id.toString().toUpperCase())).contains(id);
    }

    @ParameterizedTest
    @ValueSource(strings = {"wvs-order-service", "1-2-3-4-5", "123e4567e89b12d3a456426614174000"})
    void asId_leavesEverythingElseToTheNameLookup(String value) {
        // UUID.fromString would accept the shortened form and make a component named like that unreachable by name
        assertThat(ToolParameters.asId(value)).isEmpty();
    }

    private static void assertInvalid(Runnable validation, String message) {
        assertThatThrownBy(validation::run)
                .isInstanceOfSatisfying(McpToolException.class, e -> assertThat(e.getCode()).isEqualTo("INVALID_PARAMETER"))
                .hasMessageContaining(message);
    }
}
