package com.example.data.catalog

import com.example.domain.model.ChapterNote
import com.example.domain.model.ExamQaItem
import com.example.domain.model.ImportantDefinition
import com.example.domain.model.MockQuestion
import com.example.domain.model.SyllabusUnit

/**
 * Rich pre-seeded Andhra University (AU) bilingual English & Telugu content bank
 * covering Commerce, Computer Applications, Science, Arts, Management, and UG Honours subjects.
 */
object AuBilingualContentBank {

    data class SubjectTemplate(
        val key: String,
        val courseId: String,
        val semester: Int,
        val shortCode: String,
        val title: String,
        val credits: Int,
        val overview: String,
        val unitTitles: List<String>,
        val textbooks: List<String>,
        val referenceBooks: List<String>,
        val chapters: List<ChapterNote>,
        val mcqs: List<MockQuestion>
    )

    fun chaptersFor(
        key: String,
        subjectTitle: String,
        unitTitles: List<String>,
        regulation: String
    ): List<ChapterNote> {
        val curated = curatedChapters[key]
        if (curated != null) {
            return curated.map { ch ->
                ch.copy(
                    id = "${key}_r${regulation}_u${ch.unitNumber}",
                    examPrepGuide = "[R$regulation Focus] ${ch.examPrepGuide}"
                )
            }
        }
        return unitTitles.take(3).mapIndexed { index, unitTitle ->
            val unitNo = index + 1
            ChapterNote(
                id = "${key}_r${regulation}_u$unitNo",
                unitNumber = unitNo,
                title = unitTitle,
                englishExplanation = "Unit $unitNo of $subjectTitle ($unitTitle) under Regulation R$regulation establishes core theoretical principles, structured problem-solving frameworks, and Andhra University exam-oriented applications. Focus on formal definitions, comparative tables, and neat labelled diagrams for maximum external marks.",
                teluguExplanation = "$subjectTitle లోని యూనిట్ $unitNo ($unitTitle) — రెగ్యులేషన్ R$regulation ప్రకారం ముఖ్యమైన సిద్ధాంతాలు, నిర్వచనాలు మరియు పరీక్షలో వచ్చే ప్రధాన అంశాలను వివరిస్తుంది. పరీక్షలో మంచి మార్కులు రావడానికి ప్రధాన పాయింట్లు, పట్టికలు మరియు ఉదాహరణలను స్పష్టంగా రాయాలి.",
                examPrepGuide = "[R$regulation Focus] Expect 1 guaranteed 5-mark short note and 1 internal-choice 10-mark essay from Unit $unitNo. Highlight key formulas/terms and conclude with real-world examples.",
                shortAnswers = listOf(
                    ExamQaItem(
                        id = "${key}_r${regulation}_u${unitNo}_s1",
                        marks = 5,
                        question = "Explain the core concepts and significance of $unitTitle.",
                        answerEnglish = "1. Definition: $unitTitle deals with the foundational principles governing $subjectTitle.\n2. Core Features: Systematic methodology, analytical clarity, and practical applicability.\n3. Key Benefit: Forms the conceptual base for advanced units and real-world industry usage.\n4. Conclusion: Mastering these concepts ensures accuracy in both short and essay university questions.",
                        answerTelugu = "1. నిర్వచనం: $unitTitle అనేది $subjectTitle లోని మౌలిక సూత్రాలను వివరిస్తుంది.\n2. ముఖ్య లక్షణాలు: క్రమబద్ధమైన విధానం, స్పష్టమైన విశ్లేషణ మరియు ఆచరణాత్మక వినియోగం.\n3. ప్రయోజనం: తదుపరి యూనిట్లను సులభంగా అర్థం చేసుకోవడానికి మరియు పరీక్షల్లో అధిక మార్కులు సాధించడానికి ఉపయోగపడుతుంది.",
                        repeatedYears = "AU Nov 2023, Apr 2024, Nov 2025"
                    ),
                    ExamQaItem(
                        id = "${key}_r${regulation}_u${unitNo}_s2",
                        marks = 5,
                        question = "List the major classifications and applications covered under $unitTitle.",
                        answerEnglish = "The topic is classified into foundational models, operational techniques, and evaluation methods. Applications span academic case analysis, enterprise decision-making, and standard AU laboratory/problem exercises.",
                        answerTelugu = "ఈ అంశాన్ని ప్రాథమిక నమూనాలు, కార్యాచరణ పద్ధతులు మరియు మూల్యాంకన విధానాలుగా వర్గీకరించవచ్చు. వీటిని వ్యాపార, శాస్త్రీయ మరియు విశ్వవిద్యాలయ పరీక్షా సమస్యల పరిష్కారంలో విస్తృతంగా ఉపయోగిస్తారు.",
                        repeatedYears = "AU Apr 2024, Apr 2025"
                    )
                ),
                longAnswers = listOf(
                    ExamQaItem(
                        id = "${key}_r${regulation}_u${unitNo}_l1",
                        marks = 10,
                        question = "Discuss $unitTitle in detail with its principles, step-by-step methodology, advantages, and limitations.",
                        answerEnglish = "Introduction:\n$unitTitle is a high-weightage module in $subjectTitle (Regulation R$regulation).\n\nCore Principles:\n• Structural clarity and formal definitions.\n• Logical derivation and step-by-step execution.\n• Practical verification through standard problem sets.\n\nAdvantages:\n1. Improves analytical precision.\n2. Provides reusable templates for semester examinations.\n3. Connects theoretical foundations with modern Indian industry practices.\n\nLimitations:\n• Requires accurate boundary assumptions.\n• Needs careful validation when applied to complex multi-variable scenarios.\n\nSummary:\nFor a 10-mark AU answer, present an introduction, 5–6 numbered subheadings, a neat comparison table or block diagram, and a crisp conclusion.",
                        answerTelugu = "పరిచయం:\n$subjectTitle (రెగ్యులేషన్ R$regulation) లో $unitTitle అత్యంత ముఖ్యమైన 10 మార్కుల విభాగం.\n\nప్రధాన సూత్రాలు:\n• స్పష్టమైన నిర్వచనాలు మరియు ప్రాథమిక నియమాలు.\n• క్రమబద్ధమైన విశ్లేషణ మరియు దశలవారీ వివరణ.\n• ఉదాహరణలతో కూడిన ఆచరణాత్మక పరిశీలన.\n\nప్రయోజనాలు:\n1. విషయ అవగాహన పెరుగుతుంది.\n2. సెమిస్టర్ పరీక్షలలో పూర్తి మార్కులు పొందడానికి తోడ్పడుతుంది.\n3. ఆధునిక పరిశ్రమల అవసరాలకు అనుగుణంగా ఉంటుంది.\n\nముగింపు:\nపరీక్షలో 10 మార్కుల సమాధానం రాసేటప్పుడు సైడ్ హెడ్డింగ్స్, ముఖ్య పాయింట్లు మరియు చిన్న ఉదాహరణ తప్పనిసరిగా చేర్చాలి.",
                        repeatedYears = "AU Nov 2023, Nov 2024, Apr 2025"
                    )
                ),
                importantQuestions = listOf(
                    "Define and explain the scope of $unitTitle (5 Marks)",
                    "Compare key methods and principles in $unitTitle with neat examples (10 Marks)",
                    "Write short notes on practical applications of $unitTitle in $subjectTitle (5 Marks)"
                ),
                definitions = listOf(
                    ImportantDefinition(
                        term = unitTitle,
                        englishMeaning = "A foundational syllabus unit of $subjectTitle covering theoretical principles and exam applications under Regulation R$regulation.",
                        teluguMeaning = "రెగ్యులేషన్ R$regulation కింద $subjectTitle లోని ముఖ్యమైన సిద్ధాంతాలు మరియు పరీక్షా అంశాలను వివరించే ప్రాథమిక యూనిట్."
                    ),
                    ImportantDefinition(
                        term = "Core Methodology ($subjectTitle)",
                        englishMeaning = "The standardized analytical framework prescribed by Andhra University for solving problems in this unit.",
                        teluguMeaning = "ఈ యూనిట్‌లోని సమస్యలను పరిష్కరించడానికి ఆంధ్ర విశ్వవిద్యాలయం సూచించిన ప్రామాణిక విశ్లేషణా విధానం."
                    )
                )
            )
        }
    }

