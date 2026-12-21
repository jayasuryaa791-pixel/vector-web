# Vector API v1

Base path: `/api/v1`. All bodies are UTF-8 JSON unless stated. Request bodies are limited to 1 MB.

**Errors** always look like `{"error": {"code": "...", "message": "..."}}`.

| Status | When |
|---|---|
| 400 | invalid input; codes like `invalid_json`, `unknown_field`, `invalid_type`, `invalid_profile_id`, `answers_mismatch` |
| 401 | curator token missing, wrong, or not configured |
| 404 | unknown route or missing resource |
| 405 | wrong method (an `Allow` header lists the methods that work) |
| 409 | conflicts, such as following a fourth roadmap |
| 413 | body too large |
| 415 | wrong `Content-Type` |
| 500 | generic server error; no internal details are sent |

**Request rules.** JSON bodies must be objects. Unknown fields are rejected. Numbers must be whole where an integer is expected.

**Identifiers.** A `profileId` is exactly 32 lowercase hex characters. Role, stage, resource and opportunity ids are lowercase slugs (`[a-z0-9][a-z0-9-]{0,63}`), checked against the catalog.

| Method | Path | Body | Success | Notes |
|---|---|---|---|---|
| GET | `/health` | | 200 | `{status, app, apiVersion}` |
| GET | `/meta` | | 200 | branches, domains, skill areas (with level descriptions), work traits, `resourcesVerifiedOn`, `curatorEnabled`, prototype notice |
| POST | `/profiles` | `{name, branch, semester}` | 201 | Returns the profile including its new `id`. `branch` is one of `CSE ISE AIML DS ECE EEE` |
| GET | `/profiles/{profileId}` | | 200 | Profile |
| PATCH | `/profiles/{profileId}` | any of `{name, branch, semester, weeklyHours}` | 200 | Updated profile |
| GET | `/profiles/{profileId}/assessment?mode=full\|skills` | | 200 | `{mode, count, questions:[{id, type, category, prompt, hint, options:[{index, text}], maxChoices, exclusiveOption}], notice}`. `full` has 8 questions (7 in semester 1, which has no subject question); `skills` is the separate skill check (7 skill areas plus weekly hours). `maxChoices` is 1 except for the subject question (`subjects-enjoyed`, up to 3); `exclusiveOption` is the index of "None of these stood out", which must be chosen alone, or null. **No answer weights are sent.** |
| POST | `/profiles/{profileId}/assessment` | `{mode?, answers:{questionId: optionIndex \| [optionIndex, ...]}}` | 200 | Every question must be answered exactly once. A multi-choice question takes an array of distinct indexes (1 to `maxChoices`); a single number or a one-item array is accepted for the others. Breaking these rules gives 400 `invalid_answer`. `full` returns `{profile, recommendations}` and keeps existing skill levels; `skills` returns `{profile}` and changes only skills and weekly hours |
| GET | `/profiles/{profileId}/recommendations` | | 200 | `{assessed, assessedOn, recommendations:[{role, score, band, confidence{code,label,advice,reason}, reasons, concerns, gaps[{area,have,need,stage}], readiness, alternatives}]}` |
| GET | `/roles` | | 200 | `{roles:[{id, title, domain, summary, related}]}` |
| GET | `/roles/{roleId}?profileId=` | | 200 | Full role profile. With `profileId`: adds `match` (null before the assessment) and `gaps` |
| GET | `/subjects?branch=&semester=` | | 200 | `{subjects:[{id, name, semester, summary, roles:[{role, usage}]}]}` |
| GET | `/profiles/{profileId}/roadmaps` | | 200 | `{max, roadmaps:[{role, progress, finishedCount, stageCount, weeksNeeded, current}]}` |
| POST | `/profiles/{profileId}/roadmaps` | `{roleId}` | 200 | Follow (idempotent); 409 beyond 3 |
| DELETE | `/profiles/{profileId}/roadmaps/{roleId}` | none | 200 | Unfollow; 404 if not followed |
| GET | `/profiles/{profileId}/roadmaps/{roleId}` | | 200 | Adapted plan: summary figures, `notes`, `currentStageId`, `stages:[{id, title, status, whenLabel, hours, area, level, prerequisites, missingPrerequisites, concepts, exercises, project, deliverable, criteria[{index,text,ticked}], careerLink, vtuLink, resources[{id,title,provider,url,type,cost,note,verifiedOn}]}]`. Works for roles not followed (`tracked: false`) |
| PUT | `/profiles/{profileId}/stages/{stageId}` | `{done}` | 200 | Stages are shared across roles |
| PUT | `/profiles/{profileId}/criteria/{stageId}/{index}` | `{ticked}` | 200 | 404 if the index is out of range |
| POST | `/profiles/{profileId}/resources/{resourceId}/opened` | none | 200 | `{recentResources}` |
| GET | `/opportunities?profileId=&includeDemo=false` | | 200 | `{liveJobFeed:false, verified, listings, dataset, listingsAreDemo, demoIncluded}`. Each item has `origin` (VERIFIED, IMPORTED or DEMO) and `provenance{sourceName, applyUrl, eligibility, deadline, verifiedOn}`; with a profile, it also has `forYou{eligible, reason, saved}`. Demo listings appear only with `includeDemo=true` |
| PUT | `/profiles/{profileId}/saved/{opportunityId}` | `{saved}` | 200 | |
| GET | `/market?demo=false` | | 200 | `statistics` is null unless a real snapshot is imported. With `demo=true` it holds demo numbers flagged `demo: true`. Always includes `editorialDemand` and `editorialNote` |
| POST | `/curator/import` | CSV text (`Content-Type: text/csv`), header `X-Curator-Token` | 200 | `{applied, imported, problems}`. If no row is valid, nothing is replaced |
| POST | `/curator/reset` | none, header `X-Curator-Token` | 204 | Back to hidden demo listings |
