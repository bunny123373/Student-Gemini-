package com.example.data.catalog

import com.example.domain.model.RegulationUpdateSummary

internal data class SubjectSeed(
    val key: String,
    val courseId: String,
    val semester: Int,
    val baseCode: String,
    val title: String,
    val credits: Int,
    val overview: String,
    val units: List<String>,
    val textbooks: List<String>,
    val references: List<String>,
    val paperCategory: String = "Major Core",
    val minRegulation: Int = 2023,
    val updateNoteByReg: Map<String, String> = emptyMap()
)

/**
 * Complete Andhra University (AU) & APSCHE NEP Semester-wise (Year 1-3, Sem 1-6) Subject Catalog
 * across all 7 degree courses with real regulation-year curriculum updates (R23, R24, R25, R26+).
 */
internal object AuCurriculumSeeds {

    fun getRegulationUpdateSummary(regulation: String, courseName: String): RegulationUpdateSummary = when (regulation) {
        "2023" -> RegulationUpdateSummary(
            regulation = "2023",
            headline = "R23 NEP Single-Major UG Honours Launch — $courseName",
            highlights = listOf(
                "APSCHE 4-Year UG Honours Single-Major + Minor framework introduced from 2023-24.",
                "Mandatory General English, Second Language (Telugu/Hindi/Sanskrit) & Life Skill courses in Year 1.",
                "Community Service Project & Skill Enhancement Courses (SECs) integrated across Sem 1–6."
            )
        )
        "2024" -> RegulationUpdateSummary(
            regulation = "2024",
            headline = "R24 Revised Credit & Practical Framework — $courseName",
            highlights = listOf(
                "Streamlined 4-credit Major Core papers with updated 25 Internal + 75 External assessment split.",
                "Added hands-on Digital Literacy, Tally Prime GST, SQL Labs & Business Analytics papers.",
                "Updated Finance Act / GST provisions & mandatory Summer Internship before Sem 5."
            )
        )
        "2025" -> RegulationUpdateSummary(
            regulation = "2025",
            headline = "R25 Outcome-Based Syllabus + AI Skill Tracks — $courseName",
            highlights = listOf(
                "New Skill Enhancement papers: Generative AI for Business, Power BI Analytics & Cloud DevOps.",
                "Updated NEP Minor & Multidisciplinary tracks aligned with 2025-26 AU Board of Studies revisions.",
                "Enhanced industry case studies, Python automation & applied practical evaluation rubrics."
            )
        )
        else -> RegulationUpdateSummary(
            regulation = "2026",
            headline = "R26+ Latest UG Honours & AI-Ready Curriculum — $courseName",
            highlights = listOf(
                "Latest 2026+ AU / APSCHE revised papers with AI-ready electives & modern capstone tracks.",
                "Updated Indian tax compliance, Ind AS accounting standards, Cloud Security & Applied Data Science.",
                "Full Year 1–3 (Sem 1–6) syllabus progression ready for 3-year exit or 4th-year Honours Research."
            )
        )
    }

    val allSeeds: List<SubjectSeed> by lazy {
        bcomGeneralSeeds +
            bcomCaSeeds +
            bscSeeds +
            baSeeds +
            bbaSeeds +
            bcaSeeds +
            otherUgSeeds
    }

    // --- 1. B.COM GENERAL (Years 1–3, Sem 1–6) ---
    private val bcomGeneralSeeds = listOf(
        // Year 1 • Sem 1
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
            "bcom_eng1", "bcom_gen", 1, "ENG101", "General English – I (Praxis & Communication)", 3,
            "APSCHE common core English prose, poetry, listening skills, phonetics, grammar, and formal writing for Sem 1 degree students.",
            listOf("Listening Skills & Pronunciation Basics", "Speaking Skills: Greetings, Interviews & Etiquette", "Reading Comprehension & Prose Analysis", "Grammar: Tenses, Articles, Prepositions & Voice", "Paragraph Writing, Note-Making & Expansion"),
            listOf("APSCHE English Praxis Course – I"),
            listOf("Raymond Murphy — Essential English Grammar"),
            paperCategory = "Language"
        ),
        SubjectSeed(
            "bcom_lang1", "bcom_gen", 1, "TEL101", "Second Language – I (Telugu / Hindi / Sanskrit)", 3,
            "Classical and modern Telugu/Hindi/Sanskrit literature, grammar, translation, and essay composition prescribed by Andhra University.",
            listOf("Prachina Kavitvam (Classical Poetry)", "Adhunika Kavitvam (Modern Poetry)", "Gadya Bhagam (Prose & Essays)", "Vyakaranam (Sandhulu, Samasalu & Grammar)", "Anuvadam & Rachana (Translation & Precis)"),
            listOf("Andhra University Prescribed Telugu Sahitya Manjari – I"),
            listOf("APSCHE Second Language Handbook"),
            paperCategory = "Language"
        ),

