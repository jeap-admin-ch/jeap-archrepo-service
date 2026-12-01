package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.restapi.RestApi;

import java.util.UUID;

/**
 * Identifies a REST endpoint.
 *
 * @param id     stable id of the REST endpoint
 * @param method HTTP method, upper case
 * @param path   path, with its variables in braces
 */
public record RestApiReference(UUID id, String method, String path) {

    static RestApiReference of(RestApi restApi) {
        return restApi == null ? null : new RestApiReference(restApi.getId(), restApi.getMethod(), restApi.getPath());
    }
}
