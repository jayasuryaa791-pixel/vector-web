package com.vector.data;

import com.vector.model.Opportunity;
import com.vector.model.Origin;
import com.vector.model.Programme;
import com.vector.model.Provenance;
import com.vector.model.WorkMode;

import java.time.LocalDate;
import java.util.List;

/**
 * Real, recurring programmes, each checked on its official page on {@link #CHECKED}.
 * Only what the page stated is recorded. Where a page did not show dates, the
 * listing says so instead of guessing. These are programmes, not job postings:
 * the app has no live job feed.
 */
public final class VerifiedProgrammes {
    public static final LocalDate CHECKED = LocalDate.of(2026, 12, 15);

    private VerifiedProgrammes() {
    }

    private static Provenance src(String name, String url, String eligibility, String deadline) {
        return new Provenance(Origin.VERIFIED, name, url, eligibility, deadline, CHECKED);
    }

    public static List<Opportunity> create() {
        return List.of(
                new Programme("v-gsoc", "Google Summer of Code 2027", "Google", "", WorkMode.REMOTE,
                        List.of("Git", "One programming language", "Open source"), "Open source",
                        "12+ week mentored open-source project. Google pays a stipend to contributors who pass their evaluations.", 3)
                        .withProvenance(src("GSoC official site and programme timeline",
                                "https://summerofcode.withgoogle.com/",
                                "18 or older at registration; a student or an open-source beginner; eligible to work in your country of residence. Full rules in the GSoC FAQ.",
                                "Contributor applications: 15–30 March 2027 (18:00 UTC), per the official 2027 timeline. Accepted projects announced 29 April 2027.")),
                new Programme("v-outreachy", "Outreachy internships", "Software Freedom Conservancy", "", WorkMode.REMOTE,
                        List.of("Open source", "Programming, docs, design or data"), "Paid internship",
                        "Remote, paid 3-month open-source internships. The page states a total stipend of 7,000 USD.", 3)
                        .withProvenance(src("outreachy.org",
                                "https://www.outreachy.org/",
                                "For people who face under-representation, systemic bias or discrimination in the tech industry where they live. There is no fixed list of eligible groups.",
                                "Next application dates were not shown. The May 2026 round took applications on 6–13 February 2026, so watch the site early in the year.")),
                new Programme("v-lfx", "LFX Mentorship", "The Linux Foundation", "", WorkMode.REMOTE,
                        List.of("Git", "Open source", "Varies by project"), "Open source",
                        "12-week mentored terms on open-source projects. Many programmes pay a stipend in instalments, but not all do.", 3)
                        .withProvenance(src("mentorship.linuxfoundation.org",
                                "https://mentorship.linuxfoundation.org/",
                                "Set by each programme; each programme page lists its own requirements and stipend.",
                                "Term dates are set per programme and listed on each programme page.")),
                new Programme("v-mlh", "MLH Fellowship", "Major League Hacking", "", WorkMode.REMOTE,
                        List.of("Git", "Software engineering basics"), "Fellowship",
                        "12-week remote programme contributing to open source with mentors. Tracks: Software Engineering, Production Engineering, Web3. Includes an educational stipend.", 4)
                        .withProvenance(src("fellowship.mlh.com",
                                "https://fellowship.mlh.com/",
                                "The page we checked did not list eligibility requirements. Read the application form for details.",
                                "No dates were shown; the page invites applications for upcoming start dates.")),
                new Programme("v-icpc", "ICPC (International Collegiate Programming Contest)", "ICPC Foundation", "backend", WorkMode.HYBRID,
                        List.of("Data structures & algorithms", "C++ or Java", "Teamwork"), "Contest",
                        "Algorithmic programming contest for university teams of three, with regional rounds leading to a world final.", 2)
                        .withProvenance(src("icpc.global",
                                "https://icpc.global/",
                                "Teams of three college students representing their university. See the official rules for enrolment and age limits.",
                                "Dates are announced per regional contest; none were shown on the main page.")),
                new Programme("v-hacktoberfest", "Hacktoberfest", "DigitalOcean and partners", "", WorkMode.HYBRID,
                        List.of("Git", "Open source"), "Event",
                        "Month-long open-source event held every October, online and at in-person meetups.", 1)
                        .withProvenance(src("hacktoberfest.com",
                                "https://hacktoberfest.com/",
                                "Open to anyone who wants to contribute.",
                                "The 2026 edition ended on 31 October 2026. The event runs each October.")),
                new Programme("v-kaggle", "Kaggle competitions", "Kaggle", "ml-engineer", WorkMode.REMOTE,
                        List.of("Python", "pandas", "Machine learning"), "Competition",
                        "Data science and machine learning competitions running throughout the year, from beginner 'Getting Started' contests to prize competitions.", 3)
                        .withProvenance(src("kaggle.com/competitions",
                                "https://www.kaggle.com/competitions",
                                "Anyone with a Kaggle account; each competition sets its own rules.",
                                "Each competition shows its own deadline; several are always open.")),
                new Programme("v-sih", "Smart India Hackathon", "Government of India", "", WorkMode.HYBRID,
                        List.of("Problem solving", "Prototyping", "Teamwork"), "Hackathon",
                        "National hackathon held annually since 2017, where student teams build solutions to problem statements from ministries and industry.", 2)
                        .withProvenance(src("sih.gov.in",
                                "https://www.sih.gov.in/",
                                "SIH Senior is for regular students at higher-education institutions.",
                                "Not verified: on 15 Dec 2026 the official site still showed SIH 2022 details, so current dates could not be confirmed."))
        );
    }
}
