package ch.admin.bit.jeap.archrepo.mcp.tools;

import ch.admin.bit.jeap.archrepo.metamodel.restapi.OpenApiSpec;

/**
 * The OpenAPI spec a component pushed, without its content.
 *
 * @param version   version of the API the spec describes
 * @param serverUrl server URL named in the spec
 */
public record OpenApiReference(String version, String serverUrl) {

    static OpenApiReference of(OpenApiSpec spec) {
        return spec == null ? null : new OpenApiReference(spec.getVersion(), spec.getServerUrl());
    }
}
