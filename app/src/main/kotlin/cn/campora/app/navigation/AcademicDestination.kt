package cn.campora.app.navigation

import androidx.core.net.toUri
import androidx.compose.runtime.Composable
import cn.campora.app.feature.academic.*
import cn.campora.app.feature.home.*
import cn.campora.app.school.SchoolSessionManager
import org.json.JSONObject

/** Identical access checks and data sources for the daily pager and detail routes. */
@Composable
internal fun AcademicDestination(
    route: String,
    business: CampusBusinessContext,
    data: JSONObject,
    reference: JSONObject,
    schools: SchoolSessionManager,
    open: (String) -> Unit,
    go: (String) -> Unit,
    download: (String, String) -> Unit,
    attendanceCounts: Map<String, Pair<Int, Int>> = emptyMap()
) {
    GatedBusiness(business, route, go) {
        val campus = business.campus
        val mobile = business.mobile
        val academic = schools.academicFor(business.school.id)
        val assignmentUrl = business.provider.pages?.assignmentUrl
        val context = androidx.compose.ui.platform.LocalContext.current
        val toast = cn.campora.app.design.LocalCampusToast.current
        fun browse(url: String) {
            if (!openInBrowser(context, url)) toast?.show("无法打开手机浏览器", isError = true)
        }
        when (route) {
            "schedule", "schedule/detail" -> Schedule(
                data = data,
                attendanceCounts = attendanceCounts,
                open = open,
                go = go
            )
            "grades" -> academic?.let { Grades(data, mobile, it, campus, open) }
            "rooms" -> Rooms(data, campus, open, mobile = mobile, repo = academic)
            "exams" -> AcademicExamsPage(
                data = data,
                mobile = mobile,
                repo = academic,
                campus = campus,
                open = open
            )
            "assignments" -> AcademicAssignmentsPage(
                data = data,
                assignmentState = business.assignmentState,
                open = open,
                onSyncAssignments = schools::syncAssignments,
                onLoadDetail = schools::loadAssignmentDetail,
                onOpenLearningWeb = assignmentUrl?.let { url ->
                    { business.provider.services.assignmentPage("")?.let(go) ?: browse(url("")) }
                },
                onOpenAssignmentWeb = assignmentUrl?.let { url ->
                    { id -> business.provider.services.assignmentPage(id)?.let(go) ?: browse(url(id)) }
                },
                onDownloadAttachment = download
            )
            else -> business.provider.pages?.NativePage(route, reference, campus, open)
        }
    }
}

internal fun openInBrowser(context: android.content.Context, url: String): Boolean {
    val uri = url.toUri()
    if (uri.scheme != "https" || uri.host.isNullOrBlank()) return false
    return runCatching {
        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, uri)
            .addCategory(android.content.Intent.CATEGORY_BROWSABLE))
    }.isSuccess
}
