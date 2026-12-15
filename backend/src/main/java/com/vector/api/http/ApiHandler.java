package com.vector.api.http;

/** Handles one route. Throws service exceptions or {@link BadRequest}; the adapter turns them into error responses. */
@FunctionalInterface
public interface ApiHandler {
    ApiResponse handle(ApiRequest request);
}