        // Year 1 • Sem 2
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
            "bcom_eng2", "bcom_gen", 2, "ENG201", "General English – II (Business Writing & Literature)", 3,
            "Advanced reading skills, literary appreciation, resume writing, formal letters, reports, and soft skills for Sem 2.",
            listOf("Short Fiction & Dramatic Readings", "Vocabulary Building & Idiomatic Expressions", "Business Letters, Memos & Email Drafting", "Resume, Cover Letter & Job Interviews", "Report Writing & Presentation Skills"),
            listOf("APSCHE English Praxis Course – II"),
            listOf("Wren & Martin — High School English Grammar"),
            paperCategory = "Language"
        ),
        SubjectSeed(
            "bcom_diglit", "bcom_gen", 2, "SEC201", "Digital Literacy & Spreadsheet Accounting", 2,
            "Hands-on MS Excel accounting formulas, VLOOKUP, pivot tables, cloud office collaboration, and digital banking hygiene.",
            listOf("Digital Workspace & Cloud Collaboration", "Spreadsheet Formulas for Financial Calculations", "Pivot Tables, Charts & Business Dashboards", "Digital Payments, UPI & Cyber Safety", "Automated Invoice & Ledger Templates"),
            listOf("APSCHE Skill Enhancement Course — Digital Literacy"),
            listOf("Microsoft Excel Official Accounting Guides"),
            paperCategory = "Skill (SEC)",
            updateNoteByReg = mapOf("2024" to "R24 Revised", "2025" to "R25 Updated", "2026" to "R26+ Updated")
        ),

        // Year 2 • Sem 3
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
            "bcom_banking", "bcom_gen", 3, "BCG303", "Banking Theory & Practice", 4,
            "Central and commercial banking, RBI credit control, banker-customer relationship, negotiable instruments, and digital banking.",
            listOf("Evolution of Banking & Role of RBI", "Commercial Banks, RRBs & Cooperative Banks", "Banker-Customer Relationship & KYC Norms", "Negotiable Instruments: Cheques & Endorsements", "E-Banking, NEFT/RTGS, UPI & Banking Ombudsman"),
            listOf("E. Gordon & K. Natarajan — Banking Theory, Law and Practice"),
            listOf("K.C. Shekhar — Banking Theory and Practice")
        ),

        // Year 2 • Sem 4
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
            listOf("Finance Act Updated Amendments"),
            updateNoteByReg = mapOf("2024" to "Finance Act 24", "2025" to "Finance Act 25", "2026" to "Finance Act 26")
        ),
        SubjectSeed(
            "bcom_bus_law", "bcom_gen", 4, "BCG403", "Business Laws & Corporate Governance", 4,
            "Indian Contract Act 1872, Sale of Goods Act 1930, Consumer Protection Act 2019, LLP Act, and Company Law basics.",
            listOf("Indian Contract Act: Offer, Acceptance & Consideration", "Free Consent, Performance & Breach of Contract", "Special Contracts: Indemnity, Guarantee & Agency", "Sale of Goods Act 1930 & Unpaid Seller Rights", "Consumer Protection Act 2019 & Cyber Law Basics"),
            listOf("N.D. Kapoor — Elements of Mercantile Law"),
            listOf("Avtar Singh — Contract and Specific Relief")
        ),

        // Year 3 • Sem 5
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
            "bcom_indas", "bcom_gen", 5, "BCG503", "Financial Reporting & Indian Accounting Standards", 4,
            "Ind AS framework, IFRS convergence, revenue recognition, leases, consolidated financial statements, and corporate disclosures.",
            listOf("Conceptual Framework & IFRS / Ind AS Convergence", "Presentation of Financial Statements (Ind AS 1)", "Inventories, PPE & Intangible Assets (Ind AS 2, 16, 38)", "Revenue Recognition & Leases (Ind AS 115, 116)", "Consolidated Financial Statements & ESG Disclosures"),
            listOf("D.S. Rawat — Students' Guide to Accounting Standards"),
            listOf("MCA & ICAI Ind AS Compendium"),
            paperCategory = "Elective"
        ),
        SubjectSeed(
            "bcom_genai", "bcom_gen", 5, "SEC501", "Generative AI & Analytics for Commerce", 2,
            "AI-assisted financial analysis, automated reconciliation prompts, Power BI KPI dashboards, and ethical data governance for commerce grads.",
            listOf("AI & Automation Landscape in Modern Accounting", "Prompt Engineering for Financial Summarization", "Data Modeling & Power BI Executive Dashboards", "Automated Audit Anomaly Detection", "AI Governance, Privacy & Compliance"),
            listOf("APSCHE 2025 Skill Track — AI Tools for Commerce"),
            listOf("ICAI Digital Accounting & Assurance Board Guides"),
            paperCategory = "Skill (SEC)",
            minRegulation = 2025,
            updateNoteByReg = mapOf("2025" to "R25 New", "2026" to "R26+ New")
        ),

        // Year 3 • Sem 6
        SubjectSeed(
            "bcom_fin_mkts", "bcom_gen", 6, "BCG601", "Financial Markets & Banking Services", 4,
            "Indian financial system, RBI monetary policy, money market instruments, SEBI capital markets, mutual funds, and digital banking.",
            listOf("Indian Financial System & RBI Role", "Money Market & Capital Market Instruments", "Stock Exchanges (NSE/BSE) & SEBI Regulations", "Commercial Banking, NPAs & Basel Norms", "FinTech, UPI, Mutual Funds & Insurance"),
            listOf("L.M. Bhole — Financial Institutions & Markets", "Gordon & Natarajan — Financial Markets & Services"),
            listOf("RBI Annual Reports & SEBI Investor Handbook")
        ),
        SubjectSeed(
            "bcom_adv_corp", "bcom_gen", 6, "BCG602", "Advanced Corporate Accounting & Liquidation", 4,
            "Holding company consolidated balance sheets, banking and insurance company accounts, liquidation statements, and buyback of shares.",
            listOf("Holding & Subsidiary Company Consolidation", "Accounting for Banking Companies (Form A & B)", "Accounts of General & Life Insurance Companies", "Liquidation of Companies & Liquidator's Statement", "Buyback of Shares & Forensic Accounting Basics"),
            listOf("S.P. Jain & K.L. Narang — Corporate Accounting Vol. II"),
            listOf("M.C. Shukla & T.S. Grewal — Advanced Accounts")
        ),
        SubjectSeed(
            "bcom_intern6", "bcom_gen", 6, "SEC601", "Commerce Internship, Tally Audit & Project Viva", 4,
            "Applied capstone internship with CA firms, banks, or MSMEs: GST reconciliation report, financial ratio analysis, and viva defense.",
            listOf("Selecting Industry Partner & Internship Charter", "Live Bookkeeping, GST Reconciliation & Vouching", "Ratio Analysis & Cash Flow Interpretation", "Project Report Structuring & Documentation", "Viva Voce Presentation & Peer Review"),
            listOf("APSCHE UG Honours Internship Manual"),
            listOf("Andhra University Project Assessment Guidelines"),
            paperCategory = "Skill (SEC)"
        )
    )

    // --- 2. B.COM COMPUTER APPLICATIONS (Years 1–3, Sem 1–6) ---
    private val bcomCaSeeds = listOf(
        // Year 1 • Sem 1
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
            "bcomca_eng1", "bcom_ca", 1, "ENG101", "General English – I & Business Communication", 3,
            "Core English communication, workplace grammar, comprehension, and structured business writing.",
            listOf("Listening & Phonetic Clarity", "Grammar Essentials & Sentence Patterns", "Reading Comprehension & Summary Writing", "Formal Letters & Digital Etiquette", "Oral Presentation & Group Communication"),
            listOf("APSCHE English Praxis Course – I"),
            listOf("Meenakshi Raman — Business Communication"),
            paperCategory = "Language"
        ),

        // Year 1 • Sem 2
        SubjectSeed(
            "bcomca_c", "bcom_ca", 2, "BCC201", "Programming in C for Business", 4,
            "Algorithms, flowcharts, C operators, loops, arrays, functions, structures, and file handling for billing and payroll automation.",
            listOf("Algorithms, Flowcharts & C Tokens", "Control Structures & Looping Statements", "Arrays, Strings & Matrix Operations", "User-Defined Functions & Recursion", "Structures, Unions, Pointers & Files"),
            listOf("E. Balagurusamy — Programming in ANSI C"),
            listOf("Yashavant Kanetkar — Let Us C")
        ),
        SubjectSeed(
            "bcomca_advacc", "bcom_ca", 2, "BCC202", "Advanced Financial Accounting", 4,
            "Non-profit organizations, consignment, joint ventures, partnership accounts, and branch/departmental accounts.",
            listOf("Non-Profit Organization Final Accounts", "Consignment & Joint Venture Accounting", "Partnership Admission & Retirement", "Dissolution & Insolvency of Partners", "Departmental & Branch Accounts"),
            listOf("M.C. Shukla & T.S. Grewal — Advanced Accounts"),
            listOf("S.P. Jain & K.L. Narang — Advanced Accountancy")
        ),
        SubjectSeed(
            "bcomca_web2", "bcom_ca", 2, "BCC203", "Web Applications Development (HTML5 & CSS3)", 3,
            "Semantic HTML5, responsive CSS Flexbox/Grid, forms, JavaScript DOM validation, and commercial storefront prototypes.",
            listOf("Web Architecture, HTTP & HTML5 Elements", "Forms, Tables, Media & Accessibility", "CSS3 Box Model, Flexbox & Responsive Grids", "JavaScript Basics & Form Validation", "Deploying Static Business Storefronts"),
            listOf("Jon Duckett — HTML & CSS"),
            listOf("MDN Web Docs — HTML5 & CSS3 Reference"),
            paperCategory = "Skill (SEC)",
            updateNoteByReg = mapOf("2024" to "R24 Revised", "2025" to "R25 Updated")
        ),

        // Year 2 • Sem 3
        SubjectSeed(
            "bcomca_dbms", "bcom_ca", 3, "BCC301", "Database Management Systems (RDBMS & SQL)", 4,
            "ER diagrams, relational algebra, normalization (1NF–BCNF), SQL DDL/DML/Joins, and PL/SQL triggers for commercial databases.",
            listOf("DBMS Architecture & ER Modeling", "Relational Model & Integrity Constraints", "Normalization (1NF, 2NF, 3NF, BCNF)", "SQL Queries, Joins, Views & Subqueries", "Transactions, Concurrency & PL/SQL Basics"),
            listOf("Korth & Silberschatz — Database System Concepts", "Elmasri & Navathe — Fundamentals of Database Systems"),
            listOf("Ivan Bayross — SQL, PL/SQL")
        ),
        SubjectSeed(
            "bcomca_stat3", "bcom_ca", 3, "BCC302", "Business Statistics & Quantitative Techniques", 4,
            "Statistical averages, dispersion, correlation, regression, index numbers, and probability for business forecasting.",
            listOf("Data Classification & Graphical Representation", "Measures of Central Tendency & Dispersion", "Skewness, Moments & Kurtosis", "Correlation & Linear Regression Models", "Index Numbers & Time Series Forecasting"),
            listOf("S.P. Gupta — Statistical Methods"),
            listOf("S.C. Gupta — Fundamentals of Statistics")
        ),
        SubjectSeed(
            "bcomca_corp3", "bcom_ca", 3, "BCC303", "Corporate Accounting", 4,
            "Share capital, debentures, valuation of goodwill/shares, Schedule III statements, and company amalgamation.",
            listOf("Issue, Forfeiture & Reissue of Shares", "Debentures Issue & Redemption Methods", "Goodwill & Share Valuation Techniques", "Company Final Accounts (Schedule III)", "Amalgamation, Absorption & Reconstruction"),
            listOf("R.L. Gupta — Corporate Accounting"),
            listOf("S.N. Maheshwari — Corporate Accounting")
        ),

        // Year 2 • Sem 4
        SubjectSeed(
            "bcomca_tally", "bcom_ca", 4, "BCC401", "Accounting Packages (Tally Prime & GST)", 4,
            "Company creation, ledger groups, voucher entry, inventory management, GST invoicing, TDS, and automated financial reports.",
            listOf("Company Creation & Ledger Configuration", "Accounting Vouchers & Day Book", "Inventory Control, Stock Groups & Batches", "GST Computation, GSTR-1 & GSTR-3B Reports", "Payroll, TDS & Backup Security"),
            listOf("A.K. Nadhani — Implementing Tally Prime"),
            listOf("Tally Education Official Reference"),
            paperCategory = "Skill (SEC)"
        ),
        SubjectSeed(
            "bcomca_cost4", "bcom_ca", 4, "BCC402", "Cost & Management Accounting", 4,
            "Cost classification, material/labour costing, overheads, marginal costing, CVP analysis, and variance control.",
            listOf("Cost Sheet & Elements of Cost", "Material EOQ, FIFO/LIFO & Labour Plans", "Overhead Apportionment & Machine Hour Rate", "Process & Contract Costing", "Marginal Costing, Break-Even & Budgets"),
            listOf("M.N. Arora — Cost Accounting"),
            listOf("S.P. Jain & K.L. Narang — Cost Accounting")
        ),
        SubjectSeed(
            "bcomca_oop4", "bcom_ca", 4, "BCC403", "Object Oriented Programming (C++ / Java)", 4,
            "Classes, objects, encapsulation, inheritance, polymorphism, exception handling, and file processing for commercial apps.",
            listOf("OOP Paradigm, Classes & Objects", "Constructors, Destructors & Operator Overloading", "Inheritance & Runtime Polymorphism", "Templates / Generics & Exception Handling", "File I/O & Mini Billing System Design"),
            listOf("E. Balagurusamy — Object Oriented Programming with C++"),
            listOf("Herbert Schildt — Java Complete Reference")
        ),

        // Year 3 • Sem 5
        SubjectSeed(
            "bcomca_ecom", "bcom_ca", 5, "BCC501", "E-Commerce & Digital Marketing", 4,
            "B2B/B2C business models, digital payment gateways, SEO/SEM analytics, CRM, and IT Act 2000 compliance.",
            listOf("E-Commerce Models & Architecture", "Electronic Payment Systems & UPI Security", "Digital Marketing, SEO & Social Analytics", "CRM, Logistics & Marketplace Operations", "Cyber Laws, Digital Signatures & IT Act"),
            listOf("P.T. Joseph — E-Commerce: An Indian Perspective"),
            listOf("Ravi Kalakota — Frontiers of Electronic Commerce")
        ),
        SubjectSeed(
            "bcomca_tax5", "bcom_ca", 5, "BCC502", "Income Tax & GST E-Filing", 4,
            "Heads of income, e-filing ITR portals, GST registration, Input Tax Credit reconciliation, and e-way bill workflows.",
            listOf("Residential Status & Exempted Incomes", "Computation of Salary, House Property & Business Income", "Deductions, Advance Tax & ITR E-Filing", "GST Levy, ITC Reconciliation & GSTR-2B", "E-Invoicing, E-Way Bill & Tax Portal Practice"),
            listOf("V.K. Singhania — Students' Guide to Income Tax"),
            listOf("V.S. Datey — GST Ready Reckoner")
        ),
        SubjectSeed(
            "bcomca_bi5", "bcom_ca", 5, "BCC503", "Business Analytics with Excel & Power BI", 4,
            "Data cleaning with Power Query, DAX measures, interactive sales/financial KPI dashboards, and executive storytelling.",
            listOf("Business Intelligence & Data Modeling Basics", "Power Query ETL & Data Transformation", "DAX Formulas, Calculated Columns & Measures", "Interactive Financial & Sales Dashboards", "Automated Reporting & Decision Insights"),
            listOf("Alberto Ferrari — Analyzing Data with Power BI"),
            listOf("APSCHE B.Com CA Analytics Lab Manual"),
            paperCategory = "Skill (SEC)",
            updateNoteByReg = mapOf("2024" to "R24 New", "2025" to "R25 Updated", "2026" to "R26+ Core")
        ),

        // Year 3 • Sem 6
        SubjectSeed(
            "bcomca_python", "bcom_ca", 6, "BCC601", "Python & Business Data Analytics", 4,
            "Python data structures, Pandas DataFrames, financial trend visualization, and automated commercial KPI dashboards.",
            listOf("Python Basics, Lists, Tuples & Dictionaries", "Functions, Modules & CSV File Handling", "Data Cleaning with NumPy & Pandas", "Business Visualization & Charting", "Applied Financial Forecasting Project"),
            listOf("Wes McKinney — Python for Data Analysis", "Mark Lutz — Learning Python"),
            listOf("Allen Downey — Think Python")
        ),
        SubjectSeed(
            "bcomca_audit6", "bcom_ca", 6, "BCC602", "Auditing & Information Systems Audit", 4,
            "Audit planning, vouching, verification, Computer Assisted Audit Techniques (CAATs), and ERP internal controls.",
            listOf("Audit Fundamentals & Internal Control Systems", "Vouching & Verification of Financial Records", "Auditing in Computerized & ERP Environments", "CAATs, Data Integrity & Cyber Controls", "Company Auditor Report & Professional Ethics"),
            listOf("B.N. Tandon — Practical Auditing"),
            listOf("ICAI Information Systems Audit Guidelines")
        ),
        SubjectSeed(
            "bcomca_erp6", "bcom_ca", 6, "BCC603", "Cloud ERP & Accounting Information Systems", 4,
            "Enterprise accounting workflows, order-to-cash and procure-to-pay cycles, cloud ERP modules, and capstone project.",
            listOf("Accounting Information Systems Architecture", "Revenue & Expenditure Transaction Cycles", "Cloud ERP Modules (Finance, Inventory, HR)", "Data Security, Access Controls & Backups", "B.Com CA Final Industry Project & Viva"),
            listOf("Romney & Steinbart — Accounting Information Systems"),
            listOf("APSCHE B.Com CA Capstone Guidelines"),
            paperCategory = "Elective",
            updateNoteByReg = mapOf("2025" to "R25 New", "2026" to "R26+ New")
        )
    )

    // --- 3. B.SC (ALL COMBINATIONS: MPCs, MSCs, MPC, BZC, CBZ, Data Science) ---
    private val bscSeeds = listOf(
        // Year 1 • Sem 1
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
            "bsc_c1", "bsc_all", 1, "BSC103", "Problem Solving in C (Computer Science — MPCs/MSCs)", 4,
            "Structured programming in C, control flow, arrays, pointers, functions, structures, and scientific file I/O.",
            listOf("Computer Basics, Algorithms & C Tokens", "Conditional Branching & Loop Constructs", "Arrays, Strings & Matrix Computations", "Functions, Recursion & Pointer Arithmetic", "Structures, Dynamic Memory & File Handling"),
            listOf("E. Balagurusamy — Programming in ANSI C"),
            listOf("Reema Thareja — Computer Fundamentals and Programming in C")
        ),
        SubjectSeed(
            "bsc_eng1", "bsc_all", 1, "ENG101", "General English – I (Scientific & Academic Praxis)", 3,
            "Academic reading, technical vocabulary, grammar precision, and clear scientific communication for B.Sc Sem 1.",
            listOf("Listening & Scientific Pronunciation", "Academic Grammar & Sentence Correction", "Comprehension of Science Essays", "Summarizing & Lab Report Writing", "Oral Presentations & Seminar Etiquette"),
            listOf("APSCHE English Praxis Course – I"),
            listOf("Michael Swan — Practical English Usage"),
            paperCategory = "Language"
        ),

        // Year 1 • Sem 2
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
            "bsc_math2", "bsc_all", 2, "BSC203", "Three-Dimensional Analytical Solid Geometry (Math)", 4,
            "Planes, right lines in 3D space, spheres, cones, cylinders, and conicoids with vector geometry applications.",
            listOf("The Plane & Angle Between Planes", "The Right Line & Coplanar Lines", "The Sphere & Orthogonal Spheres", "The Cone & Enveloping Cone", "The Cylinder & Central Conicoids"),
            listOf("Shanti Narayan — Analytical Solid Geometry"),
            listOf("P.K. Jain & Khaleel Ahmad — Analytical Geometry of 3D")
        ),

        // Year 2 • Sem 3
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
            "bsc_math3", "bsc_all", 3, "BSC303", "Abstract Algebra (Groups, Rings & Homomorphisms)", 4,
            "Groups, subgroups, Lagrange's theorem, normal subgroups, cyclic and permutation groups, homomorphisms, and rings.",
            listOf("Binary Operations, Groups & Subgroups", "Normal Subgroups, Cosets & Lagrange's Theorem", "Group Homomorphisms & Isomorphism Theorems", "Cyclic Groups & Permutation Groups", "Rings, Integral Domains, Ideals & Fields"),
            listOf("I.N. Herstein — Topics in Algebra"),
            listOf("Joseph A. Gallian — Contemporary Abstract Algebra")
        ),
        SubjectSeed(
            "bsc_phy3", "bsc_all", 3, "BSC304", "Heat, Thermodynamics & Optics (Physics)", 4,
            "Laws of thermodynamics, Carnot engine, entropy, Maxwell relations, interference, diffraction, polarization, and lasers.",
            listOf("Kinetic Theory & Laws of Thermodynamics", "Entropy, Thermodynamic Potentials & Maxwell Relations", "Interference: Newton's Rings & Michelson Interferometer", "Fresnel & Fraunhofer Diffraction", "Polarization, Lasers & Optical Fibers"),
            listOf("Brij Lal & Subrahmanyam — Heat and Thermodynamics & Optics"),
            listOf("Ajoy Ghatak — Optics")
        ),

        // Year 2 • Sem 4
        SubjectSeed(
            "bsc_dbms4", "bsc_all", 4, "BSC401", "Database Management Systems & SQL (B.Sc CS)", 4,
            "Relational database design, ER modeling, normal forms, SQL queries, indexing, transactions, and recovery.",
            listOf("Database Architecture & ER Diagrams", "Relational Algebra & Codd's Rules", "Functional Dependencies & Normalization", "SQL DDL, DML, Joins & Aggregate Functions", "ACID Transactions, Locking & Recovery"),
            listOf("Silberschatz, Korth & Sudarshan — Database System Concepts"),
            listOf("Raghu Ramakrishnan — Database Management Systems")
        ),
        SubjectSeed(
            "bsc_math4", "bsc_all", 4, "BSC402", "Real Analysis & Linear Algebra (Mathematics)", 4,
            "Real sequences, infinite series, continuity, differentiability, Riemann integration, vector spaces, and eigenvalues.",
            listOf("Real Numbers, Sequences & Convergence Tests", "Infinite Series, Continuity & Mean Value Theorems", "Riemann Integration & Improper Integrals", "Vector Spaces, Basis & Linear Transformations", "Eigenvalues, Eigenvectors & Cayley-Hamilton Theorem"),
            listOf("S.C. Malik & Savita Arora — Mathematical Analysis"),
            listOf("Kenneth Hoffman & Ray Kunze — Linear Algebra")
        ),
        SubjectSeed(
            "bsc_zoo4", "bsc_all", 4, "BSC403", "Animal Diversity, Cell Biology & Genetics (BZC)", 4,
            "Non-chordate & chordate taxonomy, eukaryotic cell organelles, mitosis/meiosis, Mendelian genetics, and human physiology.",
            listOf("Invertebrate & Vertebrate Comparative Anatomy", "Cell Ultrastructure, Membrane Transport & Signaling", "Cell Cycle, Mitosis, Meiosis & Chromosomes", "Mendelian Inheritance, Linkage & Mutations", "Human Digestion, Respiration & Neural Control"),
            listOf("R.L. Kotpal — Modern Text Book of Zoology"),
            listOf("P.S. Verma & V.K. Agarwal — Cell Biology & Genetics")
        ),

        // Year 3 • Sem 5
        SubjectSeed(
            "bsc_java5", "bsc_all", 5, "BSC501", "Object Oriented Programming with Java", 4,
            "JVM architecture, classes, inheritance, interfaces, exception handling, multithreading, collections, and JDBC.",
            listOf("OOP Concepts, Classes, Objects & Constructors", "Inheritance, Polymorphism, Packages & Interfaces", "Exception Handling & Multithreading", "Java Collections Framework & I/O Streams", "Swing GUI, Event Handling & JDBC Connectivity"),
            listOf("Herbert Schildt — Java: The Complete Reference", "E. Balagurusamy — Programming with Java"),
            listOf("Kathy Sierra — Head First Java")
        ),
        SubjectSeed(
            "bsc_phy5", "bsc_all", 5, "BSC502", "Electricity, Magnetism & Digital Electronics", 4,
            "Electrostatics, Gauss law, Maxwell equations, AC circuits, semiconductors, op-amps, logic gates, and flip-flops.",
            listOf("Electrostatics, Gauss Law & Dielectrics", "Magnetostatics, Electromagnetic Induction & Maxwell Equations", "Alternating Current Circuits & Resonance", "Semiconductor Diodes, Transistors & Amplifiers", "Boolean Algebra, Logic Gates & Sequential Circuits"),
            listOf("D.J. Griffiths — Introduction to Electrodynamics"),
            listOf("V.K. Mehta — Principles of Electronics")
        ),
        SubjectSeed(
            "bsc_chem5", "bsc_all", 5, "BSC503", "Spectroscopy & Analytical Chemistry (BZC/MPC)", 4,
            "UV-Vis, IR, NMR, Mass spectroscopy, chromatography (HPLC/GC), green chemistry, and pharmaceutical analysis.",
            listOf("UV-Visible & Infrared (IR) Spectroscopy", "Nuclear Magnetic Resonance (NMR) & Mass Spectrometry", "Chromatography: TLC, Column, HPLC & GC", "Electroanalytical & Thermal Methods", "Green Chemistry & Quality Control Analysis"),
            listOf("Y.R. Sharma — Elementary Organic Spectroscopy"),
            listOf("Douglas A. Skoog — Fundamentals of Analytical Chemistry")
        ),

        // Year 3 • Sem 6
        SubjectSeed(
            "bsc_dsci6", "bsc_all", 6, "BSC601", "Machine Learning & Data Science Foundations", 4,
            "Supervised and unsupervised learning, linear/logistic regression, decision trees, clustering, and model evaluation metrics.",
            listOf("Data Science Lifecycle & Feature Engineering", "Linear & Logistic Regression Models", "Decision Trees, Random Forests & Naive Bayes", "K-Means Clustering & PCA Dimensionality Reduction", "Cross-Validation, ROC-AUC & Capstone Deployment"),
            listOf("Aurélien Géron — Hands-On Machine Learning", "Tom Mitchell — Machine Learning"),
            listOf("Gareth James — An Introduction to Statistical Learning"),
            updateNoteByReg = mapOf("2024" to "R24 Revised", "2025" to "R25 Core", "2026" to "R26+ Core")
        ),
        SubjectSeed(
            "bsc_cloud6", "bsc_all", 6, "BSC602", "Web Technologies & Cloud Computing", 4,
            "Responsive web apps, REST APIs, Node/Python web services, virtualization, AWS/GCP cloud architectures, and containerization.",
            listOf("Modern HTML5, CSS3 & Asynchronous JavaScript", "Server-Side REST APIs & JSON Web Tokens", "Cloud Computing Models (IaaS, PaaS, SaaS)", "Virtualization, Containers & Serverless Functions", "Cloud Security, Scalability & Deployment"),
            listOf("Rajkumar Buyya — Mastering Cloud Computing"),
            listOf("MDN & Google Cloud Architecture Guides"),
            paperCategory = "Elective",
            updateNoteByReg = mapOf("2025" to "R25 New", "2026" to "R26+ Updated")
        ),
        SubjectSeed(
            "bsc_molbio6", "bsc_all", 6, "BSC603", "Molecular Biology & Applied Genetics (BZC/Biotech)", 4,
            "DNA replication, transcription, genetic code, lac operon gene regulation, CRISPR editing, and medical biotechnology.",
            listOf("DNA Structure, Replication & Repair Mechanisms", "Transcription, RNA Processing & Genetic Code", "Translation & Post-Translational Modifications", "Gene Regulation in Prokaryotes (Lac/Trp Operon)", "Recombinant DNA, PCR, CRISPR & Genomics"),
            listOf("James D. Watson — Molecular Biology of the Gene"),
            listOf("David Freifelder — Molecular Biology")
        )
    )

    // --- 4. B.A (ALL GROUPS: HEP, EHP, Public Admin, Literature) ---
    private val baSeeds = listOf(
        // Year 1 • Sem 1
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
            "ba_pol1", "ba_all", 1, "BAA103", "Introduction to Political Science (HEP/EHP)", 4,
            "Nature of political science, theories of state origin, sovereignty, liberty, equality, justice, rights, and democracy.",
            listOf("Meaning, Scope & Approaches to Political Science", "State, Sovereignty & Theories of Origin", "Liberty, Equality, Justice & Human Rights", "Democracy, Electoral Systems & Public Opinion", "Political Parties, Pressure Groups & Secularism"),
            listOf("O.P. Gauba — An Introduction to Political Theory"),
            listOf("Andrew Heywood — Political Theory")
        ),
        SubjectSeed(
            "ba_eng1", "ba_all", 1, "ENG101", "General English – I (Humanities Praxis)", 3,
            "Literary prose, poetry, grammar, critical reading, and academic essay skills for B.A Sem 1.",
            listOf("Listening, Stress & Intonation", "Prose & Poetry Critical Appreciation", "Grammar, Syntax & Vocabulary", "Precis, Paragraph & Dialogue Writing", "Public Speaking & Seminar Skills"),
            listOf("APSCHE English Praxis Course – I"),
            listOf("M.H. Abrams — A Glossary of Literary Terms"),
            paperCategory = "Language"
        ),

        // Year 1 • Sem 2
        SubjectSeed(
            "ba_pol2", "ba_all", 2, "BAA201", "Basic Organs of Government & Indian Constitution", 4,
            "Preamble, Fundamental Rights & DPSP, Parliament, Union Executive, Supreme Court, Federalism, and Constitutional Amendments.",
            listOf("Making of Indian Constitution & Preamble", "Fundamental Rights, Duties & DPSP", "Union Executive: President & Prime Minister", "Parliament & State Legislatures", "Supreme Court, Judicial Review & Federalism"),
            listOf("M. Laxmikanth — Indian Polity", "D.D. Basu — Introduction to the Constitution of India"),
            listOf("Subhash Kashyap — Our Constitution")
        ),
        SubjectSeed(
            "ba_hist2", "ba_all", 2, "BAA202", "Medieval Indian History & Culture (600–1707 CE)", 4,
            "Kakatiyas & Vijayanagara Empire in Andhra, Delhi Sultanate administration, Bhakti & Sufi movements, and Mughal polity.",
            listOf("Early Medieval Kingdoms: Pallavas, Chalukyas & Cholas", "Kakatiyas & Vijayanagara Empire (Sri Krishnadevaraya)", "Delhi Sultanate Polity & Economic Reforms", "Bhakti & Sufi Socio-Religious Movements", "Mughal Administration, Art & Architecture"),
            listOf("Satish Chandra — History of Medieval India"),
            listOf("P. Raghunadha Rao — History of Modern Andhra")
        ),
        SubjectSeed(
            "ba_soc2", "ba_all", 2, "BAA203", "Fundamentals of Sociology & Indian Society", 3,
            "Social institutions, caste/class stratification, social mobility, rural-urban dynamics, and constitutional social justice.",
            listOf("Sociology Scope, Culture & Socialization", "Family, Marriage, Kinship & Education", "Social Stratification & Mobility in India", "Rural-Urban Transformation & Social Change", "Social Legislation & Empowerment"),
            listOf("C.N. Shankar Rao — Sociology"),
            listOf("M.N. Srinivas — Social Change in Modern India"),
            paperCategory = "Elective"
        ),

        // Year 2 • Sem 3
        SubjectSeed(
            "ba_macro3", "ba_all", 3, "BAA301", "Macroeconomic Analysis", 4,
            "National income accounting (GDP/GNP), Classical vs Keynesian employment theory, consumption function, inflation, and monetary policy.",
            listOf("National Income Concepts & Measurement", "Classical & Keynesian Theory of Employment", "Consumption, Investment & Multiplier", "Money Supply, Inflation & Business Cycles", "Monetary Policy (RBI) & Fiscal Policy"),
            listOf("M.L. Jhingan — Macroeconomic Theory", "H.L. Ahuja — Macroeconomics"),
            listOf("Dornbusch & Fischer — Macroeconomics")
        ),
        SubjectSeed(
            "ba_hist3", "ba_all", 3, "BAA302", "Modern Indian History & Freedom Movement (1707–1947)", 4,
            "British expansion, 1857 Revolt, socio-religious reforms, Gandhian era, Quit India Movement, and Andhra freedom fighters.",
            listOf("Advent of Europeans & British Consolidation", "Economic Impact of Colonialism & 1857 Revolt", "Socio-Religious Reform Movements (Brahmo, Arya Samaj, Kandukuri)", "Indian National Congress & Gandhian Mass Movements", "Subhas Chandra Bose, Independence & Integration"),
            listOf("Bipan Chandra — India's Struggle for Independence"),
            listOf("Sumit Sarkar — Modern India")
        ),
        SubjectSeed(
            "ba_pol3", "ba_all", 3, "BAA303", "Indian & Western Political Thought", 4,
            "Plato, Aristotle, Locke, Rousseau, Marx alongside Kautilya, Gandhi, Ambedkar, and Nehru's constitutional ideas.",
            listOf("Classical Greek Thought: Plato & Aristotle", "Social Contract: Hobbes, Locke & Rousseau", "Utilitarianism & Marxism (Mill & Karl Marx)", "Ancient & Modern Indian Thought: Kautilya & Vivekananda", "Gandhi, Dr. B.R. Ambedkar & Democratic Socialism"),
            listOf("Subrata Mukherjee & Sushila Ramaswamy — Western Political Thought"),
            listOf("V.R. Mehta — Foundations of Indian Political Thought")
        ),

        // Year 2 • Sem 4
        SubjectSeed(
            "ba_pubad4", "ba_all", 4, "BAA401", "Indian Administration & Governance", 4,
            "Central Secretariat, UPSC & Civil Services, State Administration in Andhra Pradesh, District Collector role, and Panchayati Raj.",
            listOf("Evolution of Indian Administration", "Union Cabinet Secretariat & NITI Aayog", "State Administration & Secretariat (AP Focus)", "District Administration & Role of Collector", "73rd/74th Amendments, Gram Sachivalayam & E-Governance"),
            listOf("Ramesh K. Arora — Indian Public Administration", "M. Laxmikanth — Public Administration"),
            listOf("2nd ARC Reports on Governance")
        ),
        SubjectSeed(
            "ba_pubfin4", "ba_all", 4, "BAA402", "Public Finance, Budgeting & Fiscal Policy", 4,
            "Public vs private finance, canons of taxation, GST & direct taxes, public debt, Union/State budgets, and Finance Commission.",
            listOf("Scope of Public Finance & Maximum Social Advantage", "Public Expenditure Theories & Growth in India", "Taxation Principles, Incidence & GST Overview", "Public Debt Management & Deficit Financing", "Union Budget Process & Finance Commission"),
            listOf("H.L. Bhatia — Public Finance"),
            listOf("Musgrave & Musgrave — Public Finance in Theory and Practice")
        ),
        SubjectSeed(
            "ba_aphist4", "ba_all", 4, "BAA403", "History & Culture of Modern Andhra Pradesh", 4,
            "British rule in Coastal Andhra & Rayalaseema, social reformers, Vandemataram & Andhra movement, and formation of Andhra Pradesh.",
            listOf("Coastal Andhra & Ceded Districts under British Rule", "Sir Arthur Cotton, Kandukuri Veeresalingam & Gurajada", "Nationalist Movement in Andhra (Alluri Sitarama Raju)", "Andhra Mahasabha & Formation of Andhra State 1953", "Linguistic Reorganization 1956 to Modern AP Heritage"),
            listOf("P. Raghunadha Rao — History of Modern Andhra Pradesh"),
            listOf("V. Ramakrishna — Social Reform in Andhra")
        ),

        // Year 3 • Sem 5
        SubjectSeed(
            "ba_ind_econ5", "ba_all", 5, "BAA501", "Indian & Andhra Pradesh Economy", 4,
            "Demographic dividend, agriculture & green revolution, industrial policy, LPG reforms 1991, and Andhra Pradesh state economic indicators.",
            listOf("Characteristics of Indian Economy & Demographics", "Agriculture, MSP & Rural Development", "Industrial Policy & 1991 Economic Reforms", "Foreign Trade, Balance of Payments & WTO", "Andhra Pradesh Economy: Ports, IT & Agriculture"),
            listOf("Misra & Puri — Indian Economy", "Datt & Sundharam — Indian Economy"),
            listOf("AP Socio-Economic Survey Latest Edition")
        ),
        SubjectSeed(
            "ba_compol5", "ba_all", 5, "BAA502", "Comparative Government & Constitutional Systems", 4,
            "Comparative analysis of UK Parliamentary, US Presidential, Swiss Direct Democracy, and Indian Federal systems.",
            listOf("Approaches to Comparative Politics", "British Parliamentary System & Rule of Law", "US Presidential System & Checks and Balances", "Swiss Federalism & Direct Democracy", "Comparative Judiciary & Constitutional Amendments"),
            listOf("J.C. Johari — Comparative Politics"),
            listOf("A.C. Kapur — Select Constitutions")
        ),
        SubjectSeed(
            "ba_world5", "ba_all", 5, "BAA503", "Modern World History (1789–1991)", 4,
            "French Revolution, Industrial Revolution, Unification of Italy/Germany, World Wars I & II, Cold War, and decolonization.",
            listOf("French Revolution, Napoleon & Congress of Vienna", "Industrial Revolution & Rise of Nationalism", "World War I, Russian Revolution & League of Nations", "World War II, United Nations & Decolonization", "Cold War Geopolitics & End of USSR 1991"),
            listOf("Arjun Dev — History of the World"),
            listOf("Norman Lowe — Mastering Modern World History")
        ),

        // Year 3 • Sem 6
        SubjectSeed(
            "ba_ir6", "ba_all", 6, "BAA601", "International Relations & Foreign Policy", 4,
            "Realism vs Liberalism, United Nations, Cold War to multipolar world, India's Neighbourhood First, BRICS, G20, and Indo-Pacific diplomacy.",
            listOf("Theories of International Relations", "United Nations & Global Peacekeeping", "India's Foreign Policy Principles & NAM", "India's Relations with USA, Russia, China & Neighbours", "G20, BRICS, Climate Diplomacy & Global Trade"),
            listOf("V.N. Khanna — International Relations", "Pushpesh Pant — 21st Century International Relations"),
            listOf("MEA India Annual Reports")
        ),
        SubjectSeed(
            "ba_devecon6", "ba_all", 6, "BAA602", "Development Economics & Sustainable Planning", 4,
            "HDI, multidimensional poverty, Rostow & Harrod-Domar growth models, NITI Aayog planning, and UN SDGs.",
            listOf("Economic Growth vs Human Development (HDI)", "Poverty, Inequality & Inclusive Growth Metrics", "Theories of Growth: Classical, Harrod-Domar & Lewis", "Role of Education, Health & Capital Formation", "NITI Aayog, Climate Economics & UN SDGs"),
            listOf("M.L. Jhingan — The Economics of Development and Planning"),
            listOf("Todaro & Smith — Economic Development")
        ),
        SubjectSeed(
            "ba_media6", "ba_all", 6, "SEC602", "Journalism, Policy Writing & Research Project", 3,
            "News reporting, editorial writing, RTI & policy briefs, digital fact-checking, and B.A Honours field project.",
            listOf("Principles of Journalism & Print/Digital Media", "Policy Briefs, RTI & Public Communication", "Digital Storytelling & Fact-Checking Ethics", "Field Survey Design & Data Interpretation", "Capstone Dissertation & Viva Presentation"),
            listOf("Keval J. Kumar — Mass Communication in India"),
            listOf("APSCHE Humanities Skill Enhancement Guide"),
            paperCategory = "Skill (SEC)",
            updateNoteByReg = mapOf("2025" to "R25 Updated", "2026" to "R26+ Updated")
        )
    )

    // --- 5. BBA (Years 1–3, Sem 1–6) ---
    private val bbaSeeds = listOf(
        // Year 1 • Sem 1
        SubjectSeed(
            "bba_pom1", "bba", 1, "BBA101", "Principles of Management", 4,
            "Evolution of management thought, Scientific Management, Fayol's 14 principles, MBO, organizational structures, leadership, and control.",
            listOf("Nature of Management & Classical Theories", "Planning, Decision Making & MBO", "Organizing, Authority & Span of Control", "Directing, Motivation & Leadership Theories", "Controlling Techniques & Modern Management"),
            listOf("L.M. Prasad — Principles & Practice of Management", "Koontz & Weihrich — Management"),
            listOf("Stephen P. Robbins — Management")
        ),
        SubjectSeed(
            "bba_econ1", "bba", 1, "BBA102", "Managerial Economics", 4,
            "Demand elasticity, forecasting methods, production laws, break-even pricing, oligopoly models, and macroeconomic policy.",
            listOf("Scope of Managerial Economics & Demand Laws", "Elasticity & Quantitative Demand Forecasting", "Production Functions & Cost-Output Relations", "Pricing under Monopoly, Oligopoly & Game Theory", "National Income, Inflation & Business Cycles"),
            listOf("D.M. Mithani — Managerial Economics"),
            listOf("Geetika & Piyali Ghosh — Managerial Economics")
        ),
        SubjectSeed(
            "bba_acc1", "bba", 1, "BBA103", "Financial Accounting for Managers", 4,
            "Accounting principles, journalizing, trial balance, depreciation, and reading corporate balance sheets & cash flow statements.",
            listOf("Accounting Standards & Double Entry System", "Journal, Ledger, Cash Book & Trial Balance", "Depreciation & Inventory Valuation Methods", "Final Accounts of Companies (Schedule III)", "Financial Statement Interpretation for Managers"),
            listOf("S.N. Maheshwari — Financial Accounting"),
            listOf("R. Narayanaswamy — Financial Accounting: A Managerial Perspective")
        ),

        // Year 1 • Sem 2
        SubjectSeed(
            "bba_ob2", "bba", 2, "BBA201", "Organizational Behaviour", 4,
            "Perception, attitudes, Maslow/Herzberg motivation models, group dynamics, conflict resolution, and organizational culture.",
            listOf("Foundations of Individual Behaviour & Perception", "Personality, Learning & Motivation Models", "Group Dynamics & Team Building", "Leadership Styles & Power Politics", "Organizational Culture & Change Management"),
            listOf("Stephen P. Robbins — Organizational Behaviour", "Fred Luthans — Organizational Behaviour"),
            listOf("K. Aswathappa — Organizational Behaviour")
        ),
        SubjectSeed(
            "bba_qt2", "bba", 2, "BBA202", "Business Statistics & Quantitative Techniques", 4,
            "Descriptive statistics, probability distributions, linear programming (Simplex), transportation, and assignment models.",
            listOf("Central Tendency, Dispersion & Skewness", "Correlation, Regression & Index Numbers", "Probability & Normal Distribution", "Linear Programming (Graphical & Simplex)", "Transportation, Assignment & PERT/CPM"),
            listOf("N.D. Vohra — Quantitative Techniques in Management"),
            listOf("J.K. Sharma — Business Statistics")
        ),
        SubjectSeed(
            "bba_law2", "bba", 2, "BBA203", "Business Law & Corporate Ethics", 4,
            "Contract Act, Sale of Goods, Companies Act 2013 basics, Intellectual Property Rights, and corporate CSR governance.",
            listOf("Indian Contract Act 1872 Essentials", "Sale of Goods Act & Negotiable Instruments", "Company Formation, Directors & Meetings", "IPR: Patents, Trademarks & Copyrights", "Business Ethics, CSR & ESG Governance"),
            listOf("N.D. Kapoor — Business Law"),
            listOf("A.C. Fernando — Business Ethics and Corporate Governance")
        ),

        // Year 2 • Sem 3
        SubjectSeed(
            "bba_mkt3", "bba", 3, "BBA301", "Marketing Management", 4,
            "Marketing mix (4Ps & 7Ps), STP segmentation, consumer buying behaviour, product lifecycle, pricing strategies, and digital marketing.",
            listOf("Core Marketing Concepts & Environment", "Consumer Behaviour & STP Framework", "Product Lifecycle & Brand Positioning", "Pricing Strategies & Distribution Channels", "Integrated Marketing Communication & Digital Ads"),
            listOf("Philip Kotler — Marketing Management", "Ramaswamy & Namakumari — Marketing Management"),
            listOf("William J. Stanton — Fundamentals of Marketing")
        ),
        SubjectSeed(
            "bba_cost3", "bba", 3, "BBA302", "Cost & Management Accounting", 4,
            "Cost sheets, activity-based costing, marginal costing, budgetary control, standard costing, and ratio analysis.",
            listOf("Cost Concepts, Sheet & Activity-Based Costing", "Marginal Costing & Decision Making", "Master, Cash & Flexible Budgeting", "Standard Costing & Variance Analysis", "Ratio Analysis & Cash Flow Statements"),
            listOf("M.N. Arora — Cost & Management Accounting"),
            listOf("Khan & Jain — Management Accounting")
        ),
        SubjectSeed(
            "bba_mis3", "bba", 3, "BBA303", "Management Information Systems (MIS)", 3,
            "Enterprise decision support systems, ERP, CRM, database fundamentals, cloud collaboration, and cybersecurity for managers.",
            listOf("Information Systems in Global Business", "TPS, MIS, DSS & Executive Dashboards", "Enterprise Applications: ERP, SCM & CRM", "Database & Cloud Infrastructure Basics", "Information Security & Digital Ethics"),
            listOf("Kenneth C. Laudon — Management Information Systems"),
            listOf("W.S. Jawadekar — Management Information Systems"),
            paperCategory = "Skill (SEC)"
        ),

        // Year 2 • Sem 4
        SubjectSeed(
            "bba_fin4", "bba", 4, "BBA401", "Financial Management", 4,
            "Time value of money, cost of capital (WACC), capital budgeting (NPV, IRR, Payback), capital structure, and working capital management.",
            listOf("Objectives of Financial Management & Time Value of Money", "Capital Budgeting: Payback, NPV, IRR & PI", "Cost of Capital & Leverages", "Capital Structure Theories & Dividend Policy", "Working Capital & Cash/Receivables Management"),
            listOf("I.M. Pandey — Financial Management", "Prasanna Chandra — Financial Management"),
            listOf("M.Y. Khan & P.K. Jain — Financial Management")
        ),
        SubjectSeed(
            "bba_ops4", "bba", 4, "BBA402", "Operations & Supply Chain Management", 4,
            "Facility layout, production planning, EOQ inventory, Six Sigma / TQM quality control, lean manufacturing, and logistics.",
            listOf("Operations Strategy & Facility Location/Layout", "Production Planning, Scheduling & Capacity", "Inventory Models (EOQ, ABC, JIT)", "Total Quality Management (TQM) & Six Sigma", "Supply Chain, Warehousing & Global Logistics"),
            listOf("K. Aswathappa — Production and Operations Management"),
            listOf("Sunil Chopra — Supply Chain Management")
        ),
        SubjectSeed(
            "bba_rm4", "bba", 4, "BBA403", "Business Research Methodology", 4,
            "Research design, questionnaire construction, sampling techniques, hypothesis testing (t-test, ANOVA, Chi-Square), and report writing.",
            listOf("Research Problem Formulation & Literature Review", "Exploratory, Descriptive & Causal Designs", "Measurement Scales & Questionnaire Design", "Sampling Methods & Hypothesis Testing", "Data Analysis Tools & Executive Report Writing"),
            listOf("C.R. Kothari — Research Methodology"),
            listOf("Naresh K. Malhotra — Marketing Research")
        ),

        // Year 3 • Sem 5
        SubjectSeed(
            "bba_hrm5", "bba", 5, "BBA501", "Human Resource Management", 4,
            "HR planning, job analysis, recruitment & selection, training, 360-degree performance appraisal, compensation, and industrial relations.",
            listOf("Nature, Scope & Strategic Role of HRM", "HR Planning, Job Analysis & Recruitment", "Selection, Induction & Training Methods", "Performance Appraisal & Compensation Design", "Employee Welfare, Grievance Handling & Labour Laws"),
            listOf("K. Aswathappa — Human Resource Management", "Gary Dessler — Human Resource Management"),
            listOf("V.S.P. Rao — Human Resource Management")
        ),
        SubjectSeed(
            "bba_digmkt5", "bba", 5, "BBA502", "Digital Marketing & Consumer Analytics", 4,
            "SEO/SEM, Google Ads & Meta funnels, content strategy, conversion optimization, and GA4 performance analytics.",
            listOf("Digital Marketing Strategy & Customer Journey", "Search Engine Optimization (SEO) & Content Marketing", "Paid Media: Search Ads, Display & Social Funnels", "Email Automation, CRM & Influencer Strategy", "Web Analytics, Attribution & ROI Dashboards"),
            listOf("Seema Gupta — Digital Marketing"),
            listOf("Puneet Singh Bhatia — Fundamentals of Digital Marketing"),
            paperCategory = "Elective",
            updateNoteByReg = mapOf("2024" to "R24 Revised", "2025" to "R25 Core", "2026" to "R26+ Core")
        ),
        SubjectSeed(
            "bba_tax5", "bba", 5, "BBA503", "Direct & Indirect Taxation (Income Tax & GST)", 4,
            "Managerial overview of corporate income tax, tax planning, GST supply rules, Input Tax Credit, and compliance.",
            listOf("Direct Tax Structure & Residential Status", "Business Income & Corporate Tax Computation", "Tax Planning vs Tax Evasion", "GST Framework, CGST/SGST/IGST & Supply", "Input Tax Credit, Returns & E-Way Bills"),
            listOf("V.K. Singhania — Direct Taxes Law & Practice"),
            listOf("V.S. Datey — GST Ready Reckoner")
        ),

        // Year 3 • Sem 6
        SubjectSeed(
            "bba_strat6", "bba", 6, "BBA601", "Strategic Management & Entrepreneurship", 4,
            "SWOT/PESTEL analysis, Porter's Five Forces, corporate growth strategies, Balanced Scorecard, startup business plans, and MSME funding.",
            listOf("Strategic Management Process & Vision/Mission", "External (PESTEL/Porter 5 Forces) & Internal (SWOT) Analysis", "Corporate, Business & Functional Strategies", "Strategy Implementation & Balanced Scorecard", "Entrepreneurship, Startup Pitching & AP MSME Schemes"),
            listOf("Azhar Kazmi — Strategic Management", "S.S. Khanka — Entrepreneurial Development"),
            listOf("Michael E. Porter — Competitive Strategy")
        ),
        SubjectSeed(
            "bba_ib6", "bba", 6, "BBA602", "International Business & Export Management", 4,
            "Globalization modes, WTO trade agreements, foreign exchange risk, EXIM documentation, Letters of Credit, and port logistics.",
            listOf("International Trade Theories & Market Entry Modes", "WTO, Regional Trade Blocs & FDI Policy", "Foreign Exchange Markets & Hedging Basics", "Export-Import Documentation & Letters of Credit", "Global Supply Chains & Visakhapatnam Port Trade"),
            listOf("Francis Cherunilam — International Business"),
            listOf("Charles W.L. Hill — International Business")
        ),
        SubjectSeed(
            "bba_ai6", "bba", 6, "SEC603", "AI-Driven Business Analytics & Capstone Project", 4,
            "Predictive KPI dashboards, generative AI workflow automation for HR/Finance/Marketing, and final BBA management internship project.",
            listOf("Descriptive, Predictive & Prescriptive Analytics", "Power BI & Spreadsheet Decision Models", "Generative AI Tools for Business Operations", "Ethical AI Governance in Enterprise", "Management Internship Project & Viva Defense"),
            listOf("U. Dinesh Kumar — Business Analytics"),
            listOf("APSCHE BBA Honours Capstone Handbook"),
            paperCategory = "Skill (SEC)",
            updateNoteByReg = mapOf("2025" to "R25 New", "2026" to "R26+ New")
        )
    )

    // --- 6. BCA (Years 1–3, Sem 1–6) ---
    private val bcaSeeds = listOf(
        // Year 1 • Sem 1
        SubjectSeed(
            "bca_c1", "bca", 1, "BCA101", "Problem Solving & C Programming", 4,
            "Structured programming in C, memory addressing, pointers, dynamic allocation, structures, and modular file processing.",
            listOf("Problem Solving, Flowcharts & C Fundamentals", "Decision Control & Loop Constructs", "Functions, Storage Classes & Recursion", "Arrays, Strings & Pointer Arithmetic", "Structures, Unions & Sequential/Random File I/O"),
            listOf("E. Balagurusamy — Programming in ANSI C", "Kernighan & Ritchie — The C Programming Language"),
            listOf("Yashavant Kanetkar — Let Us C")
        ),
        SubjectSeed(
            "bca_dld1", "bca", 1, "BCA102", "Digital Logic & Computer Organization", 4,
            "Number systems, Boolean algebra, K-maps, combinational/sequential circuits, CPU instruction cycle, pipelining, and cache memory.",
            listOf("Number Systems, Complements & Binary Codes", "Boolean Algebra, Logic Gates & K-Map Simplification", "Combinational Circuits: Adders, Mux & Decoders", "Sequential Circuits: Flip-Flops, Counters & Registers", "CPU Architecture, Memory Hierarchy & I/O Organization"),
            listOf("M. Morris Mano — Digital Logic and Computer Design"),
            listOf("William Stallings — Computer Organization and Architecture")
        ),
        SubjectSeed(
            "bca_math1", "bca", 1, "BCA103", "Mathematical Foundations of Computer Science", 4,
            "Matrices, determinants, propositional logic, set theory, relations, functions, and recurrence relations for computing.",
            listOf("Propositional & Predicate Logic", "Set Theory, Relations & Partial Orders", "Functions, Pigeonhole Principle & Induction", "Matrices, Rank & Linear Systems", "Permutations, Combinations & Recurrence Relations"),
            listOf("Kenneth H. Rosen — Discrete Mathematics and Its Applications"),
            listOf("Tremblay & Manohar — Discrete Mathematical Structures")
        ),

        // Year 1 • Sem 2
        SubjectSeed(
            "bca_os2", "bca", 2, "BCA201", "Operating Systems Architecture", 4,
            "Process states, CPU scheduling (FCFS, SJF, Round Robin), synchronization, deadlock Banker's algorithm, paging, and virtual memory.",
            listOf("OS Services, System Calls & Process Lifecycle", "CPU Scheduling Algorithms & Multithreading", "Critical Section, Semaphores & Deadlocks", "Memory Management: Paging & Segmentation", "Virtual Memory, Page Replacement & Disk Scheduling"),
            listOf("Silberschatz, Galvin & Gagne — Operating System Concepts"),
            listOf("Andrew S. Tanenbaum — Modern Operating Systems")
        ),
        SubjectSeed(
            "bca_cpp2", "bca", 2, "BCA202", "Object Oriented Programming with C++", 4,
            "OOP pillars, constructors, operator overloading, inheritance hierarchies, virtual functions, templates, and STL containers.",
            listOf("OOP Concepts, Classes, Objects & Friend Functions", "Constructors, Destructors & Operator Overloading", "Single, Multilevel, Multiple & Hybrid Inheritance", "Virtual Functions, Polymorphism & Abstract Classes", "Exception Handling, Templates, STL & File Streams"),
            listOf("E. Balagurusamy — Object Oriented Programming with C++"),
            listOf("Bjarne Stroustrup — The C++ Programming Language")
        ),
        SubjectSeed(
            "bca_stat2", "bca", 2, "BCA203", "Probability, Statistics & Graph Theory", 4,
            "Graph representations, trees, shortest paths, probability distributions, and statistical testing for software analytics.",
            listOf("Graph Basics, Eulerian & Hamiltonian Paths", "Trees, Spanning Trees & Graph Coloring", "Probability Laws & Bayes' Theorem", "Binomial, Poisson & Normal Distributions", "Correlation, Regression & Chi-Square Testing"),
            listOf("Narsingh Deo — Graph Theory with Applications"),
            listOf("S.C. Gupta — Fundamentals of Statistics")
        ),

        // Year 2 • Sem 3
        SubjectSeed(
            "bsc_ds", "bca", 3, "BCA301", "Data Structures & Algorithms", 4,
            "Stacks, queues, linked lists, trees, AVL balancing, graph traversals, hashing, and asymptotic algorithm design.",
            listOf("Arrays, Stacks, Queues & Linked Lists", "Binary Trees, BST & Sorting Algorithms", "Balanced Trees (AVL/B-Trees) & Heaps", "Graph Algorithms: BFS, DFS, Dijkstra & MST", "Hashing & Time-Space Complexity Analysis"),
            listOf("Reema Thareja — Data Structures Using C", "Horowitz & Sahni — Fundamentals of Data Structures"),
            listOf("Cormen et al. — Introduction to Algorithms")
        ),
        SubjectSeed(
            "bca_dbms3", "bca", 3, "BCA302", "Database Management Systems (SQL & PL/SQL)", 4,
            "ER modeling, relational algebra, normalization up to BCNF, SQL queries, joins, indexing, transactions, and PL/SQL triggers.",
            listOf("Database Architecture & ER/EER Modeling", "Relational Algebra & Integrity Constraints", "Normalization (1NF, 2NF, 3NF, BCNF)", "SQL Queries, Joins, Views & Subqueries", "ACID Transactions, Concurrency & PL/SQL Triggers"),
            listOf("Silberschatz, Korth & Sudarshan — Database System Concepts"),
            listOf("Elmasri & Navathe — Fundamentals of Database Systems")
        ),
        SubjectSeed(
            "bca_java3", "bca", 3, "BCA303", "Java Programming & OOP Design", 4,
            "Core Java, packages, interfaces, exception handling, multithreading, generics, Collections API, and JDBC database apps.",
            listOf("JVM Internals, Classes, Methods & Strings", "Inheritance, Interfaces & Packages", "Exception Handling & Multithreaded Programming", "Java Collections Framework & Lambda Streams", "File I/O, Event GUI & JDBC Connectivity"),
            listOf("Herbert Schildt — Java: The Complete Reference"),
            listOf("Kathy Sierra — Head First Java")
        ),

        // Year 2 • Sem 4
        SubjectSeed(
            "bca_cn4", "bca", 4, "BCA401", "Computer Networks & Cloud Security", 4,
            "OSI & TCP/IP layers, framing, CRC, IPv4/IPv6 subnetting, routing protocols, TCP congestion control, HTTP/DNS, and cryptography.",
            listOf("OSI & TCP/IP Reference Models & Physical Media", "Data Link Layer: Framing, Error Detection & MAC", "Network Layer: IP Addressing, Subnetting & Routing", "Transport Layer: TCP, UDP & Congestion Control", "Application Layer (DNS, HTTP, TLS) & Network Security"),
            listOf("Behrouz A. Forouzan — Data Communications and Networking", "Andrew S. Tanenbaum — Computer Networks"),
            listOf("Kurose & Ross — Computer Networking: A Top-Down Approach")
        ),
        SubjectSeed(
            "bca_py4", "bca", 4, "BCA402", "Python Programming & Data Handling", 4,
            "Python idioms, comprehensions, OOP, regular expressions, NumPy, Pandas data frames, and REST API scripting.",
            listOf("Python Syntax, Control Flow & Data Structures", "Functions, Modules, Packages & File I/O", "Object Oriented Python & Exception Handling", "NumPy Arrays & Pandas Data Wrangling", "JSON APIs, Visualization & Automation Scripts"),
            listOf("Mark Lutz — Learning Python"),
            listOf("Eric Matthes — Python Crash Course")
        ),
        SubjectSeed(
            "bca_web4", "bca", 4, "BCA403", "Modern Web Design (HTML5, CSS3 & JavaScript)", 4,
            "Semantic markup, Flexbox/CSS Grid, ES6+ JavaScript, asynchronous Fetch APIs, DOM events, and responsive UI design.",
            listOf("HTML5 Semantic Structure & Accessibility", "CSS3 Layouts: Flexbox, Grid & Responsive Media", "JavaScript ES6+, Closures & DOM Manipulation", "Async/Await, Fetch API & Client State", "Building & Testing Responsive Web Portals"),
            listOf("Jon Duckett — Web Design with HTML, CSS & JS"),
            listOf("Marijn Haverbeke — Eloquent JavaScript"),
            paperCategory = "Skill (SEC)"
        ),

        // Year 3 • Sem 5
        SubjectSeed(
            "bca_se5", "bca", 5, "BCA501", "Software Engineering & Agile Practices", 4,
            "SDLC models, Agile Scrum, SRS requirements, UML diagrams, modular design, unit/integration testing, and DevOps CI/CD.",
            listOf("Software Process Models: Waterfall, Spiral & Agile Scrum", "Requirements Engineering & SRS Documentation", "Software Architecture & UML Design Diagrams", "Testing Strategies: Black-Box, White-Box & Automation", "Software Quality Assurance, COCOMO & DevOps"),
            listOf("Roger S. Pressman — Software Engineering", "Ian Sommerville — Software Engineering"),
            listOf("Rajib Mall — Fundamentals of Software Engineering")
        ),
        SubjectSeed(
            "bca_ai5", "bca", 5, "BCA502", "Artificial Intelligence & Machine Learning", 4,
            "State-space search (A*), knowledge representation, supervised learning, neural networks, NLP basics, and ethical AI.",
            listOf("Intelligent Agents & Heuristic Search (BFS, DFS, A*)", "Knowledge Representation & Propositional Reasoning", "Supervised Learning: Regression, SVM & Trees", "Unsupervised Clustering & Neural Network Basics", "Natural Language Processing & Responsible AI"),
            listOf("Stuart Russell & Peter Norvig — Artificial Intelligence: A Modern Approach"),
            listOf("Tom Mitchell — Machine Learning"),
            updateNoteByReg = mapOf("2024" to "R24 Revised", "2025" to "R25 Core", "2026" to "R26+ Core")
        ),
        SubjectSeed(
            "bca_cloud5", "bca", 5, "BCA503", "Cloud Computing & DevOps Essentials", 4,
            "Cloud architectures, Linux containers (Docker), CI/CD pipelines, GitHub Actions, cloud databases, and observability.",
            listOf("Cloud Service & Deployment Models", "Virtualization, Containers & Docker Fundamentals", "Git Workflows & Automated CI/CD Pipelines", "Cloud Storage, Serverless & Managed Databases", "Monitoring, Scaling & Cloud Cost Governance"),
            listOf("Rajkumar Buyya — Cloud Computing"),
            listOf("Gene Kim — The DevOps Handbook"),
            paperCategory = "Elective",
            updateNoteByReg = mapOf("2025" to "R25 New", "2026" to "R26+ Updated")
        ),

        // Year 3 • Sem 6
        SubjectSeed(
            "bca_web6", "bca", 6, "BCA601", "Full-Stack Web & Mobile Development (Android/Kotlin)", 4,
            "Modern responsive front-end, RESTful APIs, NoSQL/SQL cloud databases, authentication, and Android Kotlin app architecture.",
            listOf("Modern Frontend Architecture & State Management", "RESTful Backend APIs & JSON Serialization", "Cloud Databases, Auth & Zero-Trust Rules", "Android Kotlin & Jetpack Compose UI Design", "App Deployment, Play Policy & Capstone Release"),
            listOf("Jon Duckett — Web Design with HTML, CSS & JS"),
            listOf("Android Developers Official Jetpack Compose Docs")
        ),
        SubjectSeed(
            "bca_sec6", "bca", 6, "BCA602", "Cybersecurity & Ethical Hacking Fundamentals", 4,
            "Symmetric/asymmetric cryptography, OWASP Top 10 web vulnerabilities, network defense, SOC logging, and Indian cyber laws.",
            listOf("CIA Triad, Threat Modeling & Attack Vectors", "Applied Cryptography, PKI & Digital Signatures", "Web Application Security (OWASP Top 10)", "Network Firewalls, IDS & Vulnerability Assessment", "Incident Response & IT Act Compliance"),
            listOf("William Stallings — Cryptography and Network Security"),
            listOf("OWASP Foundation Official Testing Guide"),
            paperCategory = "Elective"
        ),
        SubjectSeed(
            "bca_proj6", "bca", 6, "SEC604", "Major Software Project & Industrial Internship", 4,
            "End-to-end production software capstone: SRS, system architecture, version control, automated tests, deployment, and viva.",
            listOf("Problem Discovery & SRS Specification", "UI/UX Wireframing & Database Schema Design", "Iterative Sprint Implementation & Code Reviews", "Automated Testing & Performance Profiling", "Production Deployment, Documentation & Viva"),
            listOf("APSCHE BCA Major Project Guidelines"),
            listOf("Andhra University CS Department Project Manual"),
            paperCategory = "Skill (SEC)"
        )
    )

    // --- 7. OTHER AU UG PROGRAMS (B.Voc, Honours & Common Core, Sem 1–6) ---
    private val otherUgSeeds = listOf(
        // Year 1 • Sem 1
        SubjectSeed(
            "other_comm1", "other_ug", 1, "AUG101", "Communication & Soft Skills (AU Common Core)", 3,
            "Listening, speaking, academic writing, formal email drafting, resume preparation, and interview communication for all UG students.",
            listOf("Foundations of Verbal & Non-Verbal Communication", "Reading Comprehension & Academic Note-Making", "Business Correspondence, Emails & Report Writing", "Presentation Skills & Group Discussions", "Resume Design & Campus Interview Readiness"),
            listOf("Meenakshi Raman & Sangeeta Sharma — Technical Communication"),
            listOf("APSCHE Skill Enhancement Course Handbook"),
            paperCategory = "Language"
        ),
        SubjectSeed(
            "other_ihc1", "other_ug", 1, "AUG102", "Indian Heritage, Culture & Constitution", 3,
            "Cultural evolution of India and Andhra region, constitutional values, fundamental duties, and civic leadership.",
            listOf("Indus to Classical Indian Cultural Heritage", "Art, Architecture & Performing Arts of Andhra", "Social Reformers & Modern Indian Renaissance", "Constitutional Values, Rights & Fundamental Duties", "National Integration & Civic Responsibility"),
            listOf("A.L. Basham — The Wonder That Was India"),
            listOf("APSCHE Life Skill Course — Indian Culture")
        ),
        SubjectSeed(
            "other_dig1", "other_ug", 1, "SEC105", "Digital Fluency & Productivity Tools", 2,
            "Cloud docs, spreadsheets, data charts, cyber safety, digital identity (DigiLocker/UPI), and collaborative workflows.",
            listOf("Operating Systems & File Organization", "Document Formatting & Visual Presentations", "Spreadsheets, Formulas & Data Charts", "Online Collaboration & Digital Governance Services", "Cyber Hygiene, Passwords & Scam Prevention"),
            listOf("APSCHE Digital Fluency Handbook"),
            listOf("NPTEL Basic Computing Modules"),
            paperCategory = "Skill (SEC)"
        ),

        // Year 1 • Sem 2
        SubjectSeed(
            "other_env2", "other_ug", 2, "AUG201", "Environmental Studies & Sustainability", 3,
            "Ecosystems, biodiversity of Eastern Ghats & coastal Andhra, pollution control, climate change, and Environmental Protection Acts.",
            listOf("Ecosystems & Natural Resources Conservation", "Biodiversity & Eastern Ghats / Coastal Ecology", "Air, Water & Soil Pollution Control", "Climate Change, Renewable Energy & SDGs", "Environmental Legislation & Community Action"),
            listOf("Erach Bharucha — Textbook of Environmental Studies"),
            listOf("UGC Mandatory Core Module Handbook")
        ),
        SubjectSeed(
            "other_hvpe2", "other_ug", 2, "AUG202", "Human Values & Professional Ethics", 2,
            "Self-exploration, ethical decision-making, workplace integrity, sustainable living, and professional accountability.",
            listOf("Understanding Human Values & Self-Exploration", "Harmony in Family, Society & Nature", "Professional Ethics & Workplace Integrity", "Ethical Dilemmas in Technology & Business", "Social Responsibility & Sustainable Living"),
            listOf("R.R. Gaur — A Foundation Course in Human Values"),
            listOf("APSCHE Life Skill Course — HVPE")
        ),
        SubjectSeed(
            "other_apt2", "other_ug", 2, "SEC205", "Analytical Skills & Quantitative Aptitude", 2,
            "Arithmetic reasoning, percentages, data interpretation, logical puzzles, and verbal reasoning for placements and competitive exams.",
            listOf("Number Systems, Ratios, Percentages & Profit-Loss", "Time-Work, Speed-Distance & Simple/Compound Interest", "Data Interpretation: Tables, Pie & Bar Graphs", "Logical Reasoning: Coding, Syllogisms & Seating", "Mock Placement Aptitude Drills"),
            listOf("R.S. Aggarwal — Quantitative Aptitude"),
            listOf("APSCHE Analytical Skills Module"),
            paperCategory = "Skill (SEC)"
        ),

        // Year 2 • Sem 3
        SubjectSeed(
            "other_biotech3", "other_ug", 3, "AUG301", "Cell Biology & Applied Biotechnology", 4,
            "Prokaryotic and eukaryotic cells, DNA replication, recombinant DNA technology, PCR, ELISA, and agricultural biotechnology.",
            listOf("Cell Structure, Organelles & Cell Division", "DNA Structure, Replication & Transcription", "Recombinant DNA Technology & Restriction Enzymes", "PCR, Gel Electrophoresis & Cloning Vectors", "Industrial, Medical & Agricultural Biotechnology"),
            listOf("U. Satyanarayana — Biotechnology", "P.K. Gupta — Cell and Molecular Biology"),
            listOf("B.D. Singh — Biotechnology")
        ),
        SubjectSeed(
            "other_ent3", "other_ug", 3, "AUG302", "Entrepreneurship Development & MSME Startups", 3,
            "Opportunity discovery, Lean Canvas, business plans, startup funding, AP Innovation Society schemes, and MSME registration.",
            listOf("Entrepreneurial Mindset & Idea Validation", "Lean Business Model Canvas & Market Sizing", "Financial Projections & Unit Economics", "Startup Funding, Mudra & AP MSME Schemes", "Legal Registration, Pitch Decks & Scaling"),
            listOf("S.S. Khanka — Entrepreneurial Development"),
            listOf("APSCHE Skill Course — Entrepreneurship"),
            paperCategory = "Skill (SEC)"
        ),
        SubjectSeed(
            "other_csp3", "other_ug", 3, "AUG303", "Community Service Project & Field Study", 4,
            "Mandatory APSCHE NEP community immersion: socio-economic survey, local problem identification, awareness campaign, and field report.",
            listOf("Orientation & Community Survey Planning", "Field Data Collection & Citizen Interviews", "Identifying Local Education/Health/Eco Needs", "Community Awareness & Action Implementation", "Project Report Submission & Viva Voce"),
            listOf("APSCHE Community Service Project (CSP) Manual"),
            listOf("Andhra University NSS & Community Engagement Guide"),
            paperCategory = "Skill (SEC)"
        ),

        // Year 2 • Sem 4
        SubjectSeed(
            "other_fintech4", "other_ug", 4, "AUG401", "Digital Banking & FinTech Essentials", 4,
            "NPCI payment rails (UPI, IMPS, RuPay), digital lending, regtech, blockchain ledgers, and consumer financial protection.",
            listOf("Evolution of FinTech & Digital Payments in India", "UPI, AEPS, BBPS & Open Banking APIs", "Digital Lending, Credit Scoring & InsurTech", "Blockchain Fundamentals & Smart Contracts", "RBI Digital Lending Guidelines & Cyber Fraud Prevention"),
            listOf("Susanne Chishti — The FinTech Book"),
            listOf("NPCI & RBI Payment Vision 2025 Documents")
        ),
        SubjectSeed(
            "other_food4", "other_ug", 4, "AUG402", "Food Science, Nutrition & Quality Control", 4,
            "Macronutrients, food chemistry, preservation methods, FSSAI safety standards, HACCP, and nutritional planning.",
            listOf("Food Composition, Nutrients & Balanced Diets", "Food Microbiology & Spoilage Control", "Thermal, Cold-Chain & Modern Preservation", "FSSAI Regulations, Labeling & HACCP Audits", "Functional Foods & Public Health Nutrition"),
            listOf("B. Srilakshmi — Food Science"),
            listOf("FSSAI Official Food Safety Standards Manual")
        ),
        SubjectSeed(
            "other_dataviz4", "other_ug", 4, "SEC405", "Data Visualization & Spreadsheet Modeling", 3,
            "Cleaning real datasets, statistical charts, interactive KPI dashboards, and storytelling with data for multidisciplinary careers.",
            listOf("Data Hygiene & Structured Tables", "Statistical Summaries & Conditional Analytics", "Choosing Effective Visual Charts", "Interactive Dashboards & Scenario Modeling", "Presenting Insights to Non-Technical Audiences"),
            listOf("Cole Nussbaumer Knaflic — Storytelling with Data"),
            listOf("APSCHE Multidisciplinary Data Lab Guide"),
            paperCategory = "Skill (SEC)"
        ),

        // Year 3 • Sem 5
        SubjectSeed(
            "other_retail5", "other_ug", 5, "AUG501", "Retail Supply Chain & Logistics (B.Voc)", 4,
            "Store operations, merchandising, inventory forecasting, warehouse automation, cold-chain logistics, and omnichannel retail.",
            listOf("Modern Retail Formats & Store Operations", "Visual Merchandising & Category Management", "Inventory Control & Demand Forecasting", "Logistics, Ports & Cold-Chain Distribution", "Omnichannel Retail Analytics & Customer Loyalty"),
            listOf("Swapna Pradhan — Retailing Management"),
            listOf("Sunil Chopra — Supply Chain Management")
        ),
        SubjectSeed(
            "other_jour5", "other_ug", 5, "AUG502", "Digital Journalism & Content Strategy", 4,
            "Multimedia storytelling, podcast/video scripting, media law, SEO editorial workflows, and ethical journalism.",
            listOf("Evolution of Digital Newsrooms & Media Ethics", "News Writing, Feature Articles & Interviews", "Audio-Visual Scripting & Mobile Journalism", "Audience Analytics & SEO Content Strategy", "Media Laws, Defamation & Fact-Checking"),
            listOf("Keval J. Kumar — Mass Communication in India"),
            listOf("Reuters Institute Digital News Guidelines"),
            paperCategory = "Elective"
        ),
        SubjectSeed(
            "other_ipr5", "other_ug", 5, "AUG503", "Cyber Law & Intellectual Property Rights", 3,
            "IT Act 2000 amendments, DPDP Act 2023 data privacy, patents, copyrights, trademarks, and digital creator protections.",
            listOf("Jurisdiction in Cyberspace & IT Act 2000", "Cyber Crimes, Digital Evidence & Signatures", "Digital Personal Data Protection (DPDP) Act", "Patents, Trademarks & Industrial Designs", "Copyrights, Open Licenses & Plagiarism Law"),
            listOf("V.K. Ahuja — Law Relating to Intellectual Property Rights"),
            listOf("MeitY India Digital Privacy & Cyber Law Portal")
        ),

        // Year 3 • Sem 6
        SubjectSeed(
            "other_research6", "other_ug", 6, "AUG601", "Research Methodology & Honours Project", 4,
            "Formulating research problems, literature review, sampling designs, hypothesis testing, SPSS/R basics, and thesis ethics.",
            listOf("Research Problem Formulation & Literature Review", "Research Design & Sampling Techniques", "Data Collection: Questionnaires & Interviews", "Statistical Hypothesis Testing (t-test, Chi-Square, ANOVA)", "Academic Writing, Citations, Plagiarism & Viva Defense"),
            listOf("C.R. Kothari — Research Methodology: Methods and Techniques"),
            listOf("UGC Academic Integrity & Honours Project Guidelines")
        ),
        SubjectSeed(
            "other_ai6", "other_ug", 6, "SEC605", "Applied AI Tools for Modern Careers", 3,
            "Practical generative AI workflows for writing, coding, data analysis, research synthesis, and career readiness.",
            listOf("Understanding Large Language & Multimodal Models", "Structured Prompting for Academic & Office Work", "AI for Data Summaries, Slides & Automation", "Verifying Facts, Hallucinations & Academic Integrity", "Building a Portfolio of Applied AI Workflows"),
            listOf("APSCHE 2025/26 Emerging Tech Skill Module"),
            listOf("UNESCO Guidelines on Generative AI in Education"),
            paperCategory = "Skill (SEC)",
            minRegulation = 2025,
            updateNoteByReg = mapOf("2025" to "R25 New", "2026" to "R26+ New")
        ),
        SubjectSeed(
            "other_intern6", "other_ug", 6, "AUG602", "Industry Internship & Honours Capstone Viva", 4,
            "Full-semester industry or institutional attachment applying degree skills to real organizational deliverables.",
            listOf("Internship Placement & Learning Objectives", "Weekly Industry Work Logs & Mentorship", "Applied Case Study / Deliverable Execution", "Final Technical/Management Report Writing", "External Examiner Viva Voce"),
            listOf("APSCHE 4-Year UG Honours Internship Framework"),
            listOf("Andhra University Academic Affairs Capstone Guide"),
            paperCategory = "Skill (SEC)"
        ),
        SubjectSeed(
            "other_pm6", "other_ug", 6, "AUG603", "Project Management & Quality Assurance", 3,
            "Project scope, WBS, Gantt/PERT scheduling, risk registers, ISO quality systems, and career transition readiness.",
            listOf("Project Lifecycle, Charter & Stakeholder Mapping", "Work Breakdown Structure (WBS) & Cost Estimation", "Scheduling with Gantt Charts, CPM & PERT", "Risk Identification, Quality Control & ISO 9001", "Agile Delivery, Retrospectives & Career Readiness"),
            listOf("Clifford F. Gray & Erik W. Larson — Project Management"),
            listOf("PMI PMBOK Guide Essentials"),
            paperCategory = "Elective"
        )
    )
}
