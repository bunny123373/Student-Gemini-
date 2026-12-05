package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.catalog.AuAcademicCatalog
import com.example.data.local.LocalStudyRepository
import com.example.domain.model.RegulationYear
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches AU Degree Study Hub`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("AU Degree Study Hub", context.getString(R.string.app_name))
    }

    @Test
    fun `catalog supports Andhra University plus all universities and all AU courses`() {
        assertEquals("Andhra University (AU)", AuAcademicCatalog.universities.first().name)
        assertTrue(AuAcademicCatalog.universities.size >= 8)
        assertEquals(7, AuAcademicCatalog.courses.size)
        val courseIds = AuAcademicCatalog.courses.map { it.id }.toSet()
        assertTrue("bcom_gen" in courseIds)
        assertTrue("bcom_ca" in courseIds)
        assertTrue("bsc_all" in courseIds)
        assertTrue("ba_all" in courseIds)
        assertTrue("bba" in courseIds)
        assertTrue("bca" in courseIds)
        assertTrue("other_ug" in courseIds)
    }

    @Test
    fun `syllabus regulations are strictly isolated and never mixed`() {
        val r23Subjects = AuAcademicCatalog.getSubjects(RegulationYear.R2023.code, "bcom_gen")
        val r25Subjects = AuAcademicCatalog.getSubjects(RegulationYear.R2025.code, "bcom_gen")

        assertTrue(r23Subjects.isNotEmpty())
        assertTrue(r25Subjects.isNotEmpty())
        assertTrue(r23Subjects.all { it.regulation == "2023" && it.code.contains("R23") })
        assertTrue(r25Subjects.all { it.regulation == "2025" && it.code.contains("R25") })
        assertTrue(r23Subjects.map { it.id }.intersect(r25Subjects.map { it.id }.toSet()).isEmpty())
    }

    @Test
    fun `global search finds bilingual subjects and previous question papers`() {
        val results = AuAcademicCatalog.globalSearch(
            query = "Accounting",
            regulationFilter = "2024"
        )
        assertTrue(results.any { it.type == "SUBJECT" && it.regulation == "2024" })
        assertTrue(results.any { it.type == "PAPER" && it.regulation == "2024" })
    }

    @Test
    fun `local study repository persists profile bookmarks notes star qs and solved papers without sign in`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo1 = LocalStudyRepository(context)
        assertFalse(repo1.isCloudSynced)

        assertTrue(repo1.updateAcademicPreferences("Osmania University (OU)", "bca", "2025", 3).isSuccess)
        assertTrue(repo1.updateExamCountdownAndMastery("Sem 3 Finals", 1_800_000_000_000L, listOf("star_q1")).isSuccess)
        assertTrue(repo1.toggleBookmark("PAPER", "paper_1", "DBMS Paper", "BCA Sem 3", "sub_dbms", "2025", null).getOrThrow())
        assertTrue(
            repo1.saveStarQuestion(
                subjectId = "sub_dbms",
                subjectName = "DBMS",
                university = "Osmania University (OU)",
                regulation = "2025",
                semester = 3,
                unitNumber = 2,
                starRating = 5,
                marks = 10,
                question = "Explain BCNF with example.",
                answerEnglish = "A relation is in BCNF if every determinant is a candidate key.",
                answerTelugu = "ప్రతి డిటర్మినెంట్ క్యాండిడేట్ కీగా ఉంటే అది BCNF.",
                examTip = "Include functional dependency diagram."
            ).isSuccess
        )
        assertTrue(
            repo1.saveSolvedPaper(
                paperId = "paper_1",
                subjectId = "sub_dbms",
                subjectName = "DBMS",
                courseName = "BCA",
                university = "Osmania University (OU)",
                regulation = "2025",
                semester = 3,
                examYear = 2025,
                sessionLabel = "Nov/Dec",
                solutionsJson = "[{\"section\":\"A\",\"marks\":5,\"question\":\"Define SQL\",\"answerEnglish\":\"Structured Query Language\",\"answerTelugu\":\"స్ట్రక్చర్డ్ క్వెరీ లాంగ్వేజ్\"}]"
            ).isSuccess
        )

        // Fresh instance simulates app restart and verifies JSON disk persistence
        val repo2 = LocalStudyRepository(context)
        val reloadedProfile = repo2.observeUserProfile().first()!!
        assertEquals("Osmania University (OU)", reloadedProfile.selectedUniversity)
        assertEquals("bca", reloadedProfile.selectedCourseId)
        assertEquals("2025", reloadedProfile.selectedRegulation)
        assertEquals(3, reloadedProfile.selectedSemester)
        assertEquals("Sem 3 Finals", reloadedProfile.nextExamTitle)
        assertEquals(listOf("star_q1"), reloadedProfile.masteredQuestionIds)

        assertEquals(1, repo2.observeBookmarks().first().size)
        assertEquals(1, repo2.observeStarQuestions().first().size)
        assertEquals(1, repo2.observeSolvedPapers().first().size)
    }
}
