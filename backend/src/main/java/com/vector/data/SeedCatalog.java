package com.vector.data;

import com.vector.assessment.InterestQuestion;
import com.vector.assessment.Option;
import com.vector.assessment.Question;
import com.vector.assessment.ScenarioQuestion;
import com.vector.assessment.WorkStyleQuestion;
import com.vector.model.Branch;
import com.vector.model.Demand;
import com.vector.model.Domain;
import com.vector.model.Role;
import com.vector.model.SkillArea;
import com.vector.model.Subject;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Built-in reference content. Employer lists are examples of organisations where
 * this kind of role exists; they are not claims about current hiring or openings.
 * Demand ratings are editorial judgements, not statistics.
 */
public final class SeedCatalog {

    private SeedCatalog() {
    }

    public static Catalog create() {
        return new Catalog(roles(), subjects(), interestQuestions(), scenarioQuestions(), workStyleQuestions());
    }

    private static Set<Branch> computing() {
        return Branch.computing();
    }

    private static Set<Branch> computingAnd(Branch... extra) {
        Set<Branch> s = EnumSet.copyOf(Branch.computing());
        s.addAll(List.of(extra));
        return s;
    }

    // ------------------------------------------------------------------ roles

    private static List<Role> roles() {
        return List.of(
                Role.builder("backend", "Backend Engineer", Domain.SOFTWARE)
                        .summary("Builds the server-side systems behind apps: APIs, databases, business logic and the services that keep data consistent at scale.")
                        .day("Most days start with a short stand-up, then focused time on a feature or a bug: designing an API, writing a query that must stay fast at a million rows, reviewing a teammate's pull request. When something misbehaves in production you read logs and metrics to find out why, and you regularly discuss trade-offs with frontend and product teams.")
                        .responsibilities("Design and implement REST or gRPC APIs",
                                "Model data and write efficient database queries",
                                "Write unit and integration tests for services",
                                "Debug production issues using logs and metrics",
                                "Review code and document design decisions")
                        .skill("Java, Go or Python", 3).skill("Data structures & algorithms", 3)
                        .skill("SQL and relational databases", 3).skill("REST API design", 3)
                        .skill("System design fundamentals", 2).skill("Git and code review", 2)
                        .skill("Linux & networking basics", 2).skill("Caching and message queues", 1)
                        .employers("Flipkart", "Razorpay", "Zerodha", "Swiggy", "Atlassian", "Amazon", "Google", "Freshworks")
                        .entryTitles("Software Engineer I", "SDE-1", "Backend Developer")
                        .demand(Demand.HIGH).branches(computing())
                        .traits("UNDER_THE_HOOD", 0.9, "VISIBLE_RESULTS", 0.3, "DATA_REASONING", 0.3, "RELIABILITY", 0.5, "MATH_HEAVY", 0.2, "ADVERSARIAL", 0.2, "PEOPLE", 0.3)
                        .needs(SkillArea.PROGRAMMING, 3).needs(SkillArea.DSA, 3).needs(SkillArea.DATABASES, 3).needs(SkillArea.WEB, 2).needs(SkillArea.SYSTEMS, 2)
                        .related("frontend", "data-engineer", "devops", "sdet")
                        .build(),

                Role.builder("frontend", "Frontend Engineer", Domain.SOFTWARE)
                        .summary("Builds the part of software people actually see and touch: fast, accessible, well-structured web interfaces.")
                        .day("You turn designs into reusable components, wire them to APIs, and chase down why a page feels slow on a mid-range phone. Work alternates between building features, fixing layout issues across browsers, and reviewing UI code with designers in the loop.")
                        .responsibilities("Build reusable UI components from design specs",
                                "Integrate interfaces with backend APIs",
                                "Optimise load time and runtime performance",
                                "Ensure accessibility and cross-browser behaviour",
                                "Write component and end-to-end tests")
                        .skill("HTML, CSS & JavaScript", 3).skill("React or a similar framework", 3)
                        .skill("TypeScript", 2).skill("Consuming REST/GraphQL APIs", 2)
                        .skill("Browser performance", 2).skill("Accessibility", 2)
                        .skill("Git", 2).skill("Design sensibility", 1)
                        .employers("Flipkart", "Myntra", "Zomato", "Atlassian", "Microsoft", "Adobe", "CRED", "Swiggy")
                        .entryTitles("Frontend Engineer", "UI Developer", "SDE-1 (Frontend)")
                        .demand(Demand.HIGH).branches(computing())
                        .traits("VISIBLE_RESULTS", 1.0, "UNDER_THE_HOOD", 0.3, "PEOPLE", 0.4, "DATA_REASONING", 0.1, "MATH_HEAVY", 0.1, "ADVERSARIAL", 0.2, "RELIABILITY", 0.2)
                        .needs(SkillArea.PROGRAMMING, 2).needs(SkillArea.WEB, 3).needs(SkillArea.DSA, 2).needs(SkillArea.SYSTEMS, 1)
                        .related("mobile", "backend", "apm")
                        .build(),

                Role.builder("mobile", "Mobile App Developer", Domain.SOFTWARE)
                        .summary("Builds apps for Android and iOS, balancing smooth interfaces with battery, network and device constraints.")
                        .day("You implement screens, handle offline states and unreliable networks, track down crashes from user reports and coordinate releases through the Play Store or App Store. Performance on low-end devices matters a lot for Indian users.")
                        .responsibilities("Build app screens and navigation",
                                "Integrate APIs, local storage and notifications",
                                "Profile performance and fix crashes",
                                "Manage releases and versioning",
                                "Follow platform design conventions with designers")
                        .skill("Kotlin or Swift", 3).skill("Android or iOS SDK", 3)
                        .skill("Flutter or React Native", 2).skill("REST APIs & JSON", 2)
                        .skill("Local databases", 2).skill("Git", 2)
                        .skill("App performance profiling", 1).skill("UI/UX fundamentals", 1)
                        .employers("PhonePe", "CRED", "Swiggy", "Zomato", "Paytm", "Meesho", "Google", "Dream11")
                        .entryTitles("Android Developer", "Mobile Engineer", "SDE-1 (Mobile)")
                        .demand(Demand.STEADY).branches(computing())
                        .traits("VISIBLE_RESULTS", 0.9, "UNDER_THE_HOOD", 0.4, "PEOPLE", 0.3, "RELIABILITY", 0.3, "ADVERSARIAL", 0.2, "DATA_REASONING", 0.1, "MATH_HEAVY", 0.1, "HARDWARE", 0.2)
                        .needs(SkillArea.PROGRAMMING, 3).needs(SkillArea.DSA, 2).needs(SkillArea.WEB, 1).needs(SkillArea.DATABASES, 1).needs(SkillArea.SYSTEMS, 1)
                        .related("frontend", "backend", "sdet")
                        .build(),

                Role.builder("data-analyst", "Data Analyst", Domain.DATA_AI)
                        .summary("Finds the story in data by cleaning it, analysing it and presenting insights that change business decisions.")
                        .day("A question arrives: why did orders dip last week? You pull data with SQL, clean it in Python or a spreadsheet, build a chart or dashboard, and explain what you found to people who don't read code. Communicating clearly is half the job.")
                        .responsibilities("Write SQL to extract and aggregate data",
                                "Clean and validate messy datasets",
                                "Build dashboards in Power BI or Tableau",
                                "Run analyses and simple statistical tests",
                                "Present findings to non-technical teams")
                        .skill("SQL", 3).skill("Statistics fundamentals", 3).skill("Excel / Google Sheets", 3)
                        .skill("Python with pandas", 2).skill("Power BI or Tableau", 2)
                        .skill("Data storytelling", 2).skill("Business understanding", 1)
                        .employers("Mu Sigma", "Fractal Analytics", "Tiger Analytics", "Flipkart", "American Express", "Deloitte", "Walmart Global Tech", "Swiggy")
                        .entryTitles("Data Analyst", "Business Analyst", "Analytics Associate")
                        .demand(Demand.HIGH).branches(Branch.all())
                        .traits("DATA_REASONING", 1.0, "MATH_HEAVY", 0.6, "PEOPLE", 0.6, "VISIBLE_RESULTS", 0.4, "UNDER_THE_HOOD", 0.1, "ADVERSARIAL", 0.1, "RELIABILITY", 0.1)
                        .needs(SkillArea.PROGRAMMING, 1).needs(SkillArea.DATABASES, 2).needs(SkillArea.MATH_STATS, 2)
                        .related("data-engineer", "apm", "ml-engineer")
                        .build(),

                Role.builder("data-engineer", "Data Engineer", Domain.DATA_AI)
                        .summary("Builds the pipelines and platforms that move, clean and store data so analysts and ML teams can trust it.")
                        .day("You design pipelines that pull data from apps and logs, transform it, and load it into a warehouse every hour without breaking. When a dashboard shows wrong numbers, you trace which job failed and why.")
                        .responsibilities("Build batch and streaming data pipelines",
                                "Model data in warehouses and lakes",
                                "Monitor data quality and pipeline health",
                                "Optimise queries and storage costs",
                                "Work with analysts and ML engineers on data needs")
                        .skill("SQL", 3).skill("Python", 3).skill("Data modelling", 2)
                        .skill("Apache Spark", 2).skill("Workflow orchestration (Airflow)", 2)
                        .skill("Cloud data services", 2).skill("Linux & shell", 1).skill("Kafka basics", 1)
                        .employers("Walmart Global Tech", "Flipkart", "Uber", "LinkedIn", "Databricks", "Target", "Tredence", "Swiggy")
                        .entryTitles("Data Engineer", "Big Data Engineer", "ETL Developer")
                        .demand(Demand.HIGH).branches(computing())
                        .traits("UNDER_THE_HOOD", 0.8, "DATA_REASONING", 0.7, "RELIABILITY", 0.6, "MATH_HEAVY", 0.3, "PEOPLE", 0.2, "VISIBLE_RESULTS", 0.1, "ADVERSARIAL", 0.1)
                        .needs(SkillArea.PROGRAMMING, 2).needs(SkillArea.DATABASES, 3).needs(SkillArea.SYSTEMS, 2).needs(SkillArea.DSA, 2)
                        .related("backend", "data-analyst", "ml-engineer", "devops")
                        .build(),

                Role.builder("ml-engineer", "Machine Learning Engineer", Domain.DATA_AI)
                        .summary("Builds and deploys machine-learning systems, from training models to serving them reliably inside products.")
                        .day("Time splits between preparing data, training and evaluating models, and the less glamorous work of getting a model into a product: APIs, monitoring and retraining. Reading papers and running careful experiments are part of the rhythm.")
                        .responsibilities("Prepare datasets and features",
                                "Train, tune and evaluate models",
                                "Deploy models behind APIs",
                                "Monitor model performance and drift",
                                "Collaborate with data and product teams")
                        .skill("Python", 3).skill("Linear algebra, probability & statistics", 3)
                        .skill("Machine learning algorithms", 3).skill("PyTorch or TensorFlow", 2)
                        .skill("Deep learning & LLM basics", 2).skill("Model deployment (MLOps)", 2)
                        .skill("SQL & data handling", 2).skill("Git", 1)
                        .employers("Google", "Microsoft", "Amazon", "Nvidia", "Adobe", "Flipkart", "Sarvam AI", "Swiggy")
                        .entryTitles("ML Engineer", "AI Engineer", "Applied Scientist (entry level)")
                        .demand(Demand.HIGH).branches(computing())
                        .traits("DATA_REASONING", 0.9, "MATH_HEAVY", 0.9, "UNDER_THE_HOOD", 0.6, "VISIBLE_RESULTS", 0.2, "RELIABILITY", 0.3, "PEOPLE", 0.2, "ADVERSARIAL", 0.1)
                        .needs(SkillArea.PROGRAMMING, 2).needs(SkillArea.MATH_STATS, 3).needs(SkillArea.DSA, 2).needs(SkillArea.DATABASES, 1).needs(SkillArea.SYSTEMS, 1)
                        .related("data-engineer", "data-analyst", "backend")
                        .build(),

                Role.builder("devops", "DevOps Engineer", Domain.INFRASTRUCTURE)
                        .summary("Automates how software is built, tested, deployed and monitored, so teams can ship quickly without breaking things.")
                        .day("You maintain CI/CD pipelines, write infrastructure as code, containerise services and step in when a deployment goes wrong. Much of the job is removing manual steps and making failures visible early.")
                        .responsibilities("Build and maintain CI/CD pipelines",
                                "Containerise and orchestrate services",
                                "Manage infrastructure as code",
                                "Set up monitoring, logging and alerts",
                                "Improve reliability and deployment speed")
                        .skill("Linux & shell scripting", 3).skill("Docker", 3).skill("CI/CD tools", 3)
                        .skill("Git", 3).skill("Kubernetes", 2).skill("Terraform / IaC", 2)
                        .skill("Cloud fundamentals", 2).skill("Networking basics", 2)
                        .employers("Atlassian", "Thoughtworks", "Razorpay", "Postman", "Red Hat", "Freshworks", "Infosys", "Zerodha")
                        .entryTitles("DevOps Engineer", "Platform Engineer", "Site Reliability Engineer (entry level)")
                        .demand(Demand.HIGH).branches(computing())
                        .traits("RELIABILITY", 1.0, "UNDER_THE_HOOD", 0.8, "ADVERSARIAL", 0.3, "PEOPLE", 0.3, "DATA_REASONING", 0.2, "VISIBLE_RESULTS", 0.1, "MATH_HEAVY", 0.1)
                        .needs(SkillArea.SYSTEMS, 3).needs(SkillArea.PROGRAMMING, 2).needs(SkillArea.WEB, 1)
                        .related("cloud", "backend", "security", "sdet")
                        .build(),

                Role.builder("cloud", "Cloud Engineer", Domain.INFRASTRUCTURE)
                        .summary("Designs and runs applications on cloud platforms such as AWS, Azure and GCP, balancing cost, security and scale.")
                        .day("You design cloud architectures, migrate workloads, manage access and costs, and help teams use managed services well. In services companies you may work across several client projects at once.")
                        .responsibilities("Design cloud architectures",
                                "Provision and manage cloud resources",
                                "Implement identity, access and security policies",
                                "Monitor cost and performance",
                                "Support migrations to the cloud")
                        .skill("A cloud platform (AWS, Azure or GCP)", 3).skill("Networking", 3)
                        .skill("Linux", 2).skill("Security & IAM", 2).skill("Scripting", 2)
                        .skill("Infrastructure as code", 2).skill("Databases", 1).skill("Cloud certifications", 1)
                        .employers("Amazon Web Services", "Microsoft", "Google Cloud", "Accenture", "TCS", "Infosys", "Wipro", "Cognizant")
                        .entryTitles("Cloud Engineer", "Cloud Support Associate", "Cloud Associate")
                        .demand(Demand.HIGH).branches(computingAnd(Branch.ECE))
                        .traits("RELIABILITY", 0.8, "UNDER_THE_HOOD", 0.8, "PEOPLE", 0.3, "ADVERSARIAL", 0.3, "DATA_REASONING", 0.1, "VISIBLE_RESULTS", 0.1, "MATH_HEAVY", 0.1)
                        .needs(SkillArea.SYSTEMS, 3).needs(SkillArea.PROGRAMMING, 1).needs(SkillArea.WEB, 1)
                        .related("devops", "security", "backend")
                        .build(),

                Role.builder("security", "Cybersecurity Analyst", Domain.SECURITY)
                        .summary("Protects organisations by monitoring threats, testing defences and responding to incidents.")
                        .day("In a security operations team you triage alerts, investigate suspicious activity and write up incidents. In testing roles you probe applications for weaknesses and report them clearly so developers can fix them.")
                        .responsibilities("Monitor and triage security alerts",
                                "Investigate and respond to incidents",
                                "Assess applications for vulnerabilities",
                                "Harden systems and configurations",
                                "Document findings and advise teams")
                        .skill("Networking", 3).skill("Web security (OWASP Top 10)", 3)
                        .skill("Linux & Windows internals", 2).skill("Scripting (Python/Bash)", 2)
                        .skill("SIEM & log analysis", 2).skill("Cryptography basics", 2)
                        .skill("CTF practice", 1).skill("Security certifications", 1)
                        .employers("Cisco", "Palo Alto Networks", "Deloitte", "KPMG", "PwC", "Quick Heal", "Infosys", "Paytm")
                        .entryTitles("Security Analyst", "SOC Analyst", "Associate Penetration Tester")
                        .demand(Demand.STEADY).branches(computingAnd(Branch.ECE))
                        .traits("ADVERSARIAL", 1.0, "UNDER_THE_HOOD", 0.7, "RELIABILITY", 0.4, "DATA_REASONING", 0.3, "MATH_HEAVY", 0.3, "PEOPLE", 0.3, "VISIBLE_RESULTS", 0.1, "HARDWARE", 0.1)
                        .needs(SkillArea.SYSTEMS, 3).needs(SkillArea.PROGRAMMING, 2).needs(SkillArea.WEB, 2)
                        .related("devops", "cloud", "sdet")
                        .build(),

                Role.builder("embedded", "Embedded Systems Engineer", Domain.HARDWARE)
                        .summary("Writes software that runs directly on hardware: microcontrollers in cars, appliances, medical devices and IoT products.")
                        .day("You write C for microcontrollers, read datasheets, debug with oscilloscopes and logic analysers, and work within tight memory and timing limits. Testing happens on real boards, not just simulators.")
                        .responsibilities("Develop firmware in C and C++",
                                "Interface sensors and peripherals",
                                "Debug hardware and software together",
                                "Work with RTOS and low-power design",
                                "Test against hardware specifications")
                        .skill("C programming", 3).skill("Microcontroller architecture", 3)
                        .skill("Digital electronics", 3).skill("Protocols (I2C, SPI, UART)", 2)
                        .skill("RTOS basics", 2).skill("Debugging tools", 2)
                        .skill("C++", 1).skill("Embedded Linux", 1)
                        .employers("Bosch", "Continental", "Tata Elxsi", "KPIT", "Texas Instruments", "NXP", "Qualcomm", "Honeywell")
                        .entryTitles("Embedded Software Engineer", "Firmware Engineer", "Graduate Engineer Trainee")
                        .demand(Demand.STEADY).branches(Branch.all())
                        .traits("HARDWARE", 1.0, "UNDER_THE_HOOD", 0.8, "MATH_HEAVY", 0.4, "RELIABILITY", 0.4, "ADVERSARIAL", 0.2, "VISIBLE_RESULTS", 0.2, "DATA_REASONING", 0.1, "PEOPLE", 0.1)
                        .needs(SkillArea.ELECTRONICS, 3).needs(SkillArea.PROGRAMMING, 2).needs(SkillArea.SYSTEMS, 1)
                        .related("vlsi", "sdet")
                        .build(),

                Role.builder("vlsi", "VLSI Design Engineer", Domain.HARDWARE)
                        .summary("Designs and verifies the digital circuits inside chips: processors, controllers and systems-on-chip.")
                        .day("Design engineers write RTL in Verilog and check timing. Verification engineers, often the larger team, build testbenches that try to break the design before it is manufactured. Industry EDA tools are part of daily work.")
                        .responsibilities("Write RTL in Verilog or SystemVerilog",
                                "Build testbenches and verification plans",
                                "Analyse timing and power",
                                "Debug simulation failures",
                                "Work with physical design teams")
                        .skill("Digital design", 3).skill("Verilog / SystemVerilog", 3)
                        .skill("CMOS fundamentals", 2).skill("Computer architecture", 2)
                        .skill("Verification (UVM basics)", 2).skill("Scripting (Python/TCL)", 1)
                        .skill("Static timing analysis", 1)
                        .employers("Intel", "Qualcomm", "AMD", "Nvidia", "Texas Instruments", "Synopsys", "Cadence", "MediaTek")
                        .entryTitles("Design Verification Engineer", "RTL Design Engineer", "Physical Design Trainee")
                        .demand(Demand.STEADY).branches(EnumSet.of(Branch.ECE, Branch.EEE, Branch.CSE))
                        .traits("HARDWARE", 1.0, "MATH_HEAVY", 0.6, "UNDER_THE_HOOD", 0.7, "ADVERSARIAL", 0.4, "RELIABILITY", 0.2, "DATA_REASONING", 0.1, "VISIBLE_RESULTS", 0.1, "PEOPLE", 0.1)
                        .needs(SkillArea.ELECTRONICS, 3).needs(SkillArea.PROGRAMMING, 1)
                        .related("embedded")
                        .build(),

                Role.builder("sdet", "QA / SDET", Domain.PRODUCT_QUALITY)
                        .summary("Makes sure software works by designing test strategies and building automation that catches problems before users do.")
                        .day("You write automated tests for APIs and interfaces, investigate failures and work with developers to reproduce bugs. Good SDETs think like users and like attackers at the same time.")
                        .responsibilities("Design test plans and cases",
                                "Build UI and API test automation",
                                "Integrate tests into CI pipelines",
                                "Investigate and report defects",
                                "Improve quality processes")
                        .skill("Programming (Java or Python)", 3).skill("Testing fundamentals", 3)
                        .skill("Selenium or Playwright", 2).skill("API testing", 2)
                        .skill("SQL", 2).skill("CI/CD", 2).skill("Performance testing", 1)
                        .employers("Thoughtworks", "BrowserStack", "Microsoft", "Amazon", "Intuit", "Freshworks", "Atlassian", "Infosys")
                        .entryTitles("SDET", "QA Automation Engineer", "Test Engineer")
                        .demand(Demand.STEADY).branches(computing())
                        .traits("ADVERSARIAL", 0.9, "UNDER_THE_HOOD", 0.5, "VISIBLE_RESULTS", 0.5, "RELIABILITY", 0.5, "PEOPLE", 0.4, "DATA_REASONING", 0.2, "MATH_HEAVY", 0.1)
                        .needs(SkillArea.PROGRAMMING, 2).needs(SkillArea.WEB, 2).needs(SkillArea.DSA, 2).needs(SkillArea.SYSTEMS, 2).needs(SkillArea.DATABASES, 1)
                        .related("backend", "frontend", "devops", "security")
                        .build(),

                Role.builder("apm", "Associate Product Manager", Domain.PRODUCT_QUALITY)
                        .summary("Decides what to build and why, connecting user problems, business goals and engineering effort.")
                        .day("You talk to users, write product requirement documents, prioritise features with engineers and designers, and check whether launches actually moved the metrics. You write little code but make many decisions.")
                        .responsibilities("Understand user problems through research",
                                "Write clear product specifications",
                                "Prioritise the roadmap with engineering",
                                "Define and track success metrics",
                                "Coordinate launches across teams")
                        .skill("Product thinking", 3).skill("Communication & writing", 3)
                        .skill("Data analysis & SQL", 2).skill("User research", 2)
                        .skill("Technical understanding", 2).skill("Prioritisation", 2).skill("Wireframing", 1)
                        .employers("Flipkart", "Swiggy", "Razorpay", "CRED", "PhonePe", "Zoho", "Microsoft", "Google")
                        .entryTitles("Associate Product Manager", "Product Analyst", "Business Analyst")
                        .demand(Demand.EMERGING).branches(Branch.all())
                        .traits("PEOPLE", 1.0, "VISIBLE_RESULTS", 0.7, "DATA_REASONING", 0.6, "MATH_HEAVY", 0.3, "ADVERSARIAL", 0.2, "UNDER_THE_HOOD", 0.1, "RELIABILITY", 0.1)
                        .needs(SkillArea.DATABASES, 2).needs(SkillArea.MATH_STATS, 1).needs(SkillArea.PROGRAMMING, 1)
                        .related("data-analyst", "frontend", "sdet")
                        .build()
        );
    }

