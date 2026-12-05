package com.example.data.catalog

import com.example.domain.model.AcademicSubject
import com.example.domain.model.DegreeCourse
import com.example.domain.model.GlobalSearchResult
import com.example.domain.model.MockTestDoc
import com.example.domain.model.QuestionPaperDoc
import com.example.domain.model.RegulationYear
import com.example.domain.model.SyllabusDoc
import com.example.domain.model.UniversityOption

/**
 * Complete Andhra University (AU) & All-University academic catalog with STRICT Regulation isolation
 * across 2023, 2024, 2025, and 2026+ syllabi and Years 1-3 (Semesters 1-6).
 */
object AuAcademicCatalog {

    val universities: List<UniversityOption> = listOf(
        UniversityOption(
            id = "au",
            name = "Andhra University (AU)",
            shortName = "AU",
            region = "Visakhapatnam, Andhra Pradesh",
            affiliatedNote = "All AU-affiliated Degree Colleges (Visakhapatnam, Anakapalli, Vizianagaram, Alluri Districts)"
        ),
        UniversityOption(
            id = "anu",
            name = "Acharya Nagarjuna University (ANU)",
            shortName = "ANU",
            region = "Guntur, Andhra Pradesh",
            affiliatedNote = "AP State UG NEP Common Core aligned"
        ),
        UniversityOption(
            id = "svu",
            name = "Sri Venkateswara University (SVU)",
            shortName = "SVU",
            region = "Tirupati, Andhra Pradesh",
            affiliatedNote = "APSCHE Common Syllabus Framework"
        ),
        UniversityOption(
            id = "aknu",
            name = "Adikavi Nannaya University (AKNU)",
            shortName = "AKNU",
            region = "Rajamahendravaram, Andhra Pradesh",
            affiliatedNote = "East & West Godavari Affiliated Degree Colleges"
        ),
        UniversityOption(
            id = "kru",
            name = "Krishna University (KRU)",
            shortName = "KRU",
            region = "Machilipatnam, Andhra Pradesh",
            affiliatedNote = "Krishna & NTR District Degree Colleges"
        ),
        UniversityOption(
            id = "yvu",
            name = "Yogi Vemana University (YVU)",
            shortName = "YVU",
            region = "Kadapa, Andhra Pradesh",
            affiliatedNote = "YSR Kadapa Affiliated Degree Colleges"
        ),
        UniversityOption(
            id = "ru",
            name = "Rayalaseema University (RU)",
            shortName = "RU",
            region = "Kurnool, Andhra Pradesh",
            affiliatedNote = "Kurnool & Nandyal Affiliated Colleges"
        ),
        UniversityOption(
            id = "vsu",
            name = "Vikrama Simhapuri University (VSU)",
            shortName = "VSU",
            region = "Nellore, Andhra Pradesh",
            affiliatedNote = "SPSR Nellore Affiliated Degree Colleges"
        ),
        UniversityOption(
            id = "ou",
            name = "Osmania University (OU)",
            shortName = "OU",
            region = "Hyderabad, Telangana",
            affiliatedNote = "Telangana CBCS Undergraduate Programs"
        ),
        UniversityOption(
            id = "ku",
            name = "Kakatiya University (KU)",
            shortName = "KU",
            region = "Warangal, Telangana",
            affiliatedNote = "Telangana Affiliated Degree Colleges"
        )
    )

    val courses: List<DegreeCourse> = listOf(
        DegreeCourse(
            id = "bcom_gen",
            name = "B.Com General",
            shortCode = "B.Com (Gen)",
            stream = "Commerce",
            combinations = listOf("Accounting", "Business Laws", "Banking & Taxation", "Auditing & GST"),
            description = "Core Andhra University Commerce degree covering Financial, Corporate, Cost & Management Accounting, GST, and Business Law."
        ),
        DegreeCourse(
            id = "bcom_ca",
            name = "B.Com Computer Applications",
            shortCode = "B.Com (CA)",
            stream = "Commerce & IT",
            combinations = listOf("Commerce + C/Python", "DBMS & SQL", "Tally Prime & ERP", "E-Commerce & Web Tech"),
            description = "Blends AU Commerce curriculum with practical Computer Applications, RDBMS, Office Automation, and Digital Accounting."
        ),
        DegreeCourse(
            id = "bsc_all",
            name = "B.Sc (All Combinations)",
            shortCode = "B.Sc",
            stream = "Sciences",
            combinations = listOf("MPCs", "MSCs", "MPC", "BZC", "CBZ", "MECs", "Data Science", "Biotechnology"),
            description = "All AU B.Sc combinations including Mathematics, Physics, Chemistry, Computer Science, Statistics, Botany, Zoology & Data Science."
        ),
        DegreeCourse(
            id = "ba_all",
            name = "B.A (All Groups)",
            shortCode = "B.A",
            stream = "Arts & Humanities",
            combinations = listOf("HEP (History, Econ, Pol Sci)", "EHP", "Public Administration", "Special English", "Special Telugu", "Sociology"),
            description = "All AU B.A humanities groups covering Microeconomics, Indian History, Political Science, Public Admin, and Literature."
        ),
        DegreeCourse(
            id = "bba",
            name = "BBA",
            shortCode = "BBA",
            stream = "Management",
            combinations = listOf("Finance", "Marketing", "Human Resources", "Digital Business"),
            description = "Bachelor of Business Administration covering Principles of Management, Organizational Behaviour, Financial Management & Business Analytics."
        ),
        DegreeCourse(
            id = "bca",
            name = "BCA",
            shortCode = "BCA",
            stream = "Computer Applications",
            combinations = listOf("Software Engineering", "Java & Kotlin", "Cloud & Web Dev", "AI & Machine Learning"),
            description = "Bachelor of Computer Applications focusing on Programming, Data Structures, Operating Systems, DBMS, Web Dev, and Software Engineering."
        ),
        DegreeCourse(
            id = "other_ug",
            name = "Other AU UG Programs",
            shortCode = "Other UG",
            stream = "Vocational & Honours",
            combinations = listOf("B.Voc Retail & IT", "B.Sc Honours Food Tech", "B.A Honours Journalism", "B.Com Honours Fintech"),
            description = "AU-approved vocational and multidisciplinary Honours UG programs aligned with APSCHE NEP regulations."
        )
    )

    private data class SubjectSeed(
        val key: String,
        val courseId: String,
        val semester: Int,
        val baseCode: String,
        val title: String,
        val credits: Int,
        val overview: String,
        val units: List<String>,
        val textbooks: List<String>,
        val references: List<String>
    )

