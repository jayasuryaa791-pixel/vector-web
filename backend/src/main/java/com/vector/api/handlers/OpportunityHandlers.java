package com.vector.api.handlers;

import com.vector.api.http.ApiResponse;
import com.vector.api.http.JsonBody;
import com.vector.api.http.Router;
import com.vector.api.mapper.Dto;
import com.vector.model.Role;
import com.vector.model.Student;
import com.vector.service.ProfileId;
import com.vector.service.VectorService;

import java.util.Set;

import static com.vector.api.mapper.Dto.obj;

/** Verified programmes, listings, saving, and market notes. */
public class OpportunityHandlers extends Handlers {

    public OpportunityHandlers(VectorService service) {
        super(service);
    }

    public void register(Router r) {
        r.add("GET", "/api/v1/opportunities", req -> {
            Student s = req.queryParam("profileId").map(p -> service.profile(ProfileId.parse(p))).orElse(null);
            VectorService.OpportunityView v = service.opportunities(req.queryFlag("includeDemo"));
            return ApiResponse.ok(obj(
                    "liveJobFeed", false,
                    "verified", v.verified().stream().map(o -> Dto.opportunity(o, s, this::role)).toList(),
                    "listings", v.listings().stream().map(o -> Dto.opportunity(o, s, this::role)).toList(),
                    "dataset", Dto.dataset(v.dataset()),
                    "listingsAreDemo", v.listingsAreDemo(),
                    "demoIncluded", v.demoIncluded()));
        });
        r.add("PUT", "/api/v1/profiles/{profileId}/saved/{opportunityId}", req -> {
            boolean saved = JsonBody.parse(req, Set.of("saved")).requiredBoolean("saved");
            Student s = service.setSaved(profileId(req), req.param("opportunityId"), saved);
            return ApiResponse.ok(obj("opportunityId", req.param("opportunityId"), "saved", s.isSaved(req.param("opportunityId"))));
        });
        r.add("GET", "/api/v1/market", req -> {
            VectorService.MarketView m = service.market(req.queryFlag("demo"));
            Object stats = m.meaningful() ? Dto.statistics(m.insights(), false)
                    : m.demoPreview() ? Dto.statistics(m.insights(), true) : null;
            return ApiResponse.ok(obj(
                    "meaningful", m.meaningful(),
                    "demoPreview", m.demoPreview(),
                    "dataset", Dto.dataset(m.dataset()),
                    "statistics", stats,
                    "message", m.meaningful() ? null
                            : "No market statistics: Vector has no live hiring data and does not present demo numbers as market facts.",
                    "editorialDemand", m.roles().stream().map((Role x) -> obj("role", Dto.roleSummary(x),
                            "code", x.getDemand().name(), "label", x.getDemand().getLabel())).toList(),
                    "editorialNote", "A judgement by the app's authors, not a statistic. It counts for 5% of a match."));
        });
    }
}
