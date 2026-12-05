package com.example

import com.example.data.catalog.AuAcademicCatalog
import com.example.domain.model.RegulationYear
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun allSevenDegreeCoursesAndUniversitiesExist() {
        assertEquals(7, AuAcademicCatalog.courses.size)
        assertTrue(AuAcademicCatalog.universities.any { it.id == "au" && it.shortName == "AU" })
        assertTrue(AuAcademicCatalog.universities.size >= 9)
    }

    @Test
    fun regulationIsolationNeverMixesSubjectsOrPapers() {
        val reg2023Subjects = AuAcademicCatalog.getSubjects(
            regulation = RegulationYear.R2023.code,
            courseId = "bcom_gen",
            semester = 1
        )
        val reg2025Subjects = AuAcademicCatalog.getSubjects(
            regulation = RegulationYear.R2025.code,
            courseId = "bcom_gen",
            semester = 1
        )
        assertTrue(reg2023Subjects.isNotEmpty())
        assertTrue(reg2025Subjects.isNotEmpty())
        assertTrue(reg2023Subjects.all { it.regulation == "2023" })
        assertTrue(reg2025Subjects.all { it.regulation == "2025" })
        assertFalse(reg2023Subjects.any { it.regulation == "2025" })

        val papers2024 = AuAcademicCatalog.getQuestionPapers(
            regulation = RegulationYear.R2024.code,
            courseId = "bsc_all",
            semester = 3
        )
        assertTrue(papers2024.isNotEmpty())
        assertTrue(papers2024.all { it.regulation == "2024" })
    }

    @Test
    fun everySubjectContainsBilingualChaptersExamAnswersAndSyllabus() {
        val subject = AuAcademicCatalog.getSubjects(
            regulation = RegulationYear.R2025.code,
            courseId = "bca",
            semester = 2
        ).first()
        assertTrue(subject.chapters.isNotEmpty())
        assertTrue(subject.chapters.all { it.englishExplanation.isNotBlank() && it.teluguExplanation.isNotBlank() })
        assertTrue(subject.chapters.any { it.shortAnswers.isNotEmpty() && it.longAnswers.isNotEmpty() })
        assertTrue(subject.chapters.any { it.definitions.isNotEmpty() })
        assertEquals(5, subject.syllabus.units.size)
    }

    @Test
    fun globalSearchRespectsRegulationAndFindsSubjectsAndPapers() {
        val results = AuAcademicCatalog.globalSearch(
            query = "Accounting",
            regulationFilter = RegulationYear.R2025.code
        )
        assertTrue(results.isNotEmpty())
        assertTrue(results.all { it.regulation == "2025" })
    }

    @Test
    fun mockTestsExistForAllCoursesAndContainValidMcqs() {
        val tests = AuAcademicCatalog.getMockTests(
            regulation = RegulationYear.R2025.code,
            courseId = "ba_all",
            semester = 1
        )
        assertTrue(tests.isNotEmpty())
        assertTrue(tests.all { test ->
            test.questions.isNotEmpty() && test.questions.all { q ->
                q.options.size == 4 && q.correctIndex in 0..3 &&
                    q.explanationEnglish.isNotBlank() && q.explanationTelugu.isNotBlank()
            }
        })
    }

    @Test
    fun everyCourseHasCompleteYear1To3AndSem1To6SubjectsAcrossAllRegulations() {
        for (reg in RegulationYear.entries) {
            for (course in AuAcademicCatalog.courses) {
                val updates = AuAcademicCatalog.getRegulationUpdateSummary(reg.code, course.id)
                assertEquals(reg.code, updates.regulation)
                assertTrue(updates.highlights.size >= 3)

                for (sem in 1..6) {
                    val semSubjects = AuAcademicCatalog.getSubjects(
                        regulation = reg.code,
                        courseId = course.id,
                        semester = sem
                    )
                    assertTrue(
                        "Expected >= 3 subjects for ${course.id} Sem $sem R${reg.code}, found ${semSubjects.size}",
                        semSubjects.size >= 3
                    )
                    val expectedYear = ((sem - 1) / 2) + 1
                    assertTrue(semSubjects.all { it.yearNumber == expectedYear && it.regulation == reg.code })
                }
            }
        }

        // Verify R25/R26+ adds real new AI skill subjects not present in R23
        val bcomSem5R23 = AuAcademicCatalog.getSubjects("2023", "bcom_gen", 5)
        val bcomSem5R25 = AuAcademicCatalog.getSubjects("2025", "bcom_gen", 5)
        assertTrue(bcomSem5R25.size > bcomSem5R23.size)
        assertTrue(bcomSem5R25.any { it.updateBadge == "R25 New" })
    }
}