    // --------------------------------------------------------------- subjects

    private static List<Subject> subjects() {
        Set<Branch> all = Branch.all();
        Set<Branch> cs = computing();
        Set<Branch> ec = Branch.electronics();
        return List.of(
                new Subject("c-prog", "Programming in C", 1, all,
                        "Variables, control flow, functions, arrays and pointers. Your first real programming language.")
                        .feeds("embedded", "Firmware is written in C. Pointers and memory are used every day.")
                        .feeds("backend", "Builds the habit of thinking about memory and performance.")
                        .feeds("security", "Buffer overflows and memory bugs only make sense once you know C."),
                new Subject("maths-1", "Engineering Mathematics", 1, all,
                        "Calculus, linear algebra and differential equations.")
                        .feeds("ml-engineer", "Gradients and matrices are the language models are written in.")
                        .feeds("vlsi", "Circuit analysis relies on the same mathematical tools."),
                new Subject("basic-electronics", "Basic Electronics", 1, all,
                        "Diodes, transistors, amplifiers and digital logic basics.")
                        .feeds("embedded", "Reading circuits and datasheets starts here.")
                        .feeds("vlsi", "Transistors are the building blocks of every chip."),
                new Subject("python", "Python Programming", 2, all,
                        "Data types, functions, files and libraries in Python.")
                        .feeds("data-analyst", "Python with pandas is the analyst's main tool after SQL.")
                        .feeds("ml-engineer", "Almost all machine-learning work is written in Python.")
                        .feeds("data-engineer", "Pipelines and transformations are usually Python code.")
                        .feeds("devops", "Automation scripts are commonly written in Python."),
                new Subject("dsa", "Data Structures & Algorithms", 3, cs,
                        "Stacks, queues, linked lists, trees, graphs, sorting and searching.")
                        .feeds("backend", "Choosing the right structure keeps services fast at scale. Also the core of interviews.")
                        .feeds("frontend", "Interview rounds and complex UI state both rely on it.")
                        .feeds("ml-engineer", "Efficient data handling and feature pipelines depend on it.")
                        .feeds("sdet", "Coding rounds for SDET roles test the same fundamentals."),
                new Subject("java-oop", "Object-Oriented Programming with Java", 3, cs,
                        "Classes, inheritance, polymorphism, exceptions and collections in Java.")
                        .feeds("backend", "Java and Spring Boot power a large share of backend services in India.")
                        .feeds("mobile", "Android development grew out of Java, and Kotlin builds on the same ideas.")
                        .feeds("sdet", "Selenium test frameworks are very often written in Java."),
                new Subject("os", "Operating Systems", 3, cs,
                        "Processes, threads, scheduling, memory management and file systems.")
                        .feeds("devops", "Containers, processes and resource limits are OS concepts in practice.")
                        .feeds("backend", "Concurrency bugs and performance issues trace back to OS behaviour.")
                        .feeds("embedded", "Real-time operating systems apply scheduling under hard deadlines.")
                        .feeds("security", "Privilege escalation and malware analysis require OS internals."),
                new Subject("ddco", "Digital Design & Computer Organisation", 3, computingAnd(Branch.ECE),
                        "Logic design, combinational and sequential circuits, and how a CPU executes instructions.")
                        .feeds("vlsi", "This is the foundation of chip design.")
                        .feeds("embedded", "Registers, buses and memory maps are what firmware programs.")
                        .feeds("cloud", "Understanding hardware helps when sizing compute for workloads."),
                new Subject("prob-stats", "Probability & Statistics", 3, cs,
                        "Distributions, estimation, hypothesis testing and regression.")
                        .feeds("data-analyst", "A/B tests and confidence intervals are everyday analyst work.")
                        .feeds("ml-engineer", "Every model is a statistical model underneath.")
                        .feeds("apm", "Reading experiment results correctly is a core product skill."),
                new Subject("git-pm", "Project Management with Git", 3, cs,
                        "Version control, branching and collaborative workflows.")
                        .feeds("devops", "Git is the trigger for every CI/CD pipeline.")
                        .feeds("backend", "Pull requests and code review are how teams ship.")
                        .feeds("frontend", "Collaborative UI work depends on clean branching."),
                new Subject("analog", "Analog Electronic Circuits", 3, ec,
                        "Amplifiers, oscillators and feedback circuits.")
                        .feeds("embedded", "Sensor interfacing and power circuits need analog understanding.")
                        .feeds("vlsi", "Analog and mixed-signal design builds directly on this."),
                new Subject("ada", "Analysis & Design of Algorithms", 4, cs,
                        "Complexity, divide and conquer, greedy methods, dynamic programming and graphs.")
                        .feeds("backend", "Reasoning about complexity prevents slow services, and it dominates interviews.")
                        .feeds("ml-engineer", "Optimisation and search algorithms appear throughout ML.")
                        .feeds("data-engineer", "Large-scale processing needs algorithms that scale."),
                new Subject("dbms", "Database Management Systems", 4, cs,
                        "Relational model, SQL, normalisation, transactions and indexing.")
                        .feeds("backend", "Almost every backend feature reads or writes a database.")
                        .feeds("data-engineer", "Warehouses, schemas and query tuning are the job.")
                        .feeds("data-analyst", "SQL is the single most requested analyst skill.")
                        .feeds("apm", "Product managers query data to check whether features work."),
                new Subject("microcontrollers", "Microcontrollers", 4, all,
                        "Microcontroller architecture, assembly, interrupts and peripherals.")
                        .feeds("embedded", "This subject is the job in miniature.")
                        .feeds("vlsi", "Shows how designed silicon is actually used."),
                new Subject("web-tech", "Web Technologies", 4, cs,
                        "HTML, CSS, JavaScript and server-side basics.")
                        .feeds("frontend", "The direct foundation of frontend engineering.")
                        .feeds("backend", "Explains the HTTP request and response cycle that APIs serve.")
                        .feeds("security", "Most real attacks target web applications."),
                new Subject("signals", "Signals & Systems", 4, ec,
                        "Continuous and discrete signals, transforms and system response.")
                        .feeds("embedded", "Filtering sensor data uses signal processing.")
                        .feeds("ml-engineer", "Audio and sensor ML models start from signal processing."),
                new Subject("cn", "Computer Networks", 5, computingAnd(Branch.ECE),
                        "Network layers, TCP/IP, routing, DNS and HTTP.")
                        .feeds("cloud", "Cloud architecture is mostly networking: VPCs, subnets and load balancers.")
                        .feeds("devops", "Debugging deployments means debugging networks.")
                        .feeds("security", "Most attacks and defences live at the network level.")
                        .feeds("backend", "Latency, timeouts and APIs are network concepts."),
                new Subject("se-pm", "Software Engineering & Project Management", 5, cs,
                        "Development life cycles, requirements, design, testing and agile practice.")
                        .feeds("apm", "Requirements, prioritisation and agile are daily PM work.")
                        .feeds("sdet", "Testing strategy and quality processes are taught here.")
                        .feeds("backend", "Design documents and code reviews follow these practices."),
                new Subject("toc", "Theory of Computation", 5, cs,
                        "Automata, grammars, Turing machines and decidability.")
                        .feeds("security", "Parsers and input validation flaws relate to formal languages.")
                        .feeds("backend", "Regular expressions and parsers come straight from automata theory."),
                new Subject("ai", "Artificial Intelligence", 5, cs,
                        "Search, knowledge representation, reasoning and an introduction to learning.")
                        .feeds("ml-engineer", "Your first structured look at how intelligent systems are built.")
                        .feeds("data-analyst", "Helps you judge when predictive methods are worth using."),
                new Subject("vlsi-design", "VLSI Design", 5, ec,
                        "CMOS technology, logic design and the chip design flow.")
                        .feeds("vlsi", "The direct academic foundation of the role."),
                new Subject("ml", "Machine Learning", 6, cs,
                        "Supervised and unsupervised learning, evaluation and neural networks.")
                        .feeds("ml-engineer", "The core subject of the role.")
                        .feeds("data-analyst", "Lets analysts move from describing data to predicting with it.")
                        .feeds("data-engineer", "ML teams depend on the data pipelines you build."),
                new Subject("cloud-computing", "Cloud Computing", 6, cs,
                        "Virtualisation, cloud service models, storage and distributed systems.")
                        .feeds("cloud", "The academic version of the job.")
                        .feeds("devops", "Deployments today mostly target cloud platforms.")
                        .feeds("data-engineer", "Modern data stacks run on cloud services."),
                new Subject("compiler", "Compiler Design", 6, EnumSet.of(Branch.CSE, Branch.ISE),
                        "Lexing, parsing, semantic analysis and code generation.")
                        .feeds("backend", "Deepens understanding of how languages and runtimes perform.")
                        .feeds("security", "Reverse engineering and exploit analysis use compiler knowledge."),
                new Subject("embedded-design", "Embedded System Design", 6, ec,
                        "Embedded architecture, RTOS and hardware–software co-design.")
                        .feeds("embedded", "Close to what embedded teams do day to day."),
                new Subject("crypto", "Cryptography & Network Security", 7, cs,
                        "Encryption, hashing, key exchange, authentication and network attacks.")
                        .feeds("security", "The theory behind every security control you will configure.")
                        .feeds("cloud", "Encryption and identity are central to securing cloud systems.")
                        .feeds("backend", "Authentication and secure storage are backend responsibilities."),
                new Subject("big-data", "Big Data Analytics", 7, cs,
                        "Hadoop, Spark, distributed storage and large-scale analytics.")
                        .feeds("data-engineer", "Spark and distributed processing are core tools.")
                        .feeds("data-analyst", "Analysis at scale uses these platforms."),
                new Subject("iot", "Internet of Things", 7, computingAnd(Branch.ECE, Branch.EEE),
                        "Sensors, connectivity, IoT protocols and cloud integration.")
                        .feeds("embedded", "IoT products are embedded systems with a network connection.")
                        .feeds("cloud", "IoT data usually flows into cloud platforms."),
                new Subject("internship", "Internship & Major Project", 8, all,
                        "A semester of industry work or a substantial project.")
                        .feeds("backend", "Your internship is your strongest proof of readiness.")
                        .feeds("data-analyst", "A real business dataset is the best portfolio piece.")
                        .feeds("embedded", "Hardware projects show you can build end to end.")
                        .feeds("apm", "Owning a project shows product judgement.")
        );
    }

