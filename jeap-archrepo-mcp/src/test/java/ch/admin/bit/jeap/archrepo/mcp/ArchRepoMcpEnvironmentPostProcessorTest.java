package ch.admin.bit.jeap.archrepo.mcp;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;

class ArchRepoMcpEnvironmentPostProcessorTest {

    private final ArchRepoMcpEnvironmentPostProcessor postProcessor = new ArchRepoMcpEnvironmentPostProcessor();

    @Test
    void contributesTheServerDefaults() {
        MockEnvironment environment = new MockEnvironment();

        postProcessor.postProcessEnvironment(environment, new SpringApplication());

        assertThat(environment.getProperty("spring.ai.mcp.server.type")).isEqualTo("SYNC");
        assertThat(environment.getProperty("spring.ai.mcp.server.protocol")).isEqualTo("STATELESS");
        assertThat(environment.getProperty("spring.ai.mcp.server.stateless.mcp-endpoint")).isEqualTo("/mcp");
        assertThat(environment.getProperty("spring.ai.mcp.server.annotation-scanner.enabled")).isEqualTo("true");
        assertThat(environment.getProperty("spring.ai.mcp.server.name")).isEqualTo("archrepo");
        assertThat(environment.getProperty("spring.ai.mcp.server.instructions"))
                .contains("find_systems", "get_system", "get_component", "modelUpdatedAt");
        assertThat(environment.getProperty("spring.ai.mcp.server.capabilities.resource")).isEqualTo("false");
        assertThat(environment.getProperty("spring.ai.mcp.server.capabilities.prompt")).isEqualTo("false");
        assertThat(environment.getProperty("spring.ai.mcp.server.capabilities.completion")).isEqualTo("false");
    }

    @Test
    void opensTheToolsToEveryCaller_untilAnInstanceRequiresTheRole() {
        MockEnvironment open = new MockEnvironment();
        MockEnvironment protectedInstance = new MockEnvironment().withProperty("jeap.mcp.security.anonymous-access", "false");

        postProcessor.postProcessEnvironment(open, new SpringApplication());
        postProcessor.postProcessEnvironment(protectedInstance, new SpringApplication());

        assertThat(open.getProperty("jeap.mcp.security.anonymous-access", Boolean.class)).isTrue();
        assertThat(protectedInstance.getProperty("jeap.mcp.security.anonymous-access", Boolean.class)).isFalse();
    }

    @Test
    void protectsTheConnectionPoolAndCancelsSlowQueries() {
        MockEnvironment environment = new MockEnvironment();

        postProcessor.postProcessEnvironment(environment, new SpringApplication());

        assertThat(environment.getProperty("jeap.mcp.limits.max-concurrent-calls", Integer.class)).isEqualTo(4);
        assertThat(environment.getProperty("jeap.mcp.tools.find_systems.max-concurrent-calls", Integer.class)).isEqualTo(2);
        assertThat(environment.getProperty("jeap.mcp.tools.find_systems.timeout")).isEqualTo("10s");
        assertThat(environment.getProperty("jeap.mcp.tools.get_system.timeout")).isEqualTo("5s");
        assertThat(environment.getProperty("jeap.mcp.tools.get_component.timeout")).isEqualTo("5s");
        assertThat(environment.getProperty("jeap.archrepo.mcp.query-timeout-seconds", Integer.class))
                .as("below the shortest tool timeout of 5s").isEqualTo(4);
    }

    @Test
    void theInstanceConfigurationWins() {
        MockEnvironment environment = new MockEnvironment()
                .withProperty("spring.ai.mcp.server.name", "archrepo-prod")
                .withProperty("jeap.mcp.tools.get_system.timeout", "3s");

        postProcessor.postProcessEnvironment(environment, new SpringApplication());
        postProcessor.postProcessEnvironment(environment, new SpringApplication());

        assertThat(environment.getProperty("spring.ai.mcp.server.name")).isEqualTo("archrepo-prod");
        assertThat(environment.getProperty("jeap.mcp.tools.get_system.timeout")).isEqualTo("3s");
        assertThat(environment.getPropertySources().stream()
                .filter(source -> source.getName().equals(ArchRepoMcpEnvironmentPostProcessor.PROPERTY_SOURCE_NAME)))
                .as("added once").hasSize(1);
    }
}
