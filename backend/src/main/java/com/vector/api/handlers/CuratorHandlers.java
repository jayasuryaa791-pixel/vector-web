package com.vector.api.handlers;

import com.vector.api.http.ApiResponse;
import com.vector.api.http.Router;
import com.vector.service.VectorService;

import static com.vector.api.mapper.Dto.obj;

/**
 * PROTOTYPE curator actions, protected by a shared secret in the
 * X-Curator-Token header. The token is configured on the server only and is
 * never included in any response. Replace with real accounts before deployment.
 */
public class CuratorHandlers extends Handlers {
    public static final String TOKEN_HEADER = "X-Curator-Token";

    public CuratorHandlers(VectorService service) {
        super(service);
    }

    public void register(Router r) {
        r.add("POST", "/api/v1/curator/import", "text/csv", req -> {
            VectorService.ImportOutcome o = service.curatorImport(req.header(TOKEN_HEADER).orElse(null), req.body());
            return ApiResponse.ok(obj("applied", o.applied(), "imported", o.imported(), "problems", o.problems()));
        });
        r.add("POST", "/api/v1/curator/reset", null, req -> {
            service.curatorReset(req.header(TOKEN_HEADER).orElse(null));
            return ApiResponse.noContent();
        });
    }
}