    // -------------------------------------------------------------- questions
    //
    // The questions describe concrete situations and working conditions rather
    // than personality. Each option adds evidence to WorkTraits (scenarios, work
    // style) or Domains (technical interest). Roles are matched on those traits.

    private static List<Question> interestQuestions() {
        return List.of(
                new InterestQuestion("int-1", "You have a free weekend and a laptop. What would you most like to build?", List.of(
                        Option.of("A web or mobile app my friends would actually use", "SOFTWARE", 1.0, "PRODUCT_QUALITY", 0.3),
                        Option.of("A dashboard that makes sense of a messy dataset", "DATA_AI", 1.0),
                        Option.of("A home server that never goes down", "INFRASTRUCTURE", 1.0),
                        Option.of("A gadget with sensors and a microcontroller", "HARDWARE", 1.0),
                        Option.of("A solution to a capture-the-flag challenge", "SECURITY", 1.0))),
                new InterestQuestion("int-2", "Which kind of tech news do you actually click on?", List.of(
                        Option.of("A new app, framework or developer tool", "SOFTWARE", 1.0),
                        Option.of("A new AI model and what it can do", "DATA_AI", 1.0),
                        Option.of("A big outage and how it was fixed", "INFRASTRUCTURE", 1.0, "SECURITY", 0.3),
                        Option.of("A data breach and how the attackers got in", "SECURITY", 1.0),
                        Option.of("A new chip, phone processor or robot", "HARDWARE", 1.0),
                        Option.of("Why a product succeeded or failed", "PRODUCT_QUALITY", 1.0)))
        );
    }

