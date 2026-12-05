package com.example.data.catalog

import com.example.domain.model.AcademicSubject
import com.example.domain.model.DegreeCourse
import com.example.domain.model.GlobalSearchResult
import com.example.domain.model.MockTestDoc
import com.example.domain.model.QuestionPaperDoc
import com.example.domain.model.RegulationUpdateSummary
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
            combinations = listOf("Commerce + C/Python", "DBMS & SQL", "Tally Prime & ERP", "Power BI & Web Tech"),
            description = "Blends AU Commerce curriculum with practical Computer Applications, RDBMS, Tally Prime, Power BI, and Python Analytics."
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
            description = "All AU B.A humanities groups covering Microeconomics, Indian & AP History, Political Science, Public Admin, and Development Economics."
        ),
        DegreeCourse(
            id = "bba",
            name = "BBA",
            shortCode = "BBA",
            stream = "Management",
            combinations = listOf("Finance", "Marketing", "Human Resources", "Digital & AI Business"),
            description = "Bachelor of Business Administration covering Principles of Management, OB, Financial Management, Digital Marketing & Business Analytics."
        ),
        DegreeCourse(
            id = "bca",
            name = "BCA",
            shortCode = "BCA",
            stream = "Computer Applications",
            combinations = listOf("Software Engineering", "Java & Kotlin", "Cloud & DevOps", "AI & Cybersecurity"),
            description = "Bachelor of Computer Applications focusing on Programming, Data Structures, OS, DBMS, Cloud DevOps, AI/ML, and Full-Stack Development."
        ),
        DegreeCourse(
            id = "other_ug",
            name = "Other AU UG Programs",
            shortCode = "Other UG",
            stream = "Vocational & Honours",
            combinations = listOf("B.Voc Retail & IT", "B.Sc Honours Food Tech", "B.A Honours Journalism", "B.Com Honours Fintech"),
            description = "AU-approved vocational, common-core skill tracks, and multidisciplinary Honours UG programs aligned with APSCHE NEP regulations."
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

    fun getRegulationUpdateSummary(regulation: String, courseId: String): RegulationUpdateSummary {
        val reg = RegulationYear.fromCode(regulation).code
        val courseName = getCourseById(courseId).name
        return AuCurriculumSeeds.getRegulationUpdateSummary(reg, courseName)
    }

    /**
     * Strictly regulation-isolated subjects across all 3 Academic Years (Semesters 1-6).
     * Never mixes R23, R24, R25, or R26+ subjects!
     */
    fun getSubjects(
        regulation: String,
        courseId: String? = null,
        semester: Int? = null,
        academicYear: Int? = null
    ): List<AcademicSubject> {
        val reg = RegulationYear.fromCode(regulation).code
        val regInt = reg.toIntOrNull() ?: 2024
        val allForReg = subjectCache.getOrPut(reg) {
            AuCurriculumSeeds.allSeeds
                .filter { seed -> regInt >= seed.minRegulation }
                .map { seed ->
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
                        syllabus = syllabus,
                        paperCategory = seed.paperCategory,
                        updateBadge = seed.updateNoteByReg[reg]
                    )
                }
        }
        return allForReg.filter { sub ->
            (courseId == null || sub.courseId == courseId) &&
                (semester == null || sub.semester == semester) &&
                (academicYear == null || sub.yearNumber == academicYear)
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
            val seedKey = AuCurriculumSeeds.allSeeds.firstOrNull { sub.id.contains("_${it.key}_") }?.key ?: sub.id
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
                val subHaystack = "${sub.title} ${sub.code} ${sub.overview} ${sub.paperCategory} sem ${sub.semester} year ${sub.yearNumber}".lowercase()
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
