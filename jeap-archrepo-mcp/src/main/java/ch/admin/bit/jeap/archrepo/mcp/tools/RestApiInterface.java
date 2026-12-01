package ch.admin.bit.jeap.archrepo.mcp.tools;

import java.util.UUID;

/**
 * A REST endpoint the subject provides.
 *
 * @param type     always {@code REST_API}
 * @param id       stable id of the REST endpoint
 * @param method   HTTP method, upper case
 * @param path     path, with its variables in braces
 * @param provider the component serving the endpoint
 * @param openApi  the OpenAPI spec the providing component pushed, if any
 */
public record RestApiInterface(InterfaceType type,
                               UUID id,
                               String method,
                               String path,
                               ComponentReference provider,
                               OpenApiReference openApi) implements InterfaceEntry {

    RestApiInterface(UUID id, String method, String path, ComponentReference provider, OpenApiReference openApi) {
        this(InterfaceType.REST_API, id, method, path, provider, openApi);
    }

    @Override
    public String sortKey() {
        return provider.name() + " " + path + " " + method;
    }
}
