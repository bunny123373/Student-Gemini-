package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.catalog.AuAcademicCatalog
import com.example.domain.model.RegulationYear
import org.junit.Assert.assertEquals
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
}
