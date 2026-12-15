package com.vector.api.handlers;

import com.vector.api.http.ApiRequest;
import com.vector.api.http.BadRequest;
import com.vector.model.Role;
import com.vector.service.ProfileId;
import com.vector.service.VectorService;

/** Shared helpers for handler classes. */
abstract class Handlers {
    protected final VectorService service;

    protected Handlers(VectorService service) {
        this.service = service;
    }

    protected static ProfileId profileId(ApiRequest req) {
        return ProfileId.parse(req.param("profileId"));
    }

    protected Role role(String id) {
        return service.role(id);
    }

    protected static VectorService.AssessmentMode mode(String text) {
        if (text == null || text.equals("full")) {
            return VectorService.AssessmentMode.FULL;
        }
        if (text.equals("skills")) {
            return VectorService.AssessmentMode.SKILLS;
        }
        throw new BadRequest("invalid_mode", "Mode must be 'full' or 'skills'");
    }

    protected static int index(String text) {
        if (text == null || !text.matches("\\d{1,3}")) {
            throw new BadRequest("invalid_index", "Criterion index must be a small whole number");
        }
        return Integer.parseInt(text);
    }
}
