package cn.campora.app.navigation
import cn.campora.app.school.api.*
import cn.campora.app.school.registry.SchoolRegistry

internal data class BusinessDestination(val route:String,val title:String,val keywords:String="",val external:Boolean=false)
internal data class BusinessGroup(val route:String,val title:String,val entries:List<BusinessDestination>)

internal object BusinessNavigation {
    val tabs=listOf(BusinessDestination("home","主页","首页"),BusinessDestination("schedule","日常","课表 课程表"),BusinessDestination("services","功能","全部功能"),BusinessDestination("my","我的","账户 个人"))
    private fun groupsFor(services: Collection<SchoolService>) = ServiceGroup.entries.mapNotNull { group ->
        val items = services.filter { it.group == group }.distinctBy { it.route }.map {
            BusinessDestination(it.route, it.title, it.keywords, it.externalUrl != null)
        }
        if (items.isEmpty()) null else BusinessGroup(group.key, group.label, items)
    }
    fun groupsFor(provider: SchoolProvider) = groupsFor(provider.services.byRoute.values)
    // Registration needs every possible destination. Visibility always uses the active provider.
    val groups = groupsFor(SchoolRegistry.providers.flatMap { it.services.byRoute.values })
    val entries=groups.flatMap { it.entries }.distinctBy { it.route }
    val destinations=(tabs+groups.map { BusinessDestination(it.route,it.title) }+entries).distinctBy { it.route }
    val titles=destinations.associate { it.route to it.title }+mapOf("settings" to "设置","schedule/detail" to "课程表","news" to "校园资讯" )
    val shortcuts=listOf("grades","exams","assignments","rooms","map","bus","notices")
    fun external(route: String, provider: cn.campora.app.school.api.SchoolProvider): String? = provider.externalLinks[route]
    fun isTab(route:String)=tabs.any { it.route==route }
    fun isInternal(route: String, provider: SchoolProvider? = null): Boolean {
        if (route.startsWith("school_web/")) return provider?.services?.webRoot(route) != null
        if (provider != null && entries.any { it.route == route } && !isTab(route)) {
            return provider.services.byRoute[route]?.let { it.externalUrl == null } == true
        }
        return route in setOf("schedule/detail", "news") || route.startsWith("course/") ||
            destinations.any { it.route == route && !it.external }
    }
}
