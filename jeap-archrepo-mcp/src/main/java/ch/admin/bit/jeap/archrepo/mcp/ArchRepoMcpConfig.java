package ch.admin.bit.jeap.archrepo.mcp;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.core.env.Environment;

/**
 * Publishes the architecture model tools on the MCP endpoint of the jEAP MCP starter. Active as soon as this module
 * is on the classpath; the server defaults are contributed by {@link ArchRepoMcpEnvironmentPostProcessor}.
 */
@AutoConfiguration
@ComponentScan
class ArchRepoMcpConfig {

    ArchRepoMcpConfig(Environment environment) {
        SemanticAuthorizationCheck.verify(environment);
    }
}