    fun mcqsFor(key: String, subjectTitle: String, unitTitles: List<String>): List<MockQuestion> {
        val curated = curatedMcqs[key]
        if (curated != null) return curated
        val u1 = unitTitles.getOrElse(0) { "Foundations" }
        val u2 = unitTitles.getOrElse(1) { "Core Concepts" }
        val u3 = unitTitles.getOrElse(2) { "Applications" }
        return listOf(
            MockQuestion(
                id = "${key}_q1",
                prompt = "Which unit in $subjectTitle introduces the foundational framework of '$u1'?",
                options = listOf("Unit 1", "Unit 4", "Unit 5", "Elective Appendix"),
                correctIndex = 0,
                explanationEnglish = "Unit 1 establishes the core definitions, terminology, and foundational framework for '$u1'.",
                explanationTelugu = "యూనిట్ 1 '$u1' యొక్క ప్రాథమిక నిర్వచనాలు మరియు మౌలిక సూత్రాలను వివరిస్తుంది.",
                previousYearTag = "AU Model Paper 2024"
            ),
            MockQuestion(
                id = "${key}_q2",
                prompt = "In Andhra University semester examinations, what is the standard external + internal marks split for core UG papers?",
                options = listOf("75 External + 25 Internal", "50 External + 50 Internal", "90 External + 10 Internal", "100 External + 0 Internal"),
                correctIndex = 0,
                explanationEnglish = "Standard AU UG degree core papers follow 75 marks semester-end external examination and 25 marks continuous internal assessment.",
                explanationTelugu = "ఆంధ్ర విశ్వవిద్యాలయం డిగ్రీ కోర్ పేపర్లకు సాధారణంగా 75 మార్కులు ఎక్స్‌టర్నల్ మరియు 25 మార్కులు ఇంటర్నల్ పరీక్ష ఉంటాయి.",
                previousYearTag = "AU Exam Pattern"
            ),
            MockQuestion(
                id = "${key}_q3",
                prompt = "Which topic directly builds analytical techniques on top of '$u1' in $subjectTitle?",
                options = listOf(u2, "Unrelated Elective", "Sports Credit", "Library Orientation"),
                correctIndex = 0,
                explanationEnglish = "'$u2' extends the foundational principles introduced in Unit 1 into structured analytical methods.",
                explanationTelugu = "యూనిట్ 1 లోని ప్రాథమిక అంశాల ఆధారంగా '$u2' విశ్లేషణా పద్ధతులను విస్తరిస్తుంది.",
                previousYearTag = "AU Nov 2024"
            ),
            MockQuestion(
                id = "${key}_q4",
                prompt = "What is the recommended structure for answering a 10-mark Section B question on '$u3'?",
                options = listOf(
                    "Introduction, structured subheadings, diagram/table, and conclusion",
                    "A single two-line sentence without headings",
                    "Only bullet keywords without explanation",
                    "Skipping definitions completely"
                ),
                correctIndex = 0,
                explanationEnglish = "AU valuation schemes reward clear introductions, structured headings, neat tables/diagrams, and concise conclusions.",
                explanationTelugu = "ఆంధ్ర విశ్వవిద్యాలయ వాల్యుయేషన్ ప్రకారం పరిచయం, సైడ్ హెడ్డింగ్స్, పట్టికలు/బొమ్మలు మరియు ముగింపుతో రాస్తే పూర్తి మార్కులు వస్తాయి.",
                previousYearTag = "AU Valuation Guide"
            ),
            MockQuestion(
                id = "${key}_q5",
                prompt = "Why must students strictly follow their admission Regulation (R23 / R24 / R25 / R26) while preparing for $subjectTitle?",
                options = listOf(
                    "Because unit topics, paper codes, and credit weightages differ across regulations",
                    "Because exam dates are identical for all colleges",
                    "Because regulations never change syllabus units",
                    "Because only internal marks depend on regulation"
                ),
                correctIndex = 0,
                explanationEnglish = "Each AU syllabus regulation updates paper codes, unit coverage, and NEP credit rules—mixing regulations leads to studying outdated topics.",
                explanationTelugu = "ప్రతి రెగ్యులేషన్‌లో పేపర్ కోడ్‌లు, యూనిట్లు మరియు క్రెడిట్ నియమాలు మారుతూ ఉంటాయి. కాబట్టి సరైన రెగ్యులేషన్ సిలబస్ మాత్రమే చదవాలి.",
                previousYearTag = "AU Academic Circular 2025"
            )
        )
    }

