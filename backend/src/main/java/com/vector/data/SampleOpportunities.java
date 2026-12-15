package com.vector.data;

import com.vector.model.FullTimeJob;
import com.vector.model.Hackathon;
import com.vector.model.Internship;
import com.vector.model.OpenSourceProgram;
import com.vector.model.Opportunity;
import com.vector.model.WorkMode;

import java.time.LocalDate;
import java.util.List;

/**
 * Built-in demonstration dataset. Every company and listing here is fictional and
 * exists only to show how the opportunity board works. Real programmes live in
 * {@link VerifiedProgrammes}, separately.
 */
public final class SampleOpportunities {

    public static final DatasetInfo INFO = new DatasetInfo(
            "Demo listings (fictional)",
            LocalDate.of(2026, 12, 1),
            true,
            "Made-up companies and listings that show how the board works. None of them are real openings. "
                    + "A curator can replace them with a dated snapshot of real listings.");

    private SampleOpportunities() {
    }

    private static LocalDate d(int month, int day) {
        return LocalDate.of(2026, month, day);
    }

    public static List<Opportunity> create() {
        return List.of(
                new Internship("s-i1", "Backend Engineering Intern", "Northwind Payments", "backend", "Bengaluru", WorkMode.HYBRID,
                        List.of("Java", "Spring Boot", "SQL"), "Apply by 20 Jan 2027", d(11, 28), true, 5, 6),
                new Internship("s-i2", "Frontend Intern (React)", "Quarry Labs", "frontend", "", WorkMode.REMOTE,
                        List.of("JavaScript", "React", "CSS"), "Rolling applications", d(11, 25), true, 4, 3),
                new Internship("s-i3", "Data Analytics Intern", "Brightpath Logistics", "data-analyst", "Pune", WorkMode.ONSITE,
                        List.of("SQL", "Excel", "Python"), "Apply by 10 Jan 2027", d(11, 30), true, 4, 2),
                new Internship("s-i4", "Machine Learning Research Intern", "Tessera Analytics", "ml-engineer", "Bengaluru", WorkMode.ONSITE,
                        List.of("Python", "PyTorch", "Statistics"), "Apply by 31 Jan 2027", d(11, 20), true, 6, 6),
                new Internship("s-i5", "Embedded Firmware Intern", "Kaveri Robotics", "embedded", "Mysuru", WorkMode.ONSITE,
                        List.of("C", "STM32", "I2C"), "Apply by 15 Jan 2027", d(11, 22), true, 5, 6),
                new Internship("s-i6", "Cloud Operations Intern", "Arcline Cloud", "cloud", "Hyderabad", WorkMode.HYBRID,
                        List.of("Linux", "AWS", "Networking"), "Rolling applications", d(11, 18), true, 5, 3),
                new Internship("s-i7", "Android Developer Intern", "Halcyon Mobility", "mobile", "Bengaluru", WorkMode.HYBRID,
                        List.of("Kotlin", "Jetpack Compose", "REST APIs"), "Apply by 5 Jan 2027", d(11, 26), true, 4, 3),
                new Internship("s-i8", "Security Operations Intern", "Sable Security", "security", "Bengaluru", WorkMode.ONSITE,
                        List.of("Networking", "Linux", "SIEM"), "Apply by 25 Jan 2027", d(11, 29), true, 5, 6),
                new Internship("s-i9", "QA Automation Intern", "Orbit Retail", "sdet", "Chennai", WorkMode.HYBRID,
                        List.of("Java", "Selenium", "API testing"), "Rolling applications", d(11, 15), true, 4, 3),
                new Internship("s-i10", "Product Intern", "Lumen Health", "apm", "Bengaluru", WorkMode.ONSITE,
                        List.of("Product thinking", "SQL", "Communication"), "Apply by 12 Jan 2027", d(11, 27), true, 5, 2),
                new Internship("s-i11", "Data Engineering Intern", "Monsoon Grid", "data-engineer", "Bengaluru", WorkMode.HYBRID,
                        List.of("Python", "SQL", "Airflow"), "Apply by 18 Jan 2027", d(11, 24), true, 6, 6),
                new Internship("s-i12", "Design Verification Intern", "Silicore Systems", "vlsi", "Bengaluru", WorkMode.ONSITE,
                        List.of("Verilog", "SystemVerilog", "Digital design"), "Apply by 30 Jan 2027", d(11, 21), true, 6, 6),
                new Internship("s-i13", "DevOps Intern", "Pinecrest Software", "devops", "", WorkMode.REMOTE,
                        List.of("Docker", "Linux", "GitHub Actions"), "Rolling applications", d(12, 1), true, 4, 3),
                new Internship("s-i14", "Python Backend Intern", "Lumen Health", "backend", "Bengaluru", WorkMode.HYBRID,
                        List.of("Python", "FastAPI", "SQL"), "Apply by 22 Jan 2027", d(11, 30), true, 4, 3),

                new FullTimeJob("s-j1", "Software Engineer I (Backend)", "Northwind Payments", "backend", "Bengaluru", WorkMode.HYBRID,
                        List.of("Java", "SQL", "System design"), "Campus drive, usually Aug–Sep", d(11, 19), true, 0),
                new FullTimeJob("s-j2", "Associate Data Analyst", "Brightpath Logistics", "data-analyst", "Bengaluru", WorkMode.ONSITE,
                        List.of("SQL", "Power BI", "Statistics"), "Campus drive, usually Sep", d(11, 23), true, 0),
                new FullTimeJob("s-j3", "Senior ML Engineer", "Tessera Analytics", "ml-engineer", "Bengaluru", WorkMode.HYBRID,
                        List.of("Python", "MLOps", "Deep learning"), "Open", d(11, 30), true, 4),
                new FullTimeJob("s-j4", "Graduate Engineer Trainee, Embedded", "Kaveri Robotics", "embedded", "Mysuru", WorkMode.ONSITE,
                        List.of("C", "RTOS", "Digital electronics"), "Campus drive, usually Jul", d(11, 17), true, 0),
                new FullTimeJob("s-j5", "Cloud Engineer", "Arcline Cloud", "cloud", "Hyderabad", WorkMode.HYBRID,
                        List.of("AWS", "Terraform", "Linux"), "Open", d(11, 28), true, 2),
                new FullTimeJob("s-j6", "Frontend Engineer", "Quarry Labs", "frontend", "", WorkMode.REMOTE,
                        List.of("TypeScript", "React", "Performance"), "Open", d(11, 26), true, 1),
                new FullTimeJob("s-j7", "Associate SOC Analyst", "Sable Security", "security", "Bengaluru", WorkMode.ONSITE,
                        List.of("SIEM", "Networking", "Incident response"), "Campus drive, usually Aug", d(11, 25), true, 0),
                new FullTimeJob("s-j8", "Data Engineer", "Monsoon Grid", "data-engineer", "Bengaluru", WorkMode.HYBRID,
                        List.of("Python", "Spark", "SQL"), "Open", d(11, 29), true, 2),

                new Hackathon("s-h1", "Campus FinTech Build Weekend", "Northwind Payments", "backend", "Bengaluru", WorkMode.ONSITE,
                        List.of("APIs", "Databases", "Teamwork"), "Registrations close 8 Jan 2027", d(11, 29), true, 1, 4),
                new Hackathon("s-h2", "Open Data Challenge: City Mobility", "Monsoon Grid", "data-analyst", "", WorkMode.REMOTE,
                        List.of("Data analysis", "Visualisation", "Python"), "Submissions by 20 Jan 2027", d(12, 1), true, 1, 3),
                new Hackathon("s-h3", "Embedded Systems Design Sprint", "Kaveri Robotics", "embedded", "Mysuru", WorkMode.ONSITE,
                        List.of("Microcontrollers", "C", "Sensors"), "Registrations close 14 Jan 2027", d(11, 27), true, 3, 4),
                new Hackathon("s-h4", "Capture the Flag Qualifier", "Sable Security", "security", "", WorkMode.REMOTE,
                        List.of("Web security", "Cryptography", "Linux"), "Qualifier on 11 Jan 2027", d(11, 30), true, 1, 3)
        );
    }
}