    private val subjectSeeds: List<SubjectSeed> = listOf(
        // --- B.COM GENERAL (Sem 1 to 6) ---
        SubjectSeed(
            "bcom_fa", "bcom_gen", 1, "BCG101", "Financial Accounting", 4,
            "Double entry bookkeeping, GAAP concepts, subsidiary books, Bank Reconciliation Statement, depreciation, and final accounts of sole traders.",
            listOf("Accounting Principles & Double Entry System", "Bank Reconciliation Statement & Depreciation", "Bills of Exchange & Consignment Accounts", "Final Accounts with Adjustments", "Accounting from Incomplete Records"),
            listOf("S.P. Jain & K.L. Narang — Financial Accounting", "T.S. Grewal — Introduction to Accountancy"),
            listOf("R.L. Gupta & M. Radhaswamy — Advanced Accountancy Vol. I", "ICAI Study Material — Accounting")
        ),
        SubjectSeed(
            "bcom_bom", "bcom_gen", 1, "BCG102", "Business Organization & Management", 4,
            "Forms of business organization, sole proprietorship, partnership, joint stock companies, and Henri Fayol's management functions.",
            listOf("Nature & Scope of Business", "Forms of Business Organization", "Joint Stock Company Formation", "Functions of Management & Planning", "Organizing, Delegation & Control"),
            listOf("Y.K. Bhushan — Fundamentals of Business Organization", "L.M. Prasad — Principles of Management"),
            listOf("Koontz & O'Donnell — Essentials of Management")
        ),
        SubjectSeed(
            "bcom_adv_acc", "bcom_gen", 2, "BCG201", "Advanced Accounting", 4,
            "Accounting for non-profit organizations, consignment, joint ventures, partnership admission, retirement, and dissolution.",
            listOf("Accounting for Non-Profit Organizations", "Consignment & Joint Venture Accounts", "Partnership Admission & Goodwill Valuation", "Retirement & Death of a Partner", "Dissolution & Garner vs Murray Rule"),
            listOf("M.C. Shukla & T.S. Grewal — Advanced Accounts", "S.P. Jain & K.L. Narang — Advanced Accountancy"),
            listOf("Maheshwari & Maheshwari — Financial Accounting")
        ),
        SubjectSeed(
            "bcom_bus_econ", "bcom_gen", 2, "BCG202", "Business Economics", 4,
            "Demand forecasting, elasticity, production functions, cost curves, market structures, and national income indicators.",
            listOf("Introduction & Demand Analysis", "Elasticity of Demand & Forecasting", "Production Function & Law of Variable Proportions", "Cost & Revenue Analysis", "Perfect Competition, Monopoly & Oligopoly"),
            listOf("H.L. Ahuja — Business Economics", "D.M. Mithani — Managerial Economics"),
            listOf("P.L. Mehta — Managerial Economics")
        ),
        SubjectSeed(
            "bcom_corp_acc", "bcom_gen", 3, "BCG301", "Corporate Accounting", 4,
            "Issue and forfeiture of shares, debentures, underwriting, valuation of goodwill and shares, and Schedule III company final accounts.",
            listOf("Issue, Forfeiture & Reissue of Shares", "Issue & Redemption of Debentures", "Valuation of Goodwill & Shares", "Company Final Accounts (Schedule III)", "Amalgamation & Internal Reconstruction"),
            listOf("R.L. Gupta — Corporate Accounting", "S.N. Maheshwari — Corporate Accounting"),
            listOf("Companies Act 2013 Bare Act & Schedule III Rules")
        ),
        SubjectSeed(
            "bcom_bus_stat", "bcom_gen", 3, "BCG302", "Business Statistics", 4,
            "Measures of central tendency, dispersion, skewness, Karl Pearson correlation, regression analysis, and index numbers.",
            listOf("Collection, Classification & Presentation of Data", "Measures of Central Tendency (Mean, Median, Mode)", "Measures of Dispersion & Skewness", "Correlation & Regression Analysis", "Index Numbers & Time Series"),
            listOf("S.P. Gupta — Statistical Methods", "S.C. Gupta — Fundamentals of Statistics"),
            listOf("R.S.N. Pillai & Bagavathi — Statistics")
        ),
        SubjectSeed(
            "bcom_cost_acc", "bcom_gen", 4, "BCG401", "Cost & Management Accounting", 4,
            "Cost sheet preparation, material control (EOQ, FIFO/LIFO), labour remuneration, overheads absorption, marginal costing, and budgetary control.",
            listOf("Cost Concepts & Preparation of Cost Sheet", "Material Control & Labour Costing", "Overhead Allocation & Absorption", "Job, Batch, Contract & Process Costing", "Marginal Costing, Break-Even & Budgets"),
            listOf("M.N. Arora — Cost Accounting", "S.P. Jain & K.L. Narang — Cost & Management Accounting"),
            listOf("I.M. Pandey — Management Accounting")
        ),
        SubjectSeed(
            "bcom_itax", "bcom_gen", 4, "BCG402", "Income Tax Law & Practice", 4,
            "Residential status, five heads of income (Salary, House Property, Business/Profession, Capital Gains, Other Sources), and Chapter VI-A deductions.",
            listOf("Basic Concepts & Residential Status", "Income from Salaries", "Income from House Property", "Profits & Gains of Business or Profession", "Capital Gains, Other Sources & Deductions"),
            listOf("V.K. Singhania — Students' Guide to Income Tax", "H.C. Mehrotra — Income Tax Law & Accounts"),
            listOf("Finance Act Updated Amendments")
        ),
        SubjectSeed(
            "bcom_gst", "bcom_gen", 5, "BCG501", "Goods & Services Tax (GST) Fundamentals", 4,
            "GST constitutional framework, CGST/SGST/IGST, time and value of supply, Input Tax Credit (ITC), registration, and GSTR filing.",
            listOf("Overview of Indirect Taxes & GST Council", "Levy, Collection & Composition Scheme", "Time, Place & Value of Supply", "Input Tax Credit (ITC) Mechanism", "Registration, E-Way Bill & GST Returns"),
            listOf("V.S. Datey — GST Ready Reckoner", "CA Raj Kumar — Indirect Tax Laws"),
            listOf("CBIC Official GST Flyers & Act")
        ),
        SubjectSeed(
            "bcom_audit", "bcom_gen", 5, "BCG502", "Auditing & Assurance", 4,
            "Types of audit, audit planning, internal check, vouching of cash and trading transactions, verification of assets, and company auditor report.",
            listOf("Meaning, Objectives & Types of Audit", "Audit Programme, Working Papers & Internal Control", "Vouching of Cash & Credit Transactions", "Verification & Valuation of Assets and Liabilities", "Company Auditor Rights, Duties & Audit Report"),
            listOf("B.N. Tandon — Practical Auditing", "Aruna Jha — Auditing"),
            listOf("ICAI Standards on Auditing (SAs)")
        ),
        SubjectSeed(
            "bcom_fin_mkts", "bcom_gen", 6, "BCG601", "Financial Markets & Banking Services", 4,
            "Indian financial system, RBI monetary policy, money market instruments, SEBI capital markets, mutual funds, and digital banking.",
            listOf("Indian Financial System & RBI Role", "Money Market & Capital Market Instruments", "Stock Exchanges (NSE/BSE) & SEBI Regulations", "Commercial Banking, NPAs & Basel Norms", "FinTech, UPI, Mutual Funds & Insurance"),
            listOf("L.M. Bhole — Financial Institutions & Markets", "Gordon & Natarajan — Financial Markets & Services"),
            listOf("RBI Annual Reports & SEBI Investor Handbook")
        ),

        // --- B.COM COMPUTER APPLICATIONS (Sem 1 to 6) ---
        SubjectSeed(
            "bcom_fa", "bcom_ca", 1, "BCC101", "Financial Accounting", 4,
            "Core accounting cycle, double entry rules, BRS, depreciation, and final accounts tailored for B.Com (CA) students.",
            listOf("Accounting Principles & Double Entry System", "Bank Reconciliation Statement & Depreciation", "Subsidiary Books & Rectification of Errors", "Final Accounts of Sole Proprietors", "Introduction to Computerized Accounting"),
            listOf("S.P. Jain & K.L. Narang — Financial Accounting"),
            listOf("T.S. Grewal — Double Entry Book Keeping")
        ),
        SubjectSeed(
            "bcomca_it", "bcom_ca", 1, "BCC102", "Information Technology & Office Automation", 4,
            "Computer architecture, operating systems, MS Word mail merge, Excel formulas/pivot tables, and business presentations.",
            listOf("Computer Fundamentals & Memory Hierarchy", "Operating Systems & File Management", "Word Processing & Business Documentation", "Spreadsheet Formulas, Charts & Pivot Analysis", "Internet Protocols, Cloud & Cyber Hygiene"),
            listOf("V. Rajaraman — Fundamentals of Computers", "Sanjay Saxena — MS Office"),
            listOf("P.K. Sinha — Computer Fundamentals")
        ),
        SubjectSeed(
            "bcomca_c", "bcom_ca", 2, "BCC201", "Programming in C for Business", 4,
            "Algorithms, flowcharts, C operators, loops, arrays, functions, structures, and file handling for billing and payroll automation.",
            listOf("Algorithms, Flowcharts & C Tokens", "Control Structures & Looping Statements", "Arrays, Strings & Matrix Operations", "User-Defined Functions & Recursion", "Structures, Unions, Pointers & Files"),
            listOf("E. Balagurusamy — Programming in ANSI C"),
            listOf("Yashavant Kanetkar — Let Us C")
        ),
        SubjectSeed(
            "bcomca_dbms", "bcom_ca", 3, "BCC301", "Database Management Systems (RDBMS & SQL)", 4,
            "ER diagrams, relational algebra, normalization (1NF–BCNF), SQL DDL/DML/Joins, and PL/SQL triggers for commercial databases.",
            listOf("DBMS Architecture & ER Modeling", "Relational Model & Integrity Constraints", "Normalization (1NF, 2NF, 3NF, BCNF)", "SQL Queries, Joins, Views & Subqueries", "Transactions, Concurrency & PL/SQL Basics"),
            listOf("Korth & Silberschatz — Database System Concepts", "Elmasri & Navathe — Fundamentals of Database Systems"),
            listOf("Ivan Bayross — SQL, PL/SQL")
        ),
        SubjectSeed(
            "bcomca_tally", "bcom_ca", 4, "BCC401", "Accounting Packages (Tally Prime & GST)", 4,
            "Company creation, ledger groups, voucher entry, inventory management, GST invoicing, TDS, and automated financial reports.",
            listOf("Company Creation & Ledger Configuration", "Accounting Vouchers & Day Book", "Inventory Control, Stock Groups & Batches", "GST Computation, GSTR-1 & GSTR-3B Reports", "Payroll, TDS & Backup Security"),
            listOf("A.K. Nadhani — Implementing Tally Prime"),
            listOf("Tally Education Official Reference")
        ),
        SubjectSeed(
            "bcomca_ecom", "bcom_ca", 5, "BCC501", "E-Commerce & Web Technologies", 4,
            "B2B/B2C business models, digital payment gateways, HTML5/CSS3 storefront design, SEO, and IT Act 2000 compliance.",
            listOf("E-Commerce Models & Architecture", "Electronic Payment Systems & UPI Security", "HTML5 & CSS3 Web Page Design", "Digital Marketing, SEO & CRM", "Cyber Laws, Digital Signatures & IT Act"),
            listOf("P.T. Joseph — E-Commerce: An Indian Perspective"),
            listOf("Ravi Kalakota — Frontiers of Electronic Commerce")
        ),
        SubjectSeed(
            "bcomca_python", "bcom_ca", 6, "BCC601", "Python & Business Data Analytics", 4,
            "Python data structures, Pandas DataFrames, financial trend visualization, and automated commercial KPI dashboards.",
            listOf("Python Basics, Lists, Tuples & Dictionaries", "Functions, Modules & CSV File Handling", "Data Cleaning with NumPy & Pandas", "Business Visualization & Charting", "Applied Financial Forecasting Project"),
            listOf("Wes McKinney — Python for Data Analysis", "Mark Lutz — Learning Python"),
            listOf("Allen Downey — Think Python")
        ),

        // --- B.SC (ALL COMBINATIONS: MPCs, MSCs, BZC, MPC, CBZ, Data Science) ---
        SubjectSeed(
            "bsc_math1", "bsc_all", 1, "BSC101", "Differential Equations (Mathematics — MPC/MPCs)", 4,
            "First-order exact/linear ODEs, higher-order linear differential equations with constant coefficients, and orthogonal trajectories.",
            listOf("First Order & First Degree Differential Equations", "Exact Equations, Integrating Factors & Bernoulli Form", "Orthogonal Trajectories & First Order Higher Degree", "Higher Order Linear Differential Equations", "Method of Variation of Parameters & Cauchy-Euler"),
            listOf("M.D. Raisinghania — Ordinary Differential Equations", "B.S. Grewal — Higher Engineering Mathematics"),
            listOf("G.F. Simmons — Differential Equations")
        ),
        SubjectSeed(
            "bsc_phy1", "bsc_all", 1, "BSC102", "Mechanics, Waves & Oscillations (Physics)", 4,
            "Vector analysis, mechanics of rigid bodies, central forces, damped/forced harmonic oscillators, and ultrasonics.",
            listOf("Vector Calculus & Rigid Body Dynamics", "Central Forces & Kepler's Laws", "Special Theory of Relativity (Lorentz Transform)", "Simple, Damped & Forced Harmonic Oscillations", "Wave Motion & Ultrasonic Applications"),
            listOf("D.S. Mathur — Mechanics", "Brij Lal & Subrahmanyam — Waves and Oscillations"),
            listOf("Halliday & Resnick — Fundamentals of Physics")
        ),
        SubjectSeed(
            "bsc_chem2", "bsc_all", 2, "BSC201", "Inorganic, Organic & Physical Chemistry (BZC/MPC)", 4,
            "Chemical bonding, VSEPR & MO theory, reaction mechanisms, stereochemistry, thermodynamics, and electrochemistry.",
            listOf("Atomic Structure, VSEPR & Molecular Orbital Theory", "p-Block & d-Block Coordination Compounds", "Organic Reaction Mechanisms & Stereochemistry", "Chemical Thermodynamics & Phase Rule", "Electrochemistry & Chemical Kinetics"),
            listOf("J.D. Lee — Concise Inorganic Chemistry", "Morrison & Boyd — Organic Chemistry"),
            listOf("Puri, Sharma & Pathania — Principles of Physical Chemistry")
        ),
        SubjectSeed(
            "bsc_bot2", "bsc_all", 2, "BSC202", "Microbial Diversity & Plant Biology (BZC/CBZ)", 4,
            "Viruses, bacteria, algae, fungi, bryophytes, pteridophytes, gymnosperms, and plant anatomy.",
            listOf("Viruses, Bacteria & Economic Importance", "Algae & Fungi Life Cycles", "Bryophytes & Pteridophytes", "Gymnosperms & Paleobotany", "Plant Tissue Systems & Secondary Growth"),
            listOf("Vashishta — Botany for Degree Students", "Pandey — Textbook of Botany"),
            listOf("Pelczar — Microbiology")
        ),
        SubjectSeed(
            "bsc_ds", "bsc_all", 3, "BSC301", "Data Structures using C (Computer Science — MPCs/MSCs)", 4,
            "Linear & non-linear data structures, pointers, stacks, queues, linked lists, binary search trees, graphs, and sorting.",
            listOf("Arrays, Stacks, Queues & Linked Lists", "Binary Trees, BST & Sorting Algorithms", "AVL Trees & Heap Priority Queues", "Graph Representations, BFS & DFS", "Searching, Hashing & Complexity Analysis"),
            listOf("Ellis Horowitz & Sartaj Sahni — Fundamentals of Data Structures in C", "Reema Thareja — Data Structures Using C"),
            listOf("Cormen et al. — Introduction to Algorithms")
        ),
        SubjectSeed(
            "bsc_stat3", "bsc_all", 3, "BSC302", "Probability & Theoretical Distributions (Statistics — MSCs)", 4,
            "Axiomatic probability, Bayes theorem, random variables, Binomial, Poisson, Normal distributions, and mathematical expectation.",
            listOf("Probability Axioms & Bayes' Theorem", "Random Variables & Distribution Functions", "Mathematical Expectation & Moment Generating Functions", "Discrete Distributions (Binomial, Poisson, Geometric)", "Continuous Distributions (Normal, Exponential, Beta)"),
            listOf("S.C. Gupta & V.K. Kapoor — Fundamentals of Mathematical Statistics"),
            listOf("Hogg & Craig — Introduction to Mathematical Statistics")
        ),
        SubjectSeed(
            "bsc_dbms4", "bsc_all", 4, "BSC401", "Database Management Systems & SQL (B.Sc CS)", 4,
            "Relational database design, ER modeling, normal forms, SQL queries, indexing, transactions, and recovery.",
            listOf("Database Architecture & ER Diagrams", "Relational Algebra & Codd's Rules", "Functional Dependencies & Normalization", "SQL DDL, DML, Joins & Aggregate Functions", "ACID Transactions, Locking & Recovery"),
            listOf("Silberschatz, Korth & Sudarshan — Database System Concepts"),
            listOf("Raghu Ramakrishnan — Database Management Systems")
        ),
        SubjectSeed(
            "bsc_java5", "bsc_all", 5, "BSC501", "Object Oriented Programming with Java", 4,
            "JVM architecture, classes, inheritance, interfaces, exception handling, multithreading, collections, and JDBC.",
            listOf("OOP Concepts, Classes, Objects & Constructors", "Inheritance, Polymorphism, Packages & Interfaces", "Exception Handling & Multithreading", "Java Collections Framework & I/O Streams", "Swing GUI, Event Handling & JDBC Connectivity"),
            listOf("Herbert Schildt — Java: The Complete Reference", "E. Balagurusamy — Programming with Java"),
            listOf("Kathy Sierra — Head First Java")
        ),
        SubjectSeed(
            "bsc_dsci6", "bsc_all", 6, "BSC601", "Machine Learning & Data Science Foundations", 4,
            "Supervised and unsupervised learning, linear/logistic regression, decision trees, clustering, and model evaluation metrics.",
            listOf("Data Science Lifecycle & Feature Engineering", "Linear & Logistic Regression Models", "Decision Trees, Random Forests & Naive Bayes", "K-Means Clustering & PCA Dimensionality Reduction", "Cross-Validation, ROC-AUC & Capstone Deployment"),
            listOf("Aurélien Géron — Hands-On Machine Learning", "Tom Mitchell — Machine Learning"),
            listOf("Gareth James — An Introduction to Statistical Learning")
        ),

        // --- B.A (ALL GROUPS: HEP, EHP, Public Admin, Literature) ---
        SubjectSeed(
            "ba_micro", "ba_all", 1, "BAA101", "Microeconomic Analysis (Economics — HEP/EHP)", 4,
            "Law of demand, elasticity, cardinal & ordinal utility, consumer equilibrium, production laws, market structures, and factor pricing.",
            listOf("Law of Demand, Elasticity & Utility Analysis", "Indifference Curve Analysis & Consumer Equilibrium", "Production Function & Law of Returns to Scale", "Cost, Revenue & Market Structures", "Distribution Theories: Rent, Wages, Interest & Profit"),
            listOf("H.L. Ahuja — Modern Microeconomics", "M.L. Jhingan — Microeconomic Theory"),
            listOf("Koutsoyiannis — Modern Microeconomics")
        ),
        SubjectSeed(
            "ba_hist1", "ba_all", 1, "BAA102", "Ancient Indian History & Culture (History)", 4,
            "Indus Valley Civilization, Vedic society, Buddhism & Jainism, Mauryan administration, Satavahanas in Andhra, and Gupta Golden Age.",
            listOf("Sources of Indian History & Harappan Civilization", "Vedic Age, Jainism & Buddhism", "Mauryan Empire & Ashoka's Dhamma", "Satavahanas & Andhra Cultural Heritage", "Gupta Golden Age, Art & Architecture"),
            listOf("R.S. Sharma — India's Ancient Past", "Romila Thapar — Early India"),
            listOf("P. Raghunadha Rao — History & Culture of Andhra Pradesh")
        ),
        SubjectSeed(
            "ba_pol2", "ba_all", 2, "BAA201", "Basic Organs of Government & Indian Constitution", 4,
            "Preamble, Fundamental Rights & DPSP, Parliament, Union Executive, Supreme Court, Federalism, and Constitutional Amendments.",
            listOf("Making of Indian Constitution & Preamble", "Fundamental Rights, Duties & DPSP", "Union Executive: President & Prime Minister", "Parliament & State Legislatures", "Supreme Court, Judicial Review & Federalism"),
            listOf("M. Laxmikanth — Indian Polity", "D.D. Basu — Introduction to the Constitution of India"),
            listOf("Subhash Kashyap — Our Constitution")
        ),
        SubjectSeed(
            "ba_macro3", "ba_all", 3, "BAA301", "Macroeconomic Analysis", 4,
            "National income accounting (GDP/GNP), Classical vs Keynesian employment theory, consumption function, inflation, and monetary policy.",
            listOf("National Income Concepts & Measurement", "Classical & Keynesian Theory of Employment", "Consumption, Investment & Multiplier", "Money Supply, Inflation & Business Cycles", "Monetary Policy (RBI) & Fiscal Policy"),
            listOf("M.L. Jhingan — Macroeconomic Theory", "H.L. Ahuja — Macroeconomics"),
            listOf("Dornbusch & Fischer — Macroeconomics")
        ),
        SubjectSeed(
            "ba_pubad4", "ba_all", 4, "BAA401", "Indian Administration & Governance", 4,
            "Central Secretariat, UPSC & Civil Services, State Administration in Andhra Pradesh, District Collector role, and Panchayati Raj.",
            listOf("Evolution of Indian Administration", "Union Cabinet Secretariat & NITI Aayog", "State Administration & Secretariat (AP Focus)", "District Administration & Role of Collector", "73rd/74th Amendments, Gram Sachivalayam & E-Governance"),
            listOf("Ramesh K. Arora — Indian Public Administration", "M. Laxmikanth — Public Administration"),
            listOf("2nd ARC Reports on Governance")
        ),
        SubjectSeed(
            "ba_ind_econ5", "ba_all", 5, "BAA501", "Indian & Andhra Pradesh Economy", 4,
            "Demographic dividend, agriculture & green revolution, industrial policy, LPG reforms 1991, and Andhra Pradesh state economic indicators.",
            listOf("Characteristics of Indian Economy & Demographics", "Agriculture, MSP & Rural Development", "Industrial Policy & 1991 Economic Reforms", "Foreign Trade, Balance of Payments & WTO", "Andhra Pradesh Economy: Ports, IT & Agriculture"),
            listOf("Misra & Puri — Indian Economy", "Datt & Sundharam — Indian Economy"),
            listOf("AP Socio-Economic Survey Latest Edition")
        ),
        SubjectSeed(
            "ba_ir6", "ba_all", 6, "BAA601", "International Relations & Foreign Policy", 4,
            "Realism vs Liberalism, United Nations, Cold War to multipolar world, India's Neighbourhood First, BRICS, G20, and Indo-Pacific diplomacy.",
            listOf("Theories of International Relations", "United Nations & Global Peacekeeping", "India's Foreign Policy Principles & NAM", "India's Relations with USA, Russia, China & Neighbours", "G20, BRICS, Climate Diplomacy & Global Trade"),
            listOf("V.N. Khanna — International Relations", "Pushpesh Pant — 21st Century International Relations"),
            listOf("MEA India Annual Reports")
        ),

        // --- BBA (Sem 1 to 6) ---
        SubjectSeed(
            "bba_pom1", "bba", 1, "BBA101", "Principles of Management", 4,
            "Evolution of management thought, Scientific Management, Fayol's 14 principles, MBO, organizational structures, leadership, and control.",
            listOf("Nature of Management & Classical Theories", "Planning, Decision Making & MBO", "Organizing, Authority & Span of Control", "Directing, Motivation & Leadership Theories", "Controlling Techniques & Modern Management"),
            listOf("L.M. Prasad — Principles & Practice of Management", "Koontz & Weihrich — Management"),
            listOf("Stephen P. Robbins — Management")
        ),
        SubjectSeed(
            "bba_ob2", "bba", 2, "BBA201", "Organizational Behaviour", 4,
            "Perception, attitudes, Maslow/Herzberg motivation models, group dynamics, conflict resolution, and organizational culture.",
            listOf("Foundations of Individual Behaviour & Perception", "Personality, Learning & Motivation Models", "Group Dynamics & Team Building", "Leadership Styles & Power Politics", "Organizational Culture & Change Management"),
            listOf("Stephen P. Robbins — Organizational Behaviour", "Fred Luthans — Organizational Behaviour"),
            listOf("K. Aswathappa — Organizational Behaviour")
        ),
        SubjectSeed(
            "bba_mkt3", "bba", 3, "BBA301", "Marketing Management", 4,
            "Marketing mix (4Ps & 7Ps), STP segmentation, consumer buying behaviour, product lifecycle, pricing strategies, and digital marketing.",
            listOf("Core Marketing Concepts & Environment", "Consumer Behaviour & STP Framework", "Product Lifecycle & Brand Positioning", "Pricing Strategies & Distribution Channels", "Integrated Marketing Communication & Digital Ads"),
            listOf("Philip Kotler — Marketing Management", "Ramaswamy & Namakumari — Marketing Management"),
            listOf("William J. Stanton — Fundamentals of Marketing")
        ),
        SubjectSeed(
            "bba_fin4", "bba", 4, "BBA401", "Financial Management", 4,
            "Time value of money, cost of capital (WACC), capital budgeting (NPV, IRR, Payback), capital structure, and working capital management.",
            listOf("Objectives of Financial Management & Time Value of Money", "Capital Budgeting: Payback, NPV, IRR & PI", "Cost of Capital & Leverages", "Capital Structure Theories & Dividend Policy", "Working Capital & Cash/Receivables Management"),
            listOf("I.M. Pandey — Financial Management", "Prasanna Chandra — Financial Management"),
            listOf("M.Y. Khan & P.K. Jain — Financial Management")
        ),
        SubjectSeed(
            "bba_hrm5", "bba", 5, "BBA501", "Human Resource Management", 4,
            "HR planning, job analysis, recruitment & selection, training, 360-degree performance appraisal, compensation, and industrial relations.",
            listOf("Nature, Scope & Strategic Role of HRM", "HR Planning, Job Analysis & Recruitment", "Selection, Induction & Training Methods", "Performance Appraisal & Compensation Design", "Employee Welfare, Grievance Handling & Labour Laws"),
            listOf("K. Aswathappa — Human Resource Management", "Gary Dessler — Human Resource Management"),
            listOf("V.S.P. Rao — Human Resource Management")
        ),
        SubjectSeed(
            "bba_strat6", "bba", 6, "BBA601", "Strategic Management & Entrepreneurship", 4,
            "SWOT/PESTEL analysis, Porter's Five Forces, corporate growth strategies, Balanced Scorecard, startup business plans, and MSME funding.",
            listOf("Strategic Management Process & Vision/Mission", "External (PESTEL/Porter 5 Forces) & Internal (SWOT) Analysis", "Corporate, Business & Functional Strategies", "Strategy Implementation & Balanced Scorecard", "Entrepreneurship, Startup Pitching & AP MSME Schemes"),
            listOf("Azhar Kazmi — Strategic Management", "S.S. Khanka — Entrepreneurial Development"),
            listOf("Michael E. Porter — Competitive Strategy")
        ),

        // --- BCA (Sem 1 to 6) ---
        SubjectSeed(
            "bca_c1", "bca", 1, "BCA101", "Problem Solving & C Programming", 4,
            "Structured programming in C, memory addressing, pointers, dynamic allocation, structures, and modular file processing.",
            listOf("Problem Solving, Flowcharts & C Fundamentals", "Decision Control & Loop Constructs", "Functions, Storage Classes & Recursion", "Arrays, Strings & Pointer Arithmetic", "Structures, Unions & Sequential/Random File I/O"),
            listOf("E. Balagurusamy — Programming in ANSI C", "Kernighan & Ritchie — The C Programming Language"),
            listOf("Yashavant Kanetkar — Let Us C")
        ),
        SubjectSeed(
            "bca_os2", "bca", 2, "BCA201", "Operating Systems Architecture", 4,
            "Process states, CPU scheduling (FCFS, SJF, Round Robin), synchronization, deadlock Banker's algorithm, paging, and virtual memory.",
            listOf("OS Services, System Calls & Process Lifecycle", "CPU Scheduling Algorithms & Multithreading", "Critical Section, Semaphores & Deadlocks", "Memory Management: Paging & Segmentation", "Virtual Memory, Page Replacement & Disk Scheduling"),
            listOf("Silberschatz, Galvin & Gagne — Operating System Concepts"),
            listOf("Andrew S. Tanenbaum — Modern Operating Systems")
        ),
        SubjectSeed(
            "bsc_ds", "bca", 3, "BCA301", "Data Structures & Algorithms", 4,
            "Stacks, queues, linked lists, trees, AVL balancing, graph traversals, hashing, and asymptotic algorithm design.",
            listOf("Arrays, Stacks, Queues & Linked Lists", "Binary Trees, BST & Sorting Algorithms", "Balanced Trees (AVL/B-Trees) & Heaps", "Graph Algorithms: BFS, DFS, Dijkstra & MST", "Hashing & Time-Space Complexity Analysis"),
            listOf("Reema Thareja — Data Structures Using C", "Horowitz & Sahni — Fundamentals of Data Structures"),
            listOf("Cormen et al. — Introduction to Algorithms")
        ),
        SubjectSeed(
            "bca_cn4", "bca", 4, "BCA401", "Computer Networks & Cloud Security", 4,
            "OSI & TCP/IP layers, framing, CRC, IPv4/IPv6 subnetting, routing protocols, TCP congestion control, HTTP/DNS, and cryptography.",
            listOf("OSI & TCP/IP Reference Models & Physical Media", "Data Link Layer: Framing, Error Detection & MAC", "Network Layer: IP Addressing, Subnetting & Routing", "Transport Layer: TCP, UDP & Congestion Control", "Application Layer (DNS, HTTP, TLS) & Network Security"),
            listOf("Behrouz A. Forouzan — Data Communications and Networking", "Andrew S. Tanenbaum — Computer Networks"),
            listOf("Kurose & Ross — Computer Networking: A Top-Down Approach")
        ),
        SubjectSeed(
            "bca_se5", "bca", 5, "BCA501", "Software Engineering & Agile Practices", 4,
            "SDLC models, Agile Scrum, SRS requirements, UML diagrams, modular design, unit/integration testing, and DevOps CI/CD.",
            listOf("Software Process Models: Waterfall, Spiral & Agile Scrum", "Requirements Engineering & SRS Documentation", "Software Architecture & UML Design Diagrams", "Testing Strategies: Black-Box, White-Box & Automation", "Software Quality Assurance, COCOMO & DevOps"),
            listOf("Roger S. Pressman — Software Engineering", "Ian Sommerville — Software Engineering"),
            listOf("Rajib Mall — Fundamentals of Software Engineering")
        ),
        SubjectSeed(
            "bca_web6", "bca", 6, "BCA601", "Full-Stack Web & Mobile Development", 4,
            "Modern responsive front-end, RESTful APIs, NoSQL/SQL cloud databases, authentication, and Android Kotlin app architecture.",
            listOf("HTML5, Modern CSS Grid/Flexbox & JavaScript ES6+", "Component-Based UI & State Management", "RESTful Backend APIs & JSON Serialization", "Cloud Databases, Auth & Security Rules", "Mobile App Deployment & Capstone Project"),
            listOf("Jon Duckett — Web Design with HTML, CSS & JS"),
            listOf("Android Developers Official Jetpack Compose Docs")
        ),

        // --- OTHER AU-APPROVED UG PROGRAMS (Sem 1 to 6) ---
        SubjectSeed(
            "other_comm1", "other_ug", 1, "AUG101", "Communication & Soft Skills (AU Common Core)", 3,
            "Listening, speaking, academic writing, formal email drafting, resume preparation, and interview communication for all UG students.",
            listOf("Foundations of Verbal & Non-Verbal Communication", "Reading Comprehension & Academic Note-Making", "Business Correspondence, Emails & Report Writing", "Presentation Skills & Group Discussions", "Resume Design & Campus Interview Readiness"),
            listOf("Meenakshi Raman & Sangeeta Sharma — Technical Communication"),
            listOf("APSCHE Skill Enhancement Course Handbook")
        ),
        SubjectSeed(
            "other_env2", "other_ug", 2, "AUG201", "Environmental Studies & Sustainability", 3,
            "Ecosystems, biodiversity of Eastern Ghats & coastal Andhra, pollution control, climate change, and Environmental Protection Acts.",
            listOf("Ecosystems & Natural Resources Conservation", "Biodiversity & Eastern Ghats / Coastal Ecology", "Air, Water & Soil Pollution Control", "Climate Change, Renewable Energy & SDGs", "Environmental Legislation & Community Action"),
            listOf("Erach Bharucha — Textbook of Environmental Studies"),
            listOf("UGC Mandatory Core Module Handbook")
        ),
        SubjectSeed(
            "other_biotech3", "other_ug", 3, "AUG301", "Cell Biology & Applied Biotechnology", 4,
            "Prokaryotic and eukaryotic cells, DNA replication, recombinant DNA technology, PCR, ELISA, and agricultural biotechnology.",
            listOf("Cell Structure, Organelles & Cell Division", "DNA Structure, Replication & Transcription", "Recombinant DNA Technology & Restriction Enzymes", "PCR, Gel Electrophoresis & Cloning Vectors", "Industrial, Medical & Agricultural Biotechnology"),
            listOf("U. Satyanarayana — Biotechnology", "P.K. Gupta — Cell and Molecular Biology"),
            listOf("B.D. Singh — Biotechnology")
        ),
        SubjectSeed(
            "other_fintech4", "other_ug", 4, "AUG401", "Digital Banking & FinTech Essentials", 4,
            "NPCI payment rails (UPI, IMPS, RuPay), digital lending, regtech, blockchain ledgers, and consumer financial protection.",
            listOf("Evolution of FinTech & Digital Payments in India", "UPI, AEPS, BBPS & Open Banking APIs", "Digital Lending, Credit Scoring & InsurTech", "Blockchain Fundamentals & Smart Contracts", "RBI Digital Lending Guidelines & Cyber Fraud Prevention"),
            listOf("Susanne Chishti — The FinTech Book"),
            listOf("NPCI & RBI Payment Vision 2025 Documents")
        ),
        SubjectSeed(
            "other_retail5", "other_ug", 5, "AUG501", "Retail Supply Chain & Logistics (B.Voc)", 4,
            "Store operations, merchandising, inventory forecasting, warehouse automation, cold-chain logistics, and omnichannel retail.",
            listOf("Modern Retail Formats & Store Operations", "Visual Merchandising & Category Management", "Inventory Control & Demand Forecasting", "Logistics, Ports & Cold-Chain Distribution", "Omnichannel Retail Analytics & Customer Loyalty"),
            listOf("Swapna Pradhan — Retailing Management"),
            listOf("Sunil Chopra — Supply Chain Management")
        ),
        SubjectSeed(
            "other_research6", "other_ug", 6, "AUG601", "Research Methodology & Honours Project", 4,
            "Formulating research problems, literature review, sampling designs, hypothesis testing, SPSS/R basics, and thesis ethics.",
            listOf("Research Problem Formulation & Literature Review", "Research Design & Sampling Techniques", "Data Collection: Questionnaires & Interviews", "Statistical Hypothesis Testing (t-test, Chi-Square, ANOVA)", "Academic Writing, Citations, Plagiarism & Viva Defense"),
            listOf("C.R. Kothari — Research Methodology: Methods and Techniques"),
            listOf("UGC Academic Integrity & Honours Project Guidelines")
        )
    )

