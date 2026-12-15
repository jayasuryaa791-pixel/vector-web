package com.vector.api.http;

import java.util.Map;
import java.util.Optional;

/**
 * A server-neutral HTTP request. Handlers see only this, never the JDK server
 * or Spring types, so the server underneath can be swapped.
 */
public record ApiRequest(String method, String path, Map<String, String> pathParams,
                         Map<String, String> query, Map<String, String> headers, String body) {

    public ApiRequest {
        pathParams = Map.copyOf(pathParams);
        query = Map.copyOf(query);
        headers = Map.copyOf(headers);
        body = body == null ? "" : body;
    }

    public String param(String name) {
        String v = pathParams.get(name);
        if (v == null) {
            throw new IllegalStateException("Route has no path parameter " + name);
        }
        return v;
    }

    public Optional<String> queryParam(String name) {
        return Optional.ofNullable(query.get(name));
    }

    /** Header lookup; names are stored in lower case. */
    public Optional<String> header(String name) {
        return Optional.ofNullable(headers.get(name.toLowerCase(java.util.Locale.ROOT)));
    }

    /** Parses an optional boolean query parameter, accepting only "true" or "false". */
    public boolean queryFlag(String name) {
        String v = query.get(name);
        if (v == null) {
            return false;
        }
        if (v.equals("true")) {
            return true;
        }
        if (v.equals("false")) {
            return false;
        }
        throw new BadRequest("invalid_query", "Query parameter '" + name + "' must be true or false");
    }
}
