package cn.campora.app.school.bupt

import cn.campora.app.school.bupt.bus.Bus
import cn.campora.app.school.bupt.electricity.DormElectricity
import cn.campora.app.school.bupt.map.CampusMap
import cn.campora.app.school.bupt.web.BuptWebSessionBridge
import cn.campora.app.school.bupt.web.BuptWebViewerPage

import androidx.compose.runtime.Composable
import cn.campora.app.school.PersistedSsoCookie
import cn.campora.app.school.SchoolSessionManager
import cn.campora.app.school.api.SchoolDownload
import cn.campora.app.school.api.SchoolPages
import org.json.JSONObject

internal object BuptPages : SchoolPages {
    override val assignmentUrl: (String) -> String = BuptWebSessionBridge::assignmentWebUrl
    @Composable override fun NativePage(route: String, reference: JSONObject, campus: String, open: (String) -> Unit) {
        when (route) {
            "electricity" -> DormElectricity(open)
            "bus" -> Bus(reference, campus, open)
            "map" -> CampusMap(reference, campus)
        }
    }

    @Composable override fun WebPage(
        route: String, schoolSsoCookies: List<PersistedSsoCookie>,
        session: SchoolSessionManager, open: (String) -> Unit,
        webDownloadHandler: (String) -> SchoolDownload, close: () -> Unit
    ) {
        when {
            route == NOTICE_PAGE -> BuptWebViewerPage(
                title = "北邮校园通知",
                initialUrl = BuptWebSessionBridge.OFFICIAL_NOTICES_URL,
                ssoCookies = schoolSsoCookies,
                onOpenExternal = open,
                onDownload = webDownloadHandler("校园通知"),
                onRenewPortal = session::renewPortal,
                onClose = close
            )
            buptServices.webRoot(route) == ASSIGNMENT_PAGE -> {
                val assignmentId = route.removePrefix(ASSIGNMENT_PAGE).removePrefix("/")
                    .let { android.net.Uri.decode(it) }
                BuptWebViewerPage(
                    title = if (assignmentId.isBlank()) "教学云" else "教学云作业",
                    initialUrl = if (assignmentId.isBlank()) BuptWebSessionBridge.UCLOUD_HOME_URL else BuptWebSessionBridge.assignmentWebUrl(assignmentId),
                    ssoCookies = schoolSsoCookies,
                    onOpenExternal = open,
                    onDownload = webDownloadHandler("教学云"),
                    onRenewPortal = {
                        session.renewLearningSessionForWeb()
                    },
                    allowUcloudInApp = true,
                    onClose = close
                )
            }
        }
    }
}
