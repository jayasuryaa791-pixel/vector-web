package com.vector.api.handlers;

import com.vector.api.http.ApiResponse;
import com.vector.api.http.Router;
import com.vector.api.mapper.Dto;
import com.vector.model.Role;
import com.vector.service.ProfileId;
import com.vector.service.VectorService;

import java.util.Map;
import java.util.Optional;

import static com.vector.api.mapper.Dto.obj;

/** Roles and the subject-to-role map. */
public class RoleHandlers extends Handlers {

    public RoleHandlers(VectorService service) {
        super(service);
    }

    public void register(Router r) {
        r.add("GET", "/api/v1/roles", req -> ApiResponse.ok(obj("roles", service.roles().stream()
                .map(x -> {
                    Map<String, Object> m = Dto.roleSummary(x);
                    m.put("summary", x.getSummary());
                    m.put("related", x.getRelated());
                    return m;
                }).toList())));
        r.add("GET", "/api/v1/roles/{roleId}", req -> {
            Role role = role(req.param("roleId"));
            Map<String, Object> m = Dto.roleDetail(role, service.subjectsFeeding(role.getId()), this::role);
            Optional<String> pid = req.queryParam("profileId");
            if (pid.isPresent()) {
                ProfileId id = ProfileId.parse(pid.get());
                var s = service.profile(id);
                m.put("match", s.hasAssessment() ? Dto.match(service.matchFor(id, role)) : null);
                m.put("gaps", service.engine().gaps(s, role).stream().map(g -> obj(
                        "area", obj("code", g.area().name(), "label", g.area().getLabel()),
                        "have", g.have(), "need", g.need(), "stage", g.stageTitle().isEmpty() ? null : g.stageTitle())).toList());
            }
            return ApiResponse.ok(m);
        });
        r.add("GET", "/api/v1/subjects", req -> {
            String sem = req.queryParam("semester").orElse(null);
            Integer semester = null;
            if (sem != null) {
                if (!sem.matches("\\d{1,2}")) {
                    throw new com.vector.api.http.BadRequest("invalid_semester", "Semester must be a number from 1 to 8");
                }
                semester = Integer.parseInt(sem);
            }
            return ApiResponse.ok(obj("subjects", service.subjects(req.queryParam("branch").orElse(null), semester)
                    .stream().map(s -> Dto.subject(s, this::role)).toList()));
        });
    }
}