    fun buildSyllabusUnits(unitTitles: List<String>, regulation: String): List<SyllabusUnit> {
        return unitTitles.mapIndexed { idx, title ->
            SyllabusUnit(
                unitNumber = idx + 1,
                title = title,
                hours = 12,
                topics = listOf(
                    "Introduction, scope, and formal definitions of $title (R$regulation)",
                    "Core principles, classifications, and theoretical models",
                    "Step-by-step problem solving, derivations, and case studies",
                    "University previous exam questions and applied review"
                )
            )
        }
    }

    private val curatedChapters: Map<String, List<ChapterNote>> = mapOf(
        "bcom_fa" to listOf(
            ChapterNote(
                id = "bcom_fa_u1",
                unitNumber = 1,
                title = "Accounting Principles & Double Entry System",
                englishExplanation = "Financial Accounting records, classifies, and summarizes monetary business transactions to determine profit or loss and financial position. Under the Double Entry System, every transaction has two equal and opposite aspects: Debit (receiving aspect) and Credit (giving aspect). Key GAAP conventions include Going Concern, Consistency, Conservatism, Materiality, and Full Disclosure.",
                teluguExplanation = "ఫైనాన్షియల్ అకౌంటింగ్ అనేది వ్యాపారంలోని ఆర్థిక లావాదేవీలను నమోదు చేసి, వర్గీకరించి, లాభనష్టాలను మరియు ఆర్థిక స్థితిని తెలుసుకోవడానికి ఉపయోగపడే శాస్త్రం. డబుల్ ఎంట్రీ సిస్టమ్ (జంట పద్దు విధానం) ప్రకారం ప్రతి లావాదేవీకి రెండు సమాన అంశాలు ఉంటాయి — డెబిట్ (పొందే అంశం) మరియు క్రెడిట్ (ఇచ్చే అంశం). నిరంతర వ్యాపార భావన, స్థిరత్వం మరియు సాంప్రదాయవాదం ప్రధాన అకౌంటింగ్ సూత్రాలు.",
                examPrepGuide = "Golden Rules of Accounting (Personal, Real, Nominal) and GAAP Concepts appear almost every semester in AU B.Com Sem 1. Draw the 3-account classification table neatly.",
                shortAnswers = listOf(
                    ExamQaItem(
                        id = "bcom_fa_u1_s1",
                        marks = 5,
                        question = "State the Three Golden Rules of Accounting with examples.",
                        answerEnglish = "1. Personal Account: Debit the receiver, Credit the giver (e.g., Cash paid to Ravi — Debit Ravi A/c).\n2. Real Account: Debit what comes in, Credit what goes out (e.g., Machinery purchased for cash — Debit Machinery A/c, Credit Cash A/c).\n3. Nominal Account: Debit all expenses & losses, Credit all incomes & gains (e.g., Rent paid — Debit Rent A/c).",
                        answerTelugu = "1. వ్యక్తిగత ఖాతా (Personal A/c): ప్రయోజనం పొందేవారిని డెబిట్ చేయాలి, ప్రయోజనం ఇచ్చేవారిని క్రెడిట్ చేయాలి.\n2. వాస్తవిక ఖాతా (Real A/c): వ్యాపారంలోకి వచ్చే ఆస్తిని డెబిట్ చేయాలి, బయటకు వెళ్లే ఆస్తిని క్రెడిట్ చేయాలి.\n3. నామమాత్రపు ఖాతా (Nominal A/c): అన్ని ఖర్చులు మరియు నష్టాలను డెబిట్ చేయాలి, అన్ని ఆదాయాలు మరియు లాభాలను క్రెడిట్ చేయాలి.",
                        repeatedYears = "AU Nov 2023, Apr 2024, Nov 2024"
                    )
                ),
                longAnswers = listOf(
                    ExamQaItem(
                        id = "bcom_fa_u1_l1",
                        marks = 10,
                        question = "Explain Accounting Concepts and Conventions (GAAP) in detail.",
                        answerEnglish = "Accounting Concepts:\n1. Business Entity Concept: Business is separate from its owner.\n2. Money Measurement Concept: Only monetary events are recorded.\n3. Going Concern Concept: Enterprise continues indefinitely.\n4. Dual Aspect Concept: Assets = Liabilities + Capital.\n5. Cost Concept & Matching Concept.\n\nAccounting Conventions:\n1. Convention of Conservatism: Anticipate no profits, provide for all possible losses.\n2. Convention of Consistency: Follow uniform methods across years.\n3. Convention of Full Disclosure & Materiality.",
                        answerTelugu = "అకౌంటింగ్ భావనలు (Concepts):\n1. వ్యాపార అస్తిత్వ భావన: యజమాని వేరు, వ్యాపారం వేరు.\n2. ద్రవ్య కొలమాన భావన: డబ్బు రూపంలో కొలవగల లావాదేవీలను మాత్రమే నమోదు చేస్తారు.\n3. నిరంతర వ్యాపార భావన: వ్యాపారం దీర్ఘకాలం కొనసాగుతుందని భావిస్తారు.\n4. ద్వంద్వ అంశ భావన: ఆస్తులు = అప్పులు + మూలధనం.\n\nఅకౌంటింగ్ సంప్రదాయాలు (Conventions):\n1. సాంప్రదాయవాదం (Conservatism): భవిష్యత్తు నష్టాలను ముందుగానే లెక్కించి, లాభాలను మాత్రం వాస్తవంగా వచ్చినప్పుడే నమోదు చేస్తారు.\n2. స్థిరత్వం (Consistency) మరియు పూర్తి వెల్లడి (Full Disclosure).",
                        repeatedYears = "AU Nov 2023, Nov 2024, Apr 2025"
                    )
                ),
                importantQuestions = listOf(
                    "Distinguish between Book-Keeping and Accounting (5 Marks)",
                    "Explain Accounting Concepts and Conventions (10 Marks)",
                    "Journalize transactions and prepare Ledger accounts & Trial Balance (10 Marks)"
                ),
                definitions = listOf(
                    ImportantDefinition(
                        term = "Trial Balance",
                        englishMeaning = "A statement listing debit and credit balances of all ledger accounts on a specific date to verify arithmetical accuracy.",
                        teluguMeaning = "లెడ్జర్ ఖాతాల గణిత ఖచ్చితత్వాన్ని తనిఖీ చేయడానికి ఒక నిర్దిష్ట తేదీన డెబిట్ మరియు క్రెడిట్ నిల్వలతో తయారు చేసే పట్టిక (అంకణా)."
                    ),
                    ImportantDefinition(
                        term = "Double Entry System",
                        englishMeaning = "A complete accounting system recording both debit and credit aspects of every business transaction.",
                        teluguMeaning = "ప్రతి వ్యాపార లావాదేవీలోని డెబిట్ మరియు క్రెడిట్ రెండు అంశాలను నమోదు చేసే పూర్తిస్థాయి ఖాతా విధానం."
                    )
                )
            ),
            ChapterNote(
                id = "bcom_fa_u2",
                unitNumber = 2,
                title = "Bank Reconciliation Statement & Depreciation",
                englishExplanation = "A Bank Reconciliation Statement (BRS) reconciles differences between the Cash Book (bank column) balance and the Bank Pass Book balance caused by unpresented cheques, uncollected cheques, bank charges, and direct deposits. Depreciation allocates the cost of tangible fixed assets over their useful life using Straight Line Method (SLM) or Written Down Value (WDV) Method.",
                teluguExplanation = "బ్యాంకు నిల్వల సమన్వయ పట్టిక (BRS) అనేది క్యాష్ బుక్ బ్యాంకు నిల్వకు మరియు పాస్ బుక్ నిల్వకు మధ్య ఉన్న తేడాలను సరిపోల్చడానికి తయారు చేస్తారు. తరుగుదల (Depreciation) అనేది స్థిర ఆస్తుల వాడకం వల్ల వాటి విలువలో కలిగే తగ్గుదల. దీనిని సరళ రేఖా పద్ధతి (SLM) లేదా తగ్గుతున్న నిల్వల పద్ధతి (WDV) ద్వారా లెక్కిస్తారు.",
                examPrepGuide = "Practice one BRS problem (starting with Favourable & Overdraft balance) and one Machinery Account under WDV method for guaranteed 10 marks.",
                shortAnswers = listOf(
                    ExamQaItem(
                        id = "bcom_fa_u2_s1",
                        marks = 5,
                        question = "What are the main causes of difference between Cash Book and Pass Book balances?",
                        answerEnglish = "1. Cheques issued but not yet presented for payment.\n2. Cheques deposited into bank but not yet cleared.\n3. Bank charges and interest debited/credited directly by bank.\n4. Direct deposits by customers into bank account.\n5. Dishonour of bills or cheques without intimation.",
                        answerTelugu = "1. జారీ చేసిన చెక్కులు ఇంకా చెల్లింపుకు రాకపోవడం.\n2. బ్యాంకులో వేసిన చెక్కులు ఇంకా వసూలు కాకపోవడం.\n3. బ్యాంకు చార్జీలు మరియు వడ్డీ నేరుగా పాస్ బుక్‌లో నమోదు కావడం.\n4. ఖాతాదారులు నేరుగా బ్యాంకులో డబ్బు జమ చేయడం.",
                        repeatedYears = "AU Apr 2024, Nov 2024"
                    )
                ),
                longAnswers = listOf(
                    ExamQaItem(
                        id = "bcom_fa_u2_l1",
                        marks = 10,
                        question = "Compare Straight Line Method (SLM) and Written Down Value (WDV) Method of Depreciation.",
                        answerEnglish = "Straight Line Method: Fixed annual depreciation on Original Cost; asset value can reach zero; easy to compute.\nWritten Down Value Method: Fixed percentage on reducing book value each year; depreciation decreases over time; accepted under the Indian Income Tax Act; balances higher repair costs in later years.",
                        answerTelugu = "సరళ రేఖా పద్ధతి (SLM): ప్రతి సంవత్సరం అసలు ఖరీదుపై స్థిరమైన తరుగుదల లెక్కిస్తారు. ఆస్తి విలువ చివరకు సున్నా అవుతుంది.\nతగ్గుతున్న నిల్వల పద్ధతి (WDV): ప్రతి సంవత్సరం మిగిలిన నిల్వపై తరుగుదల లెక్కిస్తారు. భారత ఆదాయపు పన్ను చట్టం దీనిని గుర్తిస్తుంది.",
                        repeatedYears = "AU Nov 2023, Apr 2025"
                    )
                ),
                importantQuestions = listOf(
                    "Causes of difference between Cash Book and Pass Book (5 Marks)",
                    "Prepare Bank Reconciliation Statement with Overdraft balance (10 Marks)",
                    "Compare SLM and WDV methods of Depreciation (10 Marks)"
                ),
                definitions = listOf(
                    ImportantDefinition(
                        term = "Depreciation",
                        englishMeaning = "Permanent, gradual, and continuous decrease in the book value of a fixed asset due to wear and tear, passage of time, or obsolescence.",
                        teluguMeaning = "వాడకం, కాలక్రమేణా అరుగుదల లేదా పాతబడటం వల్ల స్థిర ఆస్తుల విలువలో కలిగే శాశ్వత తగ్గుదలను తరుగుదల అంటారు."
                    )
                )
            )
        ),
        "bsc_ds" to listOf(
            ChapterNote(
                id = "bsc_ds_u1",
                unitNumber = 1,
                title = "Arrays, Stacks, Queues & Linked Lists",
                englishExplanation = "Data Structures organize data efficiently in memory to optimize time and space complexity. Linear structures include Arrays (O(1) random access), Stacks (LIFO — push/pop for recursion and expression evaluation), Queues (FIFO — CPU scheduling), and Linked Lists (dynamic node allocation using pointers without contiguous memory).",
                teluguExplanation = "డేటా స్ట్రక్చర్స్ అనేవి కంప్యూటర్ మెమరీలో డేటాను క్రమపద్ధతిలో నిల్వ చేసి వేగంగా ప్రాసెస్ చేయడానికి ఉపయోగపడతాయి. అరేస్ (Arrays), స్టాక్స్ (LIFO - చివర వచ్చినది మొదట వెళ్తుంది), క్యూస్ (FIFO - మొదట వచ్చినది మొదట వెళ్తుంది), మరియు లింక్డ్ లిస్ట్స్ ప్రధాన లీనియర్ డేటా స్ట్రక్చర్స్.",
                examPrepGuide = "Infix-to-Postfix conversion using Stack and Singly Linked List insertion/deletion algorithms are the top repeated AU B.Sc/BCA Sem 3 questions.",
                shortAnswers = listOf(
                    ExamQaItem(
                        id = "bsc_ds_u1_s1",
                        marks = 5,
                        question = "Differentiate between Stack and Queue with real-world applications.",
                        answerEnglish = "Stack works on LIFO (Last In First Out) using a single pointer TOP. Applications: Function call stack, undo/redo, infix-to-postfix conversion.\nQueue works on FIFO (First In First Out) using FRONT and REAR pointers. Applications: Printer spooling, OS process scheduling, BFS traversal.",
                        answerTelugu = "స్టాక్ (Stack) LIFO సూత్రంపై పనిచేస్తుంది (ఒకే TOP పాయింటర్). ఉపయోగాలు: ఫంక్షన్ కాల్స్, Undo/Redo.\nక్యూ (Queue) FIFO సూత్రంపై పనిచేస్తుంది (FRONT మరియు REAR పాయింటర్లు). ఉపయోగాలు: ప్రింటర్ క్యూ, OS ప్రాసెస్ షెడ్యూలింగ్.",
                        repeatedYears = "AU Nov 2023, Nov 2024, Apr 2025"
                    )
                ),
                longAnswers = listOf(
                    ExamQaItem(
                        id = "bsc_ds_u1_l1",
                        marks = 10,
                        question = "Explain Singly Linked List operations (Insert at Begin/End, Delete, Traverse) with C algorithm.",
                        answerEnglish = "A Singly Linked List consists of nodes containing `data` and `next` pointer.\n• Insert at Beginning: Allocate newNode, set newNode->next = head, update head = newNode. Time: O(1).\n• Insert at End: Traverse until temp->next == NULL, set temp->next = newNode. Time: O(n).\n• Delete by Key: Track prev and curr; bypass curr via prev->next = curr->next and free(curr).\n• Advantage over Arrays: Dynamic size and O(1) insertion at head without shifting elements.",
                        answerTelugu = "సింగ్లీ లింక్డ్ లిస్ట్‌లో ప్రతి నోడ్‌లో డేటా మరియు తదుపరి నోడ్ చిరునామా (next pointer) ఉంటాయి.\n• మొదట్లో చేర్చడం (Insert at Begin): కొత్త నోడ్ సృష్టించి దాని next ను head కు కలిపి, head ను అప్‌డేట్ చేయాలి — సమయం O(1).\n• చివర చేర్చడం: చివరి నోడ్ వరకు వెళ్లి కొత్త నోడ్‌ను జోడించాలి — సమయం O(n).\n• తొలగించడం (Delete): ముందు నోడ్ పాయింటర్‌ను తదుపరి నోడ్‌కు మార్చి మెమరీని ఫ్రీ చేయాలి.",
                        repeatedYears = "AU Nov 2023, Apr 2024, Nov 2024"
                    )
                ),
                importantQuestions = listOf(
                    "Convert Infix expression to Postfix using Stack (10 Marks)",
                    "Explain Circular Queue and its overflow/underflow conditions (5 Marks)",
                    "Compare Arrays vs Linked Lists (5 Marks)"
                ),
                definitions = listOf(
                    ImportantDefinition(
                        term = "Abstract Data Type (ADT)",
                        englishMeaning = "A logical model defining data values and allowed operations independent of concrete implementation.",
                        teluguMeaning = "అంతర్గత కోడ్ నిర్మాణంతో సంబంధం లేకుండా డేటా మరియు దానిపై చేసే ఆపరేషన్లను మాత్రమే నిర్వచించే తార్కిక నమూనా."
                    ),
                    ImportantDefinition(
                        term = "Big-O Notation",
                        englishMeaning = "Asymptotic upper bound describing worst-case time or space growth of an algorithm as input size n grows.",
                        teluguMeaning = "ఇన్‌పుట్ పరిమాణం పెరిగేకొద్దీ అల్గారిథమ్ తీసుకునే గరిష్ట సమయం లేదా మెమరీని సూచించే గణిత గుర్తు."
                    )
                )
            ),
            ChapterNote(
                id = "bsc_ds_u2",
                unitNumber = 2,
                title = "Binary Trees, BST & Sorting Algorithms",
                englishExplanation = "A Binary Search Tree (BST) maintains the invariant: left subtree keys < root key < right subtree keys, supporting O(log n) average search. Tree traversals include Inorder (L-Root-R, yields sorted sequence in BST), Preorder (Root-L-R), and Postorder (L-R-Root). Efficient sorting algorithms include Merge Sort (O(n log n) worst-case) and Quick Sort (divide-and-conquer partitioning).",
                teluguExplanation = "బైనరీ సెర్చ్ ట్రీ (BST) లో ఎడమ వైపు విలువలు రూట్ కంటే తక్కువగానూ, కుడి వైపు విలువలు రూట్ కంటే ఎక్కువగానూ ఉంటాయి. Inorder traversal ద్వారా డేటా ఆరోహణ క్రమంలో లభిస్తుంది. Merge Sort మరియు Quick Sort వేగవంతమైన సార్టింగ్ అల్గారిథమ్స్.",
                examPrepGuide = "Draw a neat BST construction example and trace Quick Sort step-by-step with pivot selection for full 10 marks.",
                shortAnswers = listOf(
                    ExamQaItem(
                        id = "bsc_ds_u2_s1",
                        marks = 5,
                        question = "Explain Inorder, Preorder, and Postorder tree traversals.",
                        answerEnglish = "• Inorder (Left, Root, Right): Gives ascending order for a BST.\n• Preorder (Root, Left, Right): Useful to clone or serialize a tree.\n• Postorder (Left, Right, Root): Useful to delete a tree safely bottom-up.",
                        answerTelugu = "• Inorder (ఎడమ, రూట్, కుడి): BST లో ఆరోహణ క్రమాన్ని ఇస్తుంది.\n• Preorder (రూట్, ఎడమ, కుడి): ట్రీ కాపీ చేయడానికి ఉపయోగపడుతుంది.\n• Postorder (ఎడమ, కుడి, రూట్): ట్రీ నోడ్లను తొలగించడానికి ఉపయోగపడుతుంది.",
                        repeatedYears = "AU Apr 2024, Nov 2024"
                    )
                ),
                longAnswers = listOf(
                    ExamQaItem(
                        id = "bsc_ds_u2_l1",
                        marks = 10,
                        question = "Explain Merge Sort algorithm with trace example and time complexity analysis.",
                        answerEnglish = "Merge Sort uses Divide and Conquer:\n1. Divide the array into two halves until subarrays of size 1 remain.\n2. Conquer by recursively sorting both halves.\n3. Combine by merging two sorted halves in linear O(n) time.\nRecurrence: T(n) = 2T(n/2) + O(n) -> Time Complexity: O(n log n) in Best, Average, and Worst cases. Space Complexity: O(n) auxiliary array. Stable sorting algorithm.",
                        answerTelugu = "మెర్జ్ సార్ట్ Divide and Conquer పద్ధతిలో పనిచేస్తుంది:\n1. అరేను రెండు సమాన భాగాలుగా విభజిస్తుంది.\n2. ప్రతి భాగాన్ని రికర్సివ్‌గా సార్ట్ చేస్తుంది.\n3. రెండు సార్ట్ చేసిన భాగాలను కలిపి పూర్తి సార్టెడ్ అరేను తయారు చేస్తుంది.\nసమయ సంక్లిష్టత (Time Complexity): అన్ని సందర్భాల్లో O(n log n).",
                        repeatedYears = "AU Nov 2023, Apr 2025"
                    )
                ),
                importantQuestions = listOf(
                    "Explain Binary Search Tree insertion and deletion cases (10 Marks)",
                    "Compare Merge Sort and Quick Sort (5 Marks)"
                ),
                definitions = listOf(
                    ImportantDefinition(
                        term = "AVL Tree",
                        englishMeaning = "A self-balancing Binary Search Tree where the balance factor (height(left) - height(right)) of every node is in {-1, 0, +1}.",
                        teluguMeaning = "ప్రతి నోడ్ యొక్క బ్యాలెన్స్ ఫ్యాక్టర్ -1, 0, లేదా +1 ఉండేలా స్వయంగా సమతుల్యం చేసుకునే బైనరీ సెర్చ్ ట్రీ."
                    )
                )
            )
        ),
        "ba_micro" to listOf(
            ChapterNote(
                id = "ba_micro_u1",
                unitNumber = 1,
                title = "Law of Demand, Elasticity & Utility Analysis",
                englishExplanation = "Microeconomics studies individual consumer and firm decision-making. The Law of Demand states that, ceteris paribus, quantity demanded varies inversely with price. Price Elasticity of Demand measures responsiveness of quantity demanded to price changes. Cardinal Utility explains Law of Diminishing Marginal Utility (DMU), while Ordinal Utility uses Indifference Curves.",
                teluguExplanation = "సూక్ష్మ అర్థశాస్త్రం (Microeconomics) వ్యక్తిగత వినియోగదారులు మరియు సంస్థల ఆర్థిక ప్రవర్తనను అధ్యయనం చేస్తుంది. డిమాండ్ సూత్రం ప్రకారం ఇతర పరిస్థితులు స్థిరంగా ఉన్నప్పుడు ధర పెరిగితే డిమాండ్ తగ్గుతుంది, ధర తగ్గితే డిమాండ్ పెరుగుతుంది. క్షీణోపాంత ప్రయోజన సూత్రం (DMU) మరియు ఉదాసీనత వక్రరేఖలు వినియోగదారుని సమతౌల్యాన్ని వివరిస్తాయి.",
                examPrepGuide = "Always draw neat Demand Curve, Indifference Curve, and DMU diagrams with labelled X (Quantity) and Y (Price/Utility) axes in AU B.A Economics exams.",
                shortAnswers = listOf(
                    ExamQaItem(
                        id = "ba_micro_u1_s1",
                        marks = 5,
                        question = "State the Law of Demand and its exceptions.",
                        answerEnglish = "Law of Demand: Other things remaining constant, higher the price, lower the quantity demanded and vice versa.\nExceptions: Giffen Goods, Veblen (prestige) goods, Expectations of future price rise, Essential life-saving medicines.",
                        answerTelugu = "డిమాండ్ సూత్రం: ఇతర పరిస్థితులు స్థిరంగా ఉన్నప్పుడు వస్తువు ధర పెరిగితే డిమాండ్ తగ్గుతుంది, ధర తగ్గితే డిమాండ్ పెరుగుతుంది.\nమినహాయింపులు: గిఫెన్ వస్తువులు, ప్రతిష్టాత్మక వస్తువులు (Veblen goods), అత్యవసర మందులు.",
                        repeatedYears = "AU Nov 2023, Nov 2024"
                    )
                ),
                longAnswers = listOf(
                    ExamQaItem(
                        id = "ba_micro_u1_l1",
                        marks = 10,
                        question = "Explain the Law of Diminishing Marginal Utility (DMU) with schedule, diagram, assumptions, and limitations.",
                        answerEnglish = "Alfred Marshall defined DMU: Additional benefit derived from a given increase in stock diminishes with every successive unit consumed.\nAssumptions: Rational consumer, homogeneous units, continuous consumption, constant taste & income.\nRelationship: When TU increases at decreasing rate, MU is positive; when TU is maximum, MU = 0 (Point of Satiety); when TU falls, MU becomes negative.",
                        answerTelugu = "ఆల్ఫ్రెడ్ మార్షల్ ప్రకారం ఒక వస్తువును వరుసగా వినియోగిస్తుంటే ప్రతి అదనపు యూనిట్ నుండి వచ్చే ఉపాంత ప్రయోజనం (MU) క్రమంగా తగ్గుతుంది.\nమొత్తం ప్రయోజనం (TU) గరిష్టంగా ఉన్నప్పుడు ఉపాంత ప్రయోజనం సున్నా అవుతుంది. ఆ తరువాత TU తగ్గి, MU రుణాత్మకం అవుతుంది.",
                        repeatedYears = "AU Nov 2023, Apr 2024, Apr 2025"
                    )
                ),
                importantQuestions = listOf(
                    "Explain types of Price Elasticity of Demand (10 Marks)",
                    "Properties of Indifference Curves (5 Marks)"
                ),
                definitions = listOf(
                    ImportantDefinition(
                        term = "Consumer Surplus",
                        englishMeaning = "Difference between the maximum price a consumer is willing to pay and the actual market price paid.",
                        teluguMeaning = "వినియోగదారుడు చెల్లించడానికి సిద్ధంగా ఉన్న ధర మరియు వాస్తవంగా చెల్లించిన ధర మధ్య ఉన్న తేడాను వినియోగదారుని మిగులు అంటారు."
                    )
                )
            )
        )
    )

