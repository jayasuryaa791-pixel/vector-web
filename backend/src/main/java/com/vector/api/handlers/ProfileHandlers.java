package com.vector.api.handlers;

import com.vector.api.http.ApiResponse;
import com.vector.api.http.BadRequest;
import com.vector.api.http.JsonBody;
import com.vector.api.http.Router;
import com.vector.api.mapper.Dto;
import com.vector.assessment.Assessment;
import com.vector.model.Student;
import com.vector.service.ProfileId;
import com.vector.service.VectorService;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.vector.api.mapper.Dto.obj;

/** Profiles, the assessment and recommendations. */
public class ProfileHandlers extends Handlers {
    private static final int MAX_INDEXES_PER_ANSWER = 10;


    public ProfileHandlers(VectorService service) {
        super(service);
    }

    public void register(Router r) {
        r.add("POST", "/api/v1/profiles", req -> {
            JsonBody b = JsonBody.parse(req, Set.of("name", "branch", "semester"));
            VectorService.CreatedProfile c = service.createProfile(b.requiredString("name"), b.requiredString("branch"),
                    b.integer("semester").orElse(null));
            return ApiResponse.created(profile(c.id(), c.student()));
        });
        r.add("GET", "/api/v1/profiles/{profileId}", req -> {
            ProfileId id = profileId(req);
            return ApiResponse.ok(profile(id, service.profile(id)));
        });
        r.add("PATCH", "/api/v1/profiles/{profileId}", req -> {
            ProfileId id = profileId(req);
            JsonBody b = JsonBody.parse(req, Set.of("name", "branch", "semester", "weeklyHours"));
            Student s = service.updateProfile(id, new VectorService.ProfileUpdate(b.string("name").orElse(null),
                    b.string("branch").orElse(null), b.integer("semester").orElse(null), b.integer("weeklyHours").orElse(null)));
            return ApiResponse.ok(profile(id, s));
        });
        r.add("GET", "/api/v1/profiles/{profileId}/assessment", req -> {
            ProfileId id = profileId(req);
            VectorService.AssessmentMode mode = mode(req.queryParam("mode").orElse(null));
            Assessment a = service.assessment(id, mode);
            List<Object> qs = new ArrayList<>();
            for (int i = 0; i < a.size(); i++) {
                qs.add(Dto.question(a.get(i)));
            }
            return ApiResponse.ok(obj("mode", mode.name().toLowerCase(), "count", a.size(), "questions", qs,
                    "notice", "A short questionnaire cannot measure aptitude or decide a career. Treat results as a starting point."));
        });
        r.add("POST", "/api/v1/profiles/{profileId}/assessment", req -> {
            ProfileId id = profileId(req);
            JsonBody b = JsonBody.parse(req, Set.of("mode", "answers"));
            VectorService.AssessmentMode mode = mode(b.string("mode").orElse(null));
            Map<String, List<Integer>> answers = new LinkedHashMap<>();
            for (Map.Entry<String, Object> e : b.requiredObject("answers").entrySet()) {
                answers.put(e.getKey(), optionIndexes(e.getKey(), e.getValue()));
            }
            Student s = service.submitAnswers(id, mode, answers);
            Map<String, Object> out = obj("profile", profile(id, s));
            if (mode == VectorService.AssessmentMode.FULL) {
                out.put("recommendations", service.recommendations(id).stream().map(Dto::match).toList());
            }
            return ApiResponse.ok(out);
        });
        r.add("GET", "/api/v1/profiles/{profileId}/recommendations", req -> {
            ProfileId id = profileId(req);
            Student s = service.profile(id);
            return ApiResponse.ok(obj("assessed", s.hasAssessment(),
                    "assessedOn", s.getAssessedOn().map(Object::toString).orElse(null),
                    "recommendations", service.recommendations(id).stream().map(Dto::match).toList()));
        });
    }

    private Map<String, Object> profile(ProfileId id, Student s) {
        return Dto.profile(id, s, service.library());
    }

    /** An answer is one option index, or an array of indexes for a multi-choice question. */
    private static List<Integer> optionIndexes(String questionId, Object value) {
        List<Object> raw = value instanceof List<?> list ? new ArrayList<>(list) : List.of(value == null ? "" : value);
        if (raw.isEmpty() || raw.size() > MAX_INDEXES_PER_ANSWER) {
            throw new BadRequest("invalid_answer", "Answer for '" + questionId + "' must be an option index or a short array of them");
        }
        List<Integer> out = new ArrayList<>();
        for (Object o : raw) {
            if (!(o instanceof Long l) || l < 0 || l > 100) {
                throw new BadRequest("invalid_answer", "Answer for '" + questionId + "' must be an option index or a short array of them");
            }
            out.add(l.intValue());
        }
        return out;
    }
}
