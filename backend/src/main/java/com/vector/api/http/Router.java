package com.vector.api.http;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Matches method and path to a handler. Patterns are literal segments and
 * {name} placeholders, e.g. {@code /api/v1/profiles/{id}}. Path segments are
 * percent-decoded before matching; placeholders accept any single segment and
 * the handler's service call validates it.
 */
public class Router {
    private record Route(String method, String[] segments, ApiHandler handler, String bodyType) {
    }

    /** Result of matching: either a handler with parameters, or the methods allowed on the path. */
    public record Match(ApiHandler handler, Map<String, String> params, String bodyType, Set<String> allowed) {
        public boolean found() {
            return handler != null;
        }
    }

    private final List<Route> routes = new ArrayList<>();

    /** Registers a route whose request body (if any) must be JSON. */
    public Router add(String method, String pattern, ApiHandler handler) {
        return add(method, pattern, "application/json", handler);
    }

    /** Registers a route; {@code bodyType} is the required request content type, or null for none. */
    public Router add(String method, String pattern, String bodyType, ApiHandler handler) {
        routes.add(new Route(method, split(pattern), handler, bodyType));
        return this;
    }

    public Optional<Match> match(String method, List<String> pathSegments) {
        Set<String> allowed = new LinkedHashSet<>();
        for (Route r : routes) {
            Map<String, String> params = matchSegments(r.segments, pathSegments);
            if (params == null) {
                continue;
            }
            if (r.method.equals(method)) {
                return Optional.of(new Match(r.handler, params, r.bodyType, Set.of()));
            }
            allowed.add(r.method);
        }
        return allowed.isEmpty() ? Optional.empty() : Optional.of(new Match(null, Map.of(), null, allowed));
    }

    private static Map<String, String> matchSegments(String[] pattern, List<String> path) {
        if (pattern.length != path.size()) {
            return null;
        }
        Map<String, String> params = new LinkedHashMap<>();
        for (int i = 0; i < pattern.length; i++) {
            String p = pattern[i];
            if (p.startsWith("{") && p.endsWith("}")) {
                params.put(p.substring(1, p.length() - 1), path.get(i));
            } else if (!p.equals(path.get(i))) {
                return null;
            }
        }
        return params;
    }

    private static String[] split(String pattern) {
        return pattern.replaceAll("^/+|/+$", "").split("/");
    }
}
