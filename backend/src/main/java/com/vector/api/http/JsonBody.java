package com.vector.api.http;

import com.vector.json.Json;
import com.vector.json.JsonException;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Reads a JSON request body as an object with a fixed set of allowed fields.
 * Unknown fields, wrong types and malformed JSON are rejected with 400.
 */
public final class JsonBody {
    private final Map<String, Object> fields;

    private JsonBody(Map<String, Object> fields) {
        this.fields = fields;
    }

    public static JsonBody parse(ApiRequest req, Set<String> allowed) {
        if (req.body().isBlank()) {
            throw new BadRequest("missing_body", "A JSON object body is required");
        }
        Object v;
        try {
            v = Json.parse(req.body());
        } catch (JsonException e) {
            throw new BadRequest("invalid_json", "Body is not valid JSON: " + e.getMessage());
        }
        if (!(v instanceof Map<?, ?> m)) {
            throw new BadRequest("invalid_json", "Body must be a JSON object");
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> map = (Map<String, Object>) m;
        for (String k : map.keySet()) {
            if (!allowed.contains(k)) {
                throw new BadRequest("unknown_field", "Unknown field '" + k + "'");
            }
        }
        return new JsonBody(map);
    }

    public Optional<String> string(String key) {
        Object v = fields.get(key);
        if (v == null) {
            return Optional.empty();
        }
        if (!(v instanceof String s)) {
            throw new BadRequest("invalid_type", "Field '" + key + "' must be a string");
        }
        return Optional.of(s);
    }

    public Optional<Integer> integer(String key) {
        Object v = fields.get(key);
        if (v == null) {
            return Optional.empty();
        }
        if (!(v instanceof Long l) || l < Integer.MIN_VALUE || l > Integer.MAX_VALUE) {
            throw new BadRequest("invalid_type", "Field '" + key + "' must be a whole number");
        }
        return Optional.of(l.intValue());
    }

    public boolean requiredBoolean(String key) {
        Object v = fields.get(key);
        if (!(v instanceof Boolean b)) {
            throw new BadRequest("invalid_type", "Field '" + key + "' must be true or false");
        }
        return b;
    }

    public String requiredString(String key) {
        return string(key).orElseThrow(() -> new BadRequest("missing_field", "Field '" + key + "' is required"));
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> requiredObject(String key) {
        Object v = fields.get(key);
        if (!(v instanceof Map)) {
            throw new BadRequest("invalid_type", "Field '" + key + "' must be an object");
        }
        return (Map<String, Object>) v;
    }
}
