package cn.campora.app.school.api

internal data class DailyDestination(val route: String, val label: String)

internal enum class ServiceGroup(val key: String, val label: String) {
    LEARNING("learning", "教务学习"), LIFE("campus_life", "校园生活")
}

internal data class SchoolService(
    val route: String,
    val title: String,
    val group: ServiceGroup,
    val access: ServiceKind = ServiceKind.PUBLIC,
    val keywords: String = "",
    val subtitle: String = "",
    val shortTitle: String = title,
    val requiresCampus: Boolean = false,
    val allowsSavedAcademicLogin: Boolean = false,
    val externalUrl: String? = null,
    val systemBrowser: Boolean = false
)

/** Metadata and routing are resolved from the selected school only. */
internal class SchoolServices(
    entries: List<SchoolService> = emptyList(),
    dailyOrder: List<String> = emptyList(),
    val platform: String = "教学平台",
    val attachmentHint: String = "点击校园服务中的附件即可下载",
    val campusExample: String = "输入常用校区",
    val noticesRoute: String? = null,
    val assignmentRoute: String? = null,
    val webRoutes: Map<String, String> = emptyMap()
) {
    val byRoute = entries.associateBy { it.route }
    val capabilities = entries.associate { it.route to it.access }
    val externalLinks = entries.mapNotNull { service -> service.externalUrl?.let { service.route to it } }.toMap()
    val channels = dailyOrder.map { DailyDestination(it, byRoute.getValue(it).title) }
    val tools = entries.filter { it.externalUrl == null && it.route != "notices" }
    val links = entries.filter { it.externalUrl != null }

    init {
        require(dailyOrder.distinct() == dailyOrder)
        require(byRoute.size == entries.size)
        require(entries.none { it.route in dailyOrder && it.externalUrl != null })
        require(webRoutes.keys.all { it.startsWith("school_web/") })
        require(noticesRoute == null || noticesRoute in webRoutes && "notices" in capabilities)
        require(assignmentRoute == null || assignmentRoute in webRoutes && "assignments" in capabilities)
    }

    fun webRoot(route: String): String? {
        if (route in webRoutes) return route
        val root = assignmentRoute ?: return null
        if (!route.startsWith("$root/")) return null
        val id = route.substring(root.length + 1)
        return root.takeIf { id.isNotBlank() && '/' !in id && '?' !in id && '#' !in id }
    }

    fun assignmentPage(id: String): String? = assignmentRoute?.let { root ->
        if (id.isBlank()) root else "$root/" + android.net.Uri.encode(id)
    }

    fun noticePage(authenticated: Boolean): String? = noticesRoute?.takeIf { authenticated }

    companion object { val EMPTY = SchoolServices() }
}
