package cn.campora.app.feature.academic

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GradesLogicTest {
    @Test
    fun classifyScore_handlesNumericAndTextGrades() {
        assertEquals(GradeScoreTone.EXCELLENT, GradesLogic.classifyScore("95"))
        assertEquals(GradeScoreTone.EXCELLENT, GradesLogic.classifyScore("90.0"))
        assertEquals(GradeScoreTone.EXCELLENT, GradesLogic.classifyScore("优秀"))
        assertEquals(GradeScoreTone.EXCELLENT, GradesLogic.classifyScore("A-"))
        assertEquals(GradeScoreTone.NORMAL, GradesLogic.classifyScore("88"))
        assertEquals(GradeScoreTone.NORMAL, GradesLogic.classifyScore("通过"))
        assertEquals(GradeScoreTone.FAIL, GradesLogic.classifyScore("59.5"))
        assertEquals(GradeScoreTone.FAIL, GradesLogic.classifyScore("不及格"))
        assertEquals(GradeScoreTone.PENDING, GradesLogic.classifyScore("未公布"))
        assertEquals(GradeScoreTone.PENDING, GradesLogic.classifyScore(""))
    }

    @Test
    fun summarizeTerm_computesWeightedAverageOnlyForNumericScores() {
        val items = listOf(
            GradeCourseItem("高数", "90", "4", "4.0", "必修", 90.0, 4.0, 4.0),
            GradeCourseItem("英语", "80", "2", "3.0", "必修", 80.0, 2.0, 3.0),
            GradeCourseItem("体育", "通过", "1", "—", "必修", null, 1.0, null)
        )
        val summary = GradesLogic.summarizeTerm(items)
        assertEquals(7.0, summary.totalCredits, 0.001)
        assertEquals(3, summary.courseCount)
        assertEquals((90.0 * 4.0 + 80.0 * 2.0) / 6.0, summary.weightedAverage!!, 0.001)
    }

    @Test
    fun summarizeTerm_returnsNullWeightedAverageWhenNoNumericScores() {
        val items = listOf(
            GradeCourseItem("体育", "通过", "1", "—", "必修", null, 1.0, null)
        )
        val summary = GradesLogic.summarizeTerm(items)
        assertNull(summary.weightedAverage)
    }

    @Test
    fun filterAndSort_filtersNatureAndSortsByScoreOrCredit() {
        val items = listOf(
            GradeCourseItem("A", "82", "2", "3.2", "选修", 82.0, 2.0, 3.2),
            GradeCourseItem("B", "95", "4", "4.0", "必修", 95.0, 4.0, 4.0),
            GradeCourseItem("C", "未公布", "3", "—", "必修", null, 3.0, null)
        )
        val requiredOnly = GradesLogic.filterAndSort(items, "必修", GradeSortMode.DEFAULT)
        assertEquals(listOf("B", "C"), requiredOnly.map { it.name })

        val byScore = GradesLogic.filterAndSort(items, "", GradeSortMode.SCORE_DESC)
        assertEquals(listOf("B", "A", "C"), byScore.map { it.name })

        val byCredit = GradesLogic.filterAndSort(items, "", GradeSortMode.CREDIT_DESC)
        assertEquals(listOf("B", "C", "A"), byCredit.map { it.name })
    }

    @Test
    fun trendPoints_sortsChronologicallyAndSkipsInvalidTerms() {
        val t1 = JSONObject().put("id", "2025-2026-2").put("gpa", "3.85")
        val t2 = JSONObject().put("id", "2025-2026-1").put("gpa", "3.62")
        val t3 = JSONObject().put("id", "2024-2025-2").put("gpa", "")
        val points = GradesLogic.trendPoints(listOf(t1, t2, t3))
        assertEquals(listOf("2025-2026-1", "2025-2026-2"), points.map { it.termId })
        assertEquals(listOf("25-1", "25-2"), points.map { it.shortLabel })
    }
}
