package com.vector.api.handlers;

import com.vector.api.http.ApiResponse;
import com.vector.api.http.JsonBody;
import com.vector.api.http.Router;
import com.vector.api.mapper.Dto;
import com.vector.model.Student;
import com.vector.service.ProfileId;
import com.vector.service.VectorService;

import java.util.Map;
import java.util.Set;

import static com.vector.api.mapper.Dto.obj;

/** Followed roadmaps, adapted plans and progress. */
public class RoadmapHandlers extends Handlers {

    public RoadmapHandlers(VectorService service) {
        super(service);
    }

    public void register(Router r) {
        r.add("GET", "/api/v1/profiles/{profileId}/roadmaps", req -> ApiResponse.ok(list(service.profile(profileId(req)))));
        r.add("POST", "/api/v1/profiles/{profileId}/roadmaps", req -> {
            JsonBody b = JsonBody.parse(req, Set.of("roleId"));
            return ApiResponse.ok(list(service.follow(profileId(req), b.requiredString("roleId"))));
        });
        r.add("DELETE", "/api/v1/profiles/{profileId}/roadmaps/{roleId}", null,
                req -> ApiResponse.ok(list(service.unfollow(profileId(req), req.param("roleId")))));
        r.add("GET", "/api/v1/profiles/{profileId}/roadmaps/{roleId}", req -> {
            ProfileId id = profileId(req);
            Student s = service.profile(id);
            return ApiResponse.ok(Dto.roadmap(service.roadmap(s, role(req.param("roleId"))), s, service.library()));
        });
        r.add("PUT", "/api/v1/profiles/{profileId}/stages/{stageId}", req -> {
            boolean done = JsonBody.parse(req, Set.of("done")).requiredBoolean("done");
            Student s = service.setStageDone(profileId(req), req.param("stageId"), done);
            return ApiResponse.ok(obj("stageId", req.param("stageId"), "done", s.isStageDone(req.param("stageId"))));
        });
        r.add("PUT", "/api/v1/profiles/{profileId}/criteria/{stageId}/{index}", req -> {
            boolean ticked = JsonBody.parse(req, Set.of("ticked")).requiredBoolean("ticked");
            int index = index(req.param("index"));
            service.setCriterion(profileId(req), req.param("stageId"), index, ticked);
            return ApiResponse.ok(obj("stageId", req.param("stageId"), "index", index, "ticked", ticked));
        });
        r.add("POST", "/api/v1/profiles/{profileId}/resources/{resourceId}/opened", null, req -> {
            ProfileId id = profileId(req);
            Student s = service.resourceOpened(id, req.param("resourceId"));
            return ApiResponse.ok(obj("recentResources", Dto.profile(id, s, service.library()).get("recentResources")));
        });
    }

    private Map<String, Object> list(Student s) {
        return obj("max", Student.MAX_TRACKED_ROLES, "roadmaps", s.getTrackedRoles().stream()
                .map(rid -> Dto.roadmapSummary(service.roadmap(s, role(rid)))).toList());
    }
}
