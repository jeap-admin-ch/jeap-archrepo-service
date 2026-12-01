package ch.admin.bit.jeap.archrepo.mcp;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SemanticAuthorizationCheckTest {

    @Test
    void passes_whenTheSystemNameIsSet() {
        MockEnvironment environment = new MockEnvironment()
                .withProperty(SemanticAuthorizationCheck.SYSTEM_NAME_PROPERTY, "application-platform");

        assertThatCode(() -> SemanticAuthorizationCheck.verify(environment)).doesNotThrowAnyException();
    }

    @Test
    void failsTheStartup_whenTheSystemNameIsMissing() {
        assertThatThrownBy(() -> SemanticAuthorizationCheck.verify(new MockEnvironment()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(SemanticAuthorizationCheck.SYSTEM_NAME_PROPERTY)
                .hasMessageContaining("_@architecture-model_#read");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  "})
    void failsTheStartup_whenTheSystemNameIsBlank(String systemName) {
        MockEnvironment environment = new MockEnvironment()
                .withProperty(SemanticAuthorizationCheck.SYSTEM_NAME_PROPERTY, systemName);

        assertThatThrownBy(() -> SemanticAuthorizationCheck.verify(environment)).isInstanceOf(IllegalStateException.class);
    }
}