    private val subjectCache = mutableMapOf<String, List<AcademicSubject>>()

    fun getUniversityByName(name: String): UniversityOption {
        return universities.firstOrNull { it.name.equals(name, ignoreCase = true) }
            ?: UniversityOption(
                id = "custom",
                name = name.ifBlank { "Andhra University (AU)" },
                shortName = name.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("").take(4).ifBlank { "UNI" },
                region = "Custom University",
                affiliatedNote = "Custom University Academic Profile"
            )
    }

    fun getCourseById(courseId: String): DegreeCourse =
        courses.firstOrNull { it.id == courseId } ?: courses.first()

    /**
     * Strictly regulation-isolated subjects. Never mixes R23, R24, R25, or R26 subjects!
     */
    fun getSubjects(
        regulation: String,
        courseId: String? = null,
        semester: Int? = null
    ): List<AcademicSubject> {
        val reg = RegulationYear.fromCode(regulation).code
        val allForReg = subjectCache.getOrPut(reg) {
            subjectSeeds.map { seed ->
                val regId = "${seed.courseId}_${seed.key}_r$reg"
                val regCode = "AU-R${reg.takeLast(2)}-${seed.baseCode}"
                val yearNo = ((seed.semester - 1) / 2) + 1
                val regSuffix = when (reg) {
                    "2023" -> "NEP 2023-24 Major/Minor Core"
                    "2024" -> "Revised 2024-25 Credit Framework"
                    "2025" -> "2025-26 Outcome-Based Syllabus"
                    else -> "2026+ Updated UG Honours Syllabus"
                }
                val units = AuBilingualContentBank.buildSyllabusUnits(seed.units, reg)
                val chapters = AuBilingualContentBank.chaptersFor(seed.key, seed.title, seed.units, reg)
                val syllabus = SyllabusDoc(
                    id = "syl_$regId",
                    subjectId = regId,
                    courseId = seed.courseId,
                    regulation = reg,
                    semester = seed.semester,
                    paperCode = regCode,
                    credits = seed.credits,
                    internalMarks = 25,
                    externalMarks = 75,
                    units = units,
                    textbooks = seed.textbooks,
                    referenceBooks = seed.references
                )
                AcademicSubject(
                    id = regId,
                    courseId = seed.courseId,
                    regulation = reg,
                    semester = seed.semester,
                    yearNumber = yearNo,
                    code = regCode,
                    title = seed.title,
                    credits = seed.credits,
                    overview = "${seed.overview} ($regSuffix)",
                    chapters = chapters,
                    syllabus = syllabus
                )
            }
        }
        return allForReg.filter { sub ->
            (courseId == null || sub.courseId == courseId) &&
                (semester == null || sub.semester == semester)
        }
    }