    private static List<Question> scenarioQuestions() {
        return List.of(
                new ScenarioQuestion("sc-1", "The fest registration site goes down an hour before the deadline. Where do you want to be?", List.of(
                        Option.of("Reading server logs to find what is failing", "UNDER_THE_HOOD", 0.9, "RELIABILITY", 0.5),
                        Option.of("Fixing the page so people see a clear message instead of a blank screen", "VISIBLE_RESULTS", 1.0),
                        Option.of("Adding capacity so it can't fall over like this again", "RELIABILITY", 1.0, "UNDER_THE_HOOD", 0.4),
                        Option.of("Finding which step broke and writing tests that would have caught it", "ADVERSARIAL", 0.8, "RELIABILITY", 0.3),
                        Option.of("Agreeing with the organisers what to cut so registrations continue", "PEOPLE", 1.0))),
                new ScenarioQuestion("sc-2", "You're given a year of canteen sales data. What do you want to do first?", List.of(
                        Option.of("Find the patterns: what sells when, and why", "DATA_REASONING", 1.0, "MATH_HEAVY", 0.3),
                        Option.of("Build a model that predicts tomorrow's demand", "DATA_REASONING", 0.7, "MATH_HEAVY", 1.0),
                        Option.of("Set up a job that cleans and loads new data every day", "UNDER_THE_HOOD", 0.8, "RELIABILITY", 0.5, "DATA_REASONING", 0.3),
                        Option.of("Turn it into an app the canteen owner can actually use", "VISIBLE_RESULTS", 0.9, "PEOPLE", 0.3))),
                new ScenarioQuestion("sc-3", "A classmate's college portal account gets hijacked. What grabs your attention?", List.of(
                        Option.of("Working out exactly how the attacker got in", "ADVERSARIAL", 1.0, "UNDER_THE_HOOD", 0.4),
                        Option.of("Hardening the system so it can't happen again", "RELIABILITY", 0.7, "ADVERSARIAL", 0.5),
                        Option.of("Explaining to everyone what happened and what to do now", "PEOPLE", 0.9),
                        Option.of("Honestly, I'd rather work on something else"))),
                new ScenarioQuestion("sc-4", "Your mini-project team needs a direction. Which would you pitch?", List.of(
                        Option.of("A smart energy meter on a microcontroller", "HARDWARE", 1.0),
                        Option.of("A simple processor designed and simulated in Verilog", "HARDWARE", 0.9, "MATH_HEAVY", 0.5),
                        Option.of("A mobile app for campus events", "VISIBLE_RESULTS", 0.9),
                        Option.of("A recommendation system for the library", "DATA_REASONING", 0.8, "MATH_HEAVY", 0.6),
                        Option.of("A tool that deploys and monitors other teams' projects", "RELIABILITY", 0.8, "UNDER_THE_HOOD", 0.6))),
                new ScenarioQuestion("sc-5", "Something you built works, but it's slow. What would you enjoy most?", List.of(
                        Option.of("Profiling it to find the exact bottleneck", "UNDER_THE_HOOD", 0.9, "MATH_HEAVY", 0.3),
                        Option.of("Fixing the parts users actually notice", "VISIBLE_RESULTS", 0.8, "DATA_REASONING", 0.3),
                        Option.of("Writing a load test that shows when it breaks", "ADVERSARIAL", 0.7, "RELIABILITY", 0.5),
                        Option.of("Deciding with the team whether speed matters more than the next feature", "PEOPLE", 0.9)))
        );
    }

