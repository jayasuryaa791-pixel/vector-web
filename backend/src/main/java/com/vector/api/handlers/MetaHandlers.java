package com.vector.api.handlers;

import com.vector.AppInfo;
import com.vector.api.http.ApiResponse;
import com.vector.api.http.Router;
import com.vector.model.Branch;
import com.vector.model.Domain;
import com.vector.model.SkillArea;
import com.vector.model.WorkTrait;
import com.vector.roadmap.RoadmapLibrary;
import com.vector.service.VectorService;

import java.util.Arrays;

import static com.vector.api.mapper.Dto.obj;

/** Health and reference data used to label the UI. */
public class MetaHandlers extends Handlers {
    public static final String API_VERSION = "1";

    public MetaHandlers(VectorService service) {
        super(service);
    }

    public void register(Router r) {
        r.add("GET", "/api/v1/health", req -> ApiResponse.ok(obj("status", "ok", "app", AppInfo.NAME,
                "apiVersion", API_VERSION)));
        r.add("GET", "/api/v1/meta", req -> ApiResponse.ok(obj(
                "app", obj("name", AppInfo.NAME, "tagline", AppInfo.TAGLINE, "apiVersion", API_VERSION),
                "branches", Arrays.stream(Branch.values()).map(com.vector.api.mapper.Dto::branch).toList(),
                "domains", Arrays.stream(Domain.values()).map(com.vector.api.mapper.Dto::domain).toList(),
                "skillAreas", SkillArea.assessed().stream().map(com.vector.api.mapper.Dto::skillArea).toList(),
                "workTraits", Arrays.stream(WorkTrait.values()).map(com.vector.api.mapper.Dto::trait).toList(),
                "resourcesVerifiedOn", RoadmapLibrary.VERIFIED_ON.toString(),
                "curatorEnabled", service.curatorEnabled(),
                "prototype", obj("authentication", "none: a random profile id kept in the browser",
                        "storage", "local JSON files on the server",
                        "suitableForPublicDeployment", false))));
    }
}