    fun getSubjectById(subjectId: String): AcademicSubject? {
        for (reg in RegulationYear.entries) {
            val found = getSubjects(reg.code).firstOrNull { it.id == subjectId }
            if (found != null) return found
        }
        return null
    }

    /**
     * Strictly regulation-isolated previous question papers filtered by course, semester, subject, and exam year.
     */
    fun getQuestionPapers(
        regulation: String,
        courseId: String? = null,
        semester: Int? = null,
        examYear: Int? = null
    ): List<QuestionPaperDoc> {
        val reg = RegulationYear.fromCode(regulation).code
        val regInt = reg.toIntOrNull() ?: 2024
        val validExamYears = listOf(regInt, (regInt + 1).coerceAtMost(2026)).distinct().sortedDescending()
        val subjects = getSubjects(reg, courseId, semester)
        val papers = mutableListOf<QuestionPaperDoc>()

        for (sub in subjects) {
            val courseName = getCourseById(sub.courseId).name
            for (yr in validExamYears) {
                if (examYear != null && yr != examYear) continue
                val session = if (sub.semester % 2 == 1) "Nov/Dec" else "Apr/May"
                val unitNames = sub.syllabus.units.map { it.title }
                val shortQs = listOf(
                    "Define and explain the core concepts of ${unitNames.getOrElse(0) { sub.title }}.",
                    "Write short notes on key classifications in ${unitNames.getOrElse(1) { sub.title }}.",
                    "Distinguish between the primary models discussed in ${unitNames.getOrElse(2) { sub.title }}.",
                    "Outline the practical significance of ${unitNames.getOrElse(3) { sub.title }}.",
                    "Explain important definitions and formulas from ${unitNames.getOrElse(4) { sub.title }}.",
                    "Briefly summarize the examination applications of ${sub.title} under Regulation R$reg.",
                    "Write a short analytical note with an example on ${unitNames.getOrElse(0) { sub.title }}.",
                    "List the advantages and limitations of techniques in ${unitNames.getOrElse(1) { sub.title }}."
                )
                val longQs = unitNames.mapIndexed { idx, uName ->
                    "Unit ${idx + 1}: (a) Discuss $uName in detail with neat diagrams/examples.  [OR]  (b) Critically examine the principles, methods, and real-world applications of $uName."
                }
                papers += QuestionPaperDoc(
                    id = "qp_${sub.id}_$yr",
                    subjectId = sub.id,
                    subjectName = sub.title,
                    courseId = sub.courseId,
                    courseName = courseName,
                    regulation = reg,
                    semester = sub.semester,
                    examYear = yr,
                    sessionLabel = session,
                    paperCode = "${sub.code}-$yr",
                    durationMinutes = 180,
                    maxMarks = 75,
                    partAShortQuestions = shortQs,
                    partBLongQuestions = longQs
                )
            }
        }
        return papers.sortedWith(compareByDescending<QuestionPaperDoc> { it.examYear }.thenBy { it.semester })
    }

