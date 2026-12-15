package com.vector.data;

import com.vector.model.FullTimeJob;
import com.vector.model.Hackathon;
import com.vector.model.Internship;
import com.vector.model.OpenSourceProgram;
import com.vector.model.Provenance;
import com.vector.model.Opportunity;
import com.vector.model.WorkMode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Reads an opportunity snapshot from a CSV file so the dataset can be refreshed
 * with real, dated listings. Bad rows are reported, never silently dropped.
 */
public class CsvOpportunityImporter {
    public static final List<String> COLUMNS = List.of(
            "kind", "title", "organisation", "role_id", "location", "mode",
            "skills", "window", "posted_on", "min_semester", "extra",
            "apply_url", "deadline", "eligibility", "source");

    public record Result(List<Opportunity> opportunities, List<String> problems, LocalDate latestPosting) {
    }

    private final Catalog catalog;

    public CsvOpportunityImporter(Catalog catalog) {
        this.catalog = catalog;
    }

    public Result read(Path file) throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        List<Opportunity> out = new ArrayList<>();
        List<String> problems = new ArrayList<>();
        LocalDate latest = null;
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            try {
                Opportunity o = create(parseLine(line), i + 1);
                out.add(o);
                if (o.getPostedOn() != null && (latest == null || o.getPostedOn().isAfter(latest))) {
                    latest = o.getPostedOn();
                }
            } catch (RuntimeException e) {
                problems.add("Line " + (i + 1) + ": " + e.getMessage());
            }
        }
        return new Result(out, problems, latest);
    }

    private Opportunity create(List<String> f, int line) {
        if (f.size() < 9) {
            throw new IllegalArgumentException("expected at least 9 columns, found " + f.size());
        }
        String kind = f.get(0).trim().toLowerCase();
        String title = required(f.get(1), "title");
        String org = required(f.get(2), "organisation");
        String roleId = f.get(3).trim();
        if (!roleId.isEmpty() && catalog.findRole(roleId).isEmpty()) {
            throw new IllegalArgumentException("unknown role_id '" + roleId + "'");
        }
        String location = f.get(4).trim();
        WorkMode mode = WorkMode.parse(f.get(5));
        List<String> skills = Arrays.stream(f.get(6).split(";")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        String window = f.get(7).trim();
        LocalDate posted = parseDate(f.get(8));
        int minSem = f.size() > 9 ? parseInt(f.get(9), 1) : 1;
        String extra = f.size() > 10 ? f.get(10).trim() : "";
        String id = "imp-" + line;
        String url = f.size() > 11 ? f.get(11).trim() : "";
        String deadline = f.size() > 12 ? f.get(12).trim() : "";
        String eligibility = f.size() > 13 ? f.get(13).trim() : "";
        String source = f.size() > 14 ? f.get(14).trim() : "";
        Provenance prov = Provenance.imported(source.isEmpty() ? "Imported snapshot" : source,
                url.isEmpty() ? null : url, eligibility, deadline.isEmpty() ? window : deadline, posted);
        return build(kind, id, title, org, roleId, location, mode, skills, window, posted, minSem, extra)
                .withProvenance(prov);
    }

    private static Opportunity build(String kind, String id, String title, String org, String roleId, String location,
                                     WorkMode mode, List<String> skills, String window, LocalDate posted,
                                     int minSem, String extra) {
        return switch (kind) {
            case "internship" -> new Internship(id, title, org, roleId, location, mode, skills, window, posted,
                    false, minSem, parseInt(extra, 3));
            case "job", "full-time", "fulltime" -> new FullTimeJob(id, title, org, roleId, location, mode, skills,
                    window, posted, false, parseInt(extra, 0));
            case "hackathon" -> new Hackathon(id, title, org, roleId, location, mode, skills, window, posted,
                    false, minSem, parseInt(extra, 4));
            case "open-source", "opensource", "program" -> new OpenSourceProgram(id, title, org, roleId, location,
                    mode, skills, window, posted, false, minSem, extra.equalsIgnoreCase("stipend"));
            default -> throw new IllegalArgumentException("unknown kind '" + kind
                    + "' (use internship, job, hackathon or open-source)");
        };
    }

    private static String required(String v, String name) {
        if (v == null || v.isBlank()) {
            throw new IllegalArgumentException(name + " is empty");
        }
        return v.trim();
    }

    private static LocalDate parseDate(String v) {
        try {
            return v == null || v.isBlank() ? null : LocalDate.parse(v.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("posted_on must look like 2026-12-01");
        }
    }

    private static int parseInt(String v, int fallback) {
        try {
            return v == null || v.isBlank() ? fallback : Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /** Splits one CSV line, honouring double-quoted fields that contain commas. */
    static List<String> parseLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cur.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = false;
                } else {
                    cur.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                out.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        out.add(cur.toString());
        return out;
    }
}
