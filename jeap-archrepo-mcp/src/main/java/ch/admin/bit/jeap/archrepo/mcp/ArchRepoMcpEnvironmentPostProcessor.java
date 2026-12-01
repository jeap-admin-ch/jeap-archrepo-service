package ch.admin.bit.jeap.archrepo.mcp;

import ch.admin.bit.jeap.archrepo.mcp.tools.ArchRepoMcpTools;
import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Contributes the MCP server defaults of the Architecture Repository with the lowest precedence, so an instance can
 * still override each of them. This is done as an environment post processor rather than a {@code @PropertySource}
 * because Spring AI selects its transport auto-configuration by a condition on
 * {@code spring.ai.mcp.server.protocol}, which is evaluated before a {@code @PropertySource} would be loaded.
 */
public class ArchRepoMcpEnvironmentPostProcessor implements EnvironmentPostProcessor {

    static final String PROPERTY_SOURCE_NAME = "archrepoMcpDefaults";

    static final String SERVER_NAME = "archrepo";

    private static final String INSTRUCTIONS = """
            Architecture Repository: the architecture model of the application landscape, i.e. the systems, their \
            components (backend services, frontends, gateways, mobile apps, self-contained systems) and the teams \
            owning them, continuously imported from the deployment log, runtime metrics and other sources. Use \
            find_systems to search the systems by name, alias, description, team or component name, get_system for \
            one system with its components, and get_component for the details of one component. Systems and \
            components have a stable id (UUID) that can be passed instead of the name in later calls. \
            source.modelUpdatedAt tells when the model was last updated from its sources.""";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (!environment.getPropertySources().contains(PROPERTY_SOURCE_NAME)) {
            environment.getPropertySources().addLast(new MapPropertySource(PROPERTY_SOURCE_NAME, defaults()));
        }
    }

    static Map<String, Object> defaults() {
        Map<String, Object> defaults = new LinkedHashMap<>();
        defaults.put("spring.ai.mcp.server.name", SERVER_NAME);
        String version = ArchRepoMcpEnvironmentPostProcessor.class.getPackage().getImplementationVersion();
        if (version != null) {
            defaults.put("spring.ai.mcp.server.version", version);
        }
        defaults.put("spring.ai.mcp.server.instructions", INSTRUCTIONS);
        // The jEAP MCP starter only supports a SYNC, STATELESS server
        defaults.put("spring.ai.mcp.server.type", "SYNC");
        defaults.put("spring.ai.mcp.server.protocol", "STATELESS");
        defaults.put("spring.ai.mcp.server.stateless.mcp-endpoint", "/mcp");
        defaults.put("spring.ai.mcp.server.annotation-scanner.enabled", "true");
        // Open for now: requests without a token reach the endpoint, and the tools permit every caller (McpAccess).
        // They serve no more than the public GET /api/model. Set to false to require the role of the docs API.
        defaults.put("jeap.mcp.security.anonymous-access", "true");
        // Only tools are offered
        defaults.put("spring.ai.mcp.server.capabilities.resource", "false");
        defaults.put("spring.ai.mcp.server.capabilities.prompt", "false");
        defaults.put("spring.ai.mcp.server.capabilities.completion", "false");
        defaults.put("jeap.mcp.tools." + ArchRepoMcpTools.FIND_SYSTEMS + ".timeout", "10s");
        defaults.put("jeap.mcp.tools." + ArchRepoMcpTools.GET_SYSTEM + ".timeout", "5s");
        defaults.put("jeap.mcp.tools." + ArchRepoMcpTools.GET_COMPONENT + ".timeout", "5s");
        // Each tool call holds a database connection; stay well below the connection pool (10 by default) shared
        // with the REST API and the model update, which holds one for the whole import
        defaults.put("jeap.mcp.limits.max-concurrent-calls", "4");
        defaults.put("jeap.mcp.tools." + ArchRepoMcpTools.FIND_SYSTEMS + ".max-concurrent-calls", "2");
        // Below the tool timeouts, so the database cancels a slow query before the starter gives up on the call
        defaults.put("jeap.archrepo.mcp.query-timeout-seconds", "4");
        return defaults;
    }
}