    private static List<Question> workStyleQuestions() {
        return List.of(
                new WorkStyleQuestion("ws-1", "Which working week sounds better?", List.of(
                        Option.of("Long stretches of focused, solo problem-solving", "UNDER_THE_HOOD", 0.6, "MATH_HEAVY", 0.4, "PEOPLE", 0.0),
                        Option.of("A mix of building things and discussing with teammates", "VISIBLE_RESULTS", 0.3, "UNDER_THE_HOOD", 0.3, "PEOPLE", 0.5),
                        Option.of("Mostly conversations, interviews and decisions, with little coding", "PEOPLE", 1.0))),
                new WorkStyleQuestion("ws-2", "Some roles occasionally need you to fix a live system at night. How do you feel about that?", List.of(
                        Option.of("Fine. I like being the one who keeps things running", "RELIABILITY", 1.0),
                        Option.of("Occasionally is okay", "RELIABILITY", 0.5),
                        Option.of("I'd strongly prefer roles without it", "RELIABILITY", 0.0))),
                new WorkStyleQuestion("ws-3", "How much maths would you like in your daily work?", List.of(
                        Option.of("I'd enjoy it being central", "MATH_HEAVY", 1.0),
                        Option.of("Some is fine", "MATH_HEAVY", 0.5),
                        Option.of("As little as possible", "MATH_HEAVY", 0.0))),
                new WorkStyleQuestion("ws-4", "What would you rather show at the end of a month?", List.of(
                        Option.of("Something people can see and use", "VISIBLE_RESULTS", 1.0),
                        Option.of("A system that is faster or more reliable than before", "UNDER_THE_HOOD", 0.7, "RELIABILITY", 0.5),
                        Option.of("A finding or model that changed a decision", "DATA_REASONING", 1.0),
                        Option.of("A working device or chip design", "HARDWARE", 1.0),
                        Option.of("Serious problems you found before users did", "ADVERSARIAL", 1.0))),
                new WorkStyleQuestion("ws-5", "Soldering, oscilloscopes and datasheets as part of your job: how does that sound?", List.of(
                        Option.of("That's exactly what I want", "HARDWARE", 1.0),
                        Option.of("Interesting, but not as my main work", "HARDWARE", 0.4),
                        Option.of("I'd rather stay in software", "HARDWARE", 0.0)))
        );
    }
}
