// Types for the Vector Java API v1. They mirror backend/API.md exactly.
// The frontend never computes scores: every number here comes from the server.

export interface Coded { code: string; label: string }
export interface Branch { code: string; label: string; fullName: string; computing: boolean }
export interface DomainRef { code: string; label: string }
export interface RoleSummary { id: string; title: string; domain: DomainRef }

export interface Meta {
  app: { name: string; tagline: string; apiVersion: string };
  branches: Branch[];
  domains: (DomainRef & { description: string })[];
  skillAreas: (Coded & { anchors: string[] })[];
  workTraits: Coded[];
  resourcesVerifiedOn: string;
  curatorEnabled: boolean;
  prototype: { authentication: string; storage: string; suitableForPublicDeployment: boolean };
}

export interface Profile {
  id: string; name: string; branch: Branch; semester: number; weeklyHours: number;
  hasAssessment: boolean; assessedOn: string | null; hasSkillCheck: boolean;
  skills: Record<string, number>; traits: Record<string, number>;
  trackedRoles: string[]; savedOpportunities: string[];
  recentResources: { id: string; title: string; url: string }[];
}

export interface Question {
  id: string; type: string; category: string; prompt: string; hint: string;
  options: { index: number; text: string }[];
  /** How many options may be chosen (1 for most questions). */
  maxChoices?: number;
  /** Index of an option that must be chosen on its own, such as "None of these stood out". */
  exclusiveOption?: number | null;
}
/** One option index, or several for a multi-choice question. */
export type Answer = number | number[];
export interface QuestionSet { mode: 'full' | 'skills'; count: number; questions: Question[]; notice: string }

export interface SkillGap { area: Coded; have: number; need: number; stage: string | null }
export interface Match {
  role: RoleSummary; score: number; band: Coded;
  confidence: Coded & { advice: string; reason: string };
  reasons: string[]; concerns: string[]; gaps: SkillGap[]; readiness: number; alternatives: RoleSummary[];
}
export interface Recommendations { assessed: boolean; assessedOn: string | null; recommendations: Match[] }

export interface RoleDetail extends RoleSummary {
  summary: string; dayInLife: string; responsibilities: string[];
  skills: { name: string; level: number; levelLabel: string }[];
  skillTargets: Record<string, number>; traits: Record<string, number>;
  related: RoleSummary[]; entryTitles: string[]; employers: string[]; employersNote: string;
  demand: Coded & { note: string }; branches: string[];
  subjects: { id: string; name: string; semester: number; usage: string }[];
  match?: Match | null; gaps?: SkillGap[];
}

export interface Resource {
  id: string; title: string; provider: string; url: string; type: Coded; cost: Coded; note: string; verifiedOn: string;
}
export interface Stage {
  id: string; title: string; status: Coded; startWeek: number; endWeek: number; whenLabel: string;
  hours: number; optional: boolean; area: Coded & { assessed: boolean }; level: number;
  prerequisites: { id: string; title: string }[]; missingPrerequisites: string[]; adaptationNote: string;
  concepts: string[]; exercises: string[]; project: string; deliverable: string;
  criteria: { index: number; text: string; ticked: boolean }[]; criteriaTicked: number;
  careerLink: string; vtuLink: string; resources: Resource[];
}
export interface Roadmap {
  role: RoleSummary; tracked: boolean; weeklyHours: number; remainingHours: number; optionalHours: number;
  weeksNeeded: number; weeksUntilGraduation: number; finishLabel: string; fitsBeforeGraduation: boolean;
  hoursNeededToFinishInTime: number; progress: number; finishedCount: number; stageCount: number;
  currentStageId: string | null; notes: string[]; resourcesVerifiedOn: string; stages: Stage[];
}
export interface RoadmapSummary {
  role: RoleSummary; progress: number; finishedCount: number; stageCount: number; weeksNeeded: number;
  current: { id: string; title: string; whenLabel: string; firstResource: string } | null;
}
export interface RoadmapList { max: number; roadmaps: RoadmapSummary[] }

export interface RoleListItem extends RoleSummary { summary: string; related: string[] }

export interface Opportunity {
  id: string; kind: string; title: string; organisation: string; general: boolean; role: RoleSummary | null;
  detail: string; requirement: string; location: string; mode: string; skills: string[]; window: string; postedOn: string | null;
  origin: Coded & { explanation: string };
  provenance: { sourceName: string; applyUrl: string | null; eligibility: string; deadline: string; verifiedOn: string | null };
  forYou?: { eligible: boolean; reason: string; saved: boolean };
}
export interface Dataset { label: string; asOf: string | null; demo: boolean; note: string }
export interface OpportunityList {
  liveJobFeed: boolean; verified: Opportunity[]; listings: Opportunity[]; dataset: Dataset; listingsAreDemo: boolean; demoIncluded: boolean;
}
export interface CountRow { label: string; count: number }
export interface Market {
  meaningful: boolean; demoPreview: boolean; dataset: Dataset; message: string | null;
  statistics: null | { demo: boolean; total: number; rolesRepresented: number; flexibleSharePercent: number;
    listingsByRole: CountRow[]; topSkills: CountRow[]; byKind: CountRow[] };
  editorialDemand: { role: RoleSummary; code: string; label: string }[]; editorialNote: string;
}
export interface SubjectInfo { id: string; name: string; semester: number; summary: string; roles: { role: RoleSummary; usage: string }[] }
export interface ImportOutcome { applied: boolean; imported: number; problems: string[] }