    /**
     * Strictly regulation-isolated online MCQ Mock Tests.
     */
    fun getMockTests(
        regulation: String,
        courseId: String? = null,
        semester: Int? = null
    ): List<MockTestDoc> {
        val reg = RegulationYear.fromCode(regulation).code
        val subjects = getSubjects(reg, courseId, semester)
        return subjects.map { sub ->
            val seedKey = subjectSeeds.firstOrNull { sub.id.contains("_${it.key}_") }?.key ?: sub.id
            val unitTitles = sub.syllabus.units.map { it.title }
            val questions = AuBilingualContentBank.mcqsFor(seedKey, sub.title, unitTitles)
            MockTestDoc(
                id = "mock_${sub.id}",
                title = "${sub.title} — AU R$reg Exam Mock",
                subjectId = sub.id,
                subjectName = sub.title,
                courseId = sub.courseId,
                regulation = reg,
                semester = sub.semester,
                durationMinutes = 10,
                sourceTag = "AU R$reg PYQ + Model MCQs",
                questions = questions
            )
        }
    }

    fun getMockTestById(mockTestId: String): MockTestDoc? {
        for (reg in RegulationYear.entries) {
            val found = getMockTests(reg.code).firstOrNull { it.id == mockTestId }
            if (found != null) return found
        }
        return null
    }