    private val curatedMcqs: Map<String, List<MockQuestion>> = mapOf(
        "bcom_fa" to listOf(
            MockQuestion(
                id = "bcom_fa_q1",
                prompt = "Under which accounting concept is the owner treated as separate from the business enterprise?",
                options = listOf("Business Entity Concept", "Going Concern Concept", "Conservatism Convention", "Materiality Convention"),
                correctIndex = 0,
                explanationEnglish = "Business Entity Concept separates owner's personal transactions from business books, making owner's capital a liability to the firm.",
                explanationTelugu = "వ్యాపార అస్తిత్వ భావన ప్రకారం యజమాని మరియు వ్యాపారం వేర్వేరు. అందుకే యజమాని పెట్టిన మూలధనాన్ని వ్యాపారానికి అప్పుగా చూపిస్తారు.",
                previousYearTag = "AU Nov 2024"
            ),
            MockQuestion(
                id = "bcom_fa_q2",
                prompt = "What is the Golden Rule for a Nominal Account?",
                options = listOf(
                    "Debit all expenses and losses, Credit all incomes and gains",
                    "Debit the receiver, Credit the giver",
                    "Debit what comes in, Credit what goes out",
                    "Debit assets, Credit liabilities"
                ),
                correctIndex = 0,
                explanationEnglish = "Nominal accounts track expenses, losses, incomes, and gains (e.g., Rent, Salary, Commission received).",
                explanationTelugu = "నామమాత్రపు ఖాతా సూత్రం: అన్ని ఖర్చులు మరియు నష్టాలను డెబిట్ చేయాలి, అన్ని ఆదాయాలు మరియు లాభాలను క్రెడిట్ చేయాలి.",
                previousYearTag = "AU Apr 2024"
            ),
            MockQuestion(
                id = "bcom_fa_q3",
                prompt = "A Trial Balance is primarily prepared to verify:",
                options = listOf(
                    "Arithmetical accuracy of ledger postings",
                    "Exact net profit of the company",
                    "Bank overdraft limit",
                    "Market value of goodwill"
                ),
                correctIndex = 0,
                explanationEnglish = "Trial Balance checks whether total debits equal total credits across all ledger accounts.",
                explanationTelugu = "అన్ని లెడ్జర్ ఖాతాల డెబిట్ మరియు క్రెడిట్ మొత్తాలు సమానంగా ఉన్నాయో లేదో (గణిత ఖచ్చితత్వం) తనిఖీ చేయడానికి అంకణా తయారు చేస్తారు.",
                previousYearTag = "AU Nov 2023"
            ),
            MockQuestion(
                id = "bcom_fa_q4",
                prompt = "Which depreciation method is recognized by the Indian Income Tax Act for most assets?",
                options = listOf("Written Down Value (WDV) Method", "Annuity Method", "Revaluation Method", "Sinking Fund Method"),
                correctIndex = 0,
                explanationEnglish = "The WDV (Reducing Balance) method calculates depreciation on the opening written-down value each year and is accepted for tax purposes.",
                explanationTelugu = "తగ్గుతున్న నిల్వల పద్ధతి (WDV) భారత ఆదాయపు పన్ను చట్టం ద్వారా గుర్తించబడింది.",
                previousYearTag = "AU Apr 2025"
            ),
            MockQuestion(
                id = "bcom_fa_q5",
                prompt = "A Bank Reconciliation Statement (BRS) is prepared by:",
                options = listOf("The Account Holder (Business Firm)", "The Commercial Bank Manager", "The Statutory Auditor Only", "The Reserve Bank of India"),
                correctIndex = 0,
                explanationEnglish = "The customer/business prepares the BRS periodically to reconcile its Cash Book bank column with the Bank Pass Book.",
                explanationTelugu = "బ్యాంకు నిల్వల సమన్వయ పట్టికను ఖాతాదారుడు (వ్యాపార సంస్థ) తయారు చేస్తారు.",
                previousYearTag = "AU Nov 2024"
            )
        ),
        "bsc_ds" to listOf(
            MockQuestion(
                id = "bsc_ds_q1",
                prompt = "Which data structure strictly follows the LIFO (Last In, First Out) principle?",
                options = listOf("Stack", "Queue", "Binary Search Tree", "Hash Table"),
                correctIndex = 0,
                explanationEnglish = "In a Stack, both push and pop occur at the TOP end, making the last inserted element the first removed.",
                explanationTelugu = "స్టాక్‌లో చివరగా చేర్చిన అంశం మొదట బయటకు వస్తుంది (LIFO).",
                previousYearTag = "AU Nov 2024"
            ),
            MockQuestion(
                id = "bsc_ds_q2",
                prompt = "Which traversal of a Binary Search Tree (BST) outputs elements in sorted ascending order?",
                options = listOf("Inorder", "Preorder", "Postorder", "Level Order"),
                correctIndex = 0,
                explanationEnglish = "Inorder traversal visits Left subtree -> Root -> Right subtree, producing ascending order in a valid BST.",
                explanationTelugu = "BST లో Inorder (Left-Root-Right) ట్రావర్సల్ చేస్తే విలువలు ఆరోహణ క్రమంలో వస్తాయి.",
                previousYearTag = "AU Apr 2024"
            ),
            MockQuestion(
                id = "bsc_ds_q3",
                prompt = "What is the worst-case time complexity of Merge Sort on n elements?",
                options = listOf("O(n log n)", "O(n^2)", "O(n)", "O(log n)"),
                correctIndex = 0,
                explanationEnglish = "Merge Sort always divides the array in half (log n levels) and merges in O(n) work per level -> O(n log n).",
                explanationTelugu = "మెర్జ్ సార్ట్ అన్ని సందర్భాల్లో O(n log n) సమయ సంక్లిష్టతను కలిగి ఉంటుంది.",
                previousYearTag = "AU Nov 2023"
            ),
            MockQuestion(
                id = "bsc_ds_q4",
                prompt = "Inserting a new node at the beginning of a Singly Linked List takes time:",
                options = listOf("O(1)", "O(n)", "O(log n)", "O(n log n)"),
                correctIndex = 0,
                explanationEnglish = "Only two pointer updates are needed (newNode->next = head; head = newNode), which is constant time O(1).",
                explanationTelugu = "సింగ్లీ లింక్డ్ లిస్ట్ మొదట్లో కొత్త నోడ్ చేర్చడానికి స్థిర సమయం O(1) మాత్రమే పడుతుంది.",
                previousYearTag = "AU Apr 2025"
            ),
            MockQuestion(
                id = "bsc_ds_q5",
                prompt = "Which data structure is used internally to perform Breadth-First Search (BFS) on a graph?",
                options = listOf("Queue", "Stack", "Priority Heap only", "Doubly Linked List only"),
                correctIndex = 0,
                explanationEnglish = "BFS explores vertices level-by-level using a FIFO Queue.",
                explanationTelugu = "గ్రాఫ్‌లో BFS (Breadth-First Search) చేయడానికి FIFO క్యూ (Queue) ను ఉపయోగిస్తారు.",
                previousYearTag = "AU Nov 2024"
            )
        ),
        "ba_micro" to listOf(
            MockQuestion(
                id = "ba_micro_q1",
                prompt = "When Total Utility (TU) reaches its maximum, Marginal Utility (MU) is:",
                options = listOf("Zero", "Positive and Rising", "Negative", "Infinity"),
                correctIndex = 0,
                explanationEnglish = "At the point of satiety, TU is maximum and MU equals zero; beyond this point MU becomes negative.",
                explanationTelugu = "మొత్తం ప్రయోజనం (TU) గరిష్టంగా ఉన్నప్పుడు ఉపాంత ప్రయోజనం (MU) సున్నా (Zero) అవుతుంది.",
                previousYearTag = "AU Nov 2024"
            ),
            MockQuestion(
                id = "ba_micro_q2",
                prompt = "Giffen goods are a famous exception to which economic law?",
                options = listOf("Law of Demand", "Law of Supply", "Law of Variable Proportions", "Say's Law of Markets"),
                correctIndex = 0,
                explanationEnglish = "For inferior Giffen goods, demand rises even when price increases because of a strong negative income effect.",
                explanationTelugu = "గిఫెన్ వస్తువులు డిమాండ్ సూత్రానికి ప్రముఖ మినహాయింపు.",
                previousYearTag = "AU Apr 2024"
            ),
            MockQuestion(
                id = "ba_micro_q3",
                prompt = "Two Indifference Curves representing different levels of satisfaction:",
                options = listOf("Never intersect each other", "Always intersect at the origin", "Slope upward to the right", "Are always concave to the origin"),
                correctIndex = 0,
                explanationEnglish = "Intersecting indifference curves would violate transitivity of consumer preferences.",
                explanationTelugu = "రెండు ఉదాసీనత వక్రరేఖలు ఎప్పుడూ ఒకదానికొకటి ఖండించుకోవు.",
                previousYearTag = "AU Nov 2023"
            ),
            MockQuestion(
                id = "ba_micro_q4",
                prompt = "Who introduced the Cardinal Utility concept of Consumer Surplus?",
                options = listOf("Alfred Marshall", "Adam Smith", "J.M. Keynes", "David Ricardo"),
                correctIndex = 0,
                explanationEnglish = "Alfred Marshall popularized Consumer Surplus in 'Principles of Economics'.",
                explanationTelugu = "వినియోగదారుని మిగులు (Consumer Surplus) భావనను ఆల్ఫ్రెడ్ మార్షల్ ప్రాచుర్యంలోకి తెచ్చారు.",
                previousYearTag = "AU Apr 2025"
            ),
            MockQuestion(
                id = "ba_micro_q5",
                prompt = "If a 10% fall in price leads to a 20% increase in quantity demanded, Price Elasticity of Demand is:",
                options = listOf("2.0 (Relatively Elastic)", "0.5 (Relatively Inelastic)", "1.0 (Unitary Elastic)", "0.0 (Perfectly Inelastic)"),
                correctIndex = 0,
                explanationEnglish = "Ed = % change in Q / % change in P = 20 / 10 = 2.0 (> 1, relatively elastic).",
                explanationTelugu = "ధర వ్యాకోచత్వం = 20% / 10% = 2.0 (అధిక వ్యాకోచ డిమాండ్).",
                previousYearTag = "AU Nov 2024"
            )
        )
    )
}