    /**
     * Global Search across Courses, Subjects, Chapters, Topics, Syllabus, and Question Papers
     * with strict optional filters for course, semester, regulation, and academic year.
     */
    fun globalSearch(
        query: String,
        regulationFilter: String,
        courseFilterId: String? = null,
        semesterFilter: Int? = null,
        examYearFilter: Int? = null
    ): List<GlobalSearchResult> {
        val q = query.trim().lowercase()
        val reg = RegulationYear.fromCode(regulationFilter).code
        val results = mutableListOf<GlobalSearchResult>()

        // 1. Courses
        if (semesterFilter == null && examYearFilter == null) {
            courses.filter { courseFilterId == null || it.id == courseFilterId }.forEach { c ->
                val haystack = "${c.name} ${c.shortCode} ${c.stream} ${c.combinations.joinToString(" ")}".lowercase()
                if (q.isEmpty() || haystack.contains(q)) {
                    results += GlobalSearchResult(
                        id = "course_${c.id}",
                        type = "COURSE",
                        title = c.name,
                        subtitle = "${c.stream} • ${c.combinations.take(3).joinToString(", ")}",
                        courseId = c.id,
                        subjectId = "",
                        regulation = reg,
                        semester = 1
                    )
                }
            }
        }

        // 2. Subjects, Chapters & Syllabus Topics (Strictly scoped to active Regulation!)
        val subjects = getSubjects(reg, courseFilterId, semesterFilter)
        for (sub in subjects) {
            val courseName = getCourseById(sub.courseId).shortCode
            if (examYearFilter == null) {
                val subHaystack = "${sub.title} ${sub.code} ${sub.overview} sem ${sub.semester} year ${sub.yearNumber}".lowercase()
                if (q.isEmpty() || subHaystack.contains(q)) {
                    results += GlobalSearchResult(
                        id = "sub_${sub.id}",
                        type = "SUBJECT",
                        title = sub.title,
                        subtitle = "$courseName • Year ${sub.yearNumber} Sem ${sub.semester} • ${sub.code}",
                        courseId = sub.courseId,
                        subjectId = sub.id,
                        regulation = reg,
                        semester = sub.semester
                    )
                }
                sub.chapters.forEach { ch ->
                    val chHaystack = "${ch.title} ${ch.englishExplanation} ${ch.teluguExplanation} ${ch.importantQuestions.joinToString(" ")}".lowercase()
                    if (q.isNotEmpty() && chHaystack.contains(q)) {
                        results += GlobalSearchResult(
                            id = "ch_${ch.id}",
                            type = "CHAPTER",
                            title = "Unit ${ch.unitNumber}: ${ch.title}",
                            subtitle = "${sub.title} • Sem ${sub.semester} • R$reg",
                            courseId = sub.courseId,
                            subjectId = sub.id,
                            regulation = reg,
                            semester = sub.semester
                        )
                    }
                }
                sub.syllabus.units.forEach { unit ->
                    val topicMatch = unit.topics.firstOrNull { it.lowercase().contains(q) }
                    if (q.isNotEmpty() && (unit.title.lowercase().contains(q) || topicMatch != null)) {
                        results += GlobalSearchResult(
                            id = "topic_${sub.id}_${unit.unitNumber}",
                            type = "TOPIC",
                            title = topicMatch ?: unit.title,
                            subtitle = "Syllabus Unit ${unit.unitNumber} • ${sub.title} • R$reg",
                            courseId = sub.courseId,
                            subjectId = sub.id,
                            regulation = reg,
                            semester = sub.semester
                        )
                    }
                }
            }
        }

        // 3. Question Papers
        val papers = getQuestionPapers(reg, courseFilterId, semesterFilter, examYearFilter)
        for (paper in papers) {
            val paperHaystack = "${paper.subjectName} ${paper.courseName} ${paper.paperCode} ${paper.examYear} ${paper.sessionLabel} question paper pyq".lowercase()
            if (q.isEmpty() || paperHaystack.contains(q)) {
                results += GlobalSearchResult(
                    id = paper.id,
                    type = "PAPER",
                    title = "${paper.subjectName} (${paper.sessionLabel} ${paper.examYear})",
                    subtitle = "${paper.courseName} • Sem ${paper.semester} • ${paper.paperCode}",
                    courseId = paper.courseId,
                    subjectId = paper.subjectId,
                    regulation = reg,
                    semester = paper.semester,
                    academicYear = paper.examYear
                )
            }
        }

        return results.distinctBy { "${it.type}_${it.id}" }.take(40)
    }
}
