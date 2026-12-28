package cn.campora.app.school

import cn.campora.app.feature.home.*
import cn.campora.app.navigation.BusinessNavigation
import cn.campora.app.school.api.*
import cn.campora.app.school.registry.SchoolRegistry
import org.junit.Assert.*
import org.junit.Test

class SchoolServicesTest {
    private val first = SchoolProviders.resolve("bupt")
    private fun context(provider: SchoolProvider) =
        CampusBusinessContext(provider, "", null, false, "", MobileAcademicState())

    @Test fun unsupportedSchoolsDoNotInheritLinksOrNotices() {
        for (id in listOf("none", "tust", "unregistered")) {
            val provider = SchoolProviders.resolve(id)
            assertNull(provider.services.noticePage(true))
            assertNull(provider.services.assignmentPage(""))
            assertTrue(provider.services.channels.isEmpty())
            assertTrue(CampusBusinessPolicy.visibleGroups(context(provider)).isEmpty())
            for (route in first.webRoutes.keys + listOf("electricity", "notices", "assignments")) {
                assertFalse(BusinessNavigation.isInternal(route, provider))
                assertNotEquals(AccessGate.OPEN, CampusBusinessPolicy.gate(context(provider), route))
            }
        }
    }

    @Test fun onlyDeclaredDetailsAreAllowed() {
        val services = first.services
        val root = requireNotNull(services.assignmentPage(""))
        assertEquals(root, services.webRoot("$root/123"))
        assertNull(services.webRoot("$root/"))
        assertNull(services.webRoot("${root}X/123"))
        assertNull(services.webRoot("$root/123/456"))
        assertNull(services.webRoot("${services.noticesRoute}/123"))
        assertNull(services.noticePage(false))
        assertNotNull(services.noticePage(true))
        assertTrue(BusinessNavigation.isInternal("$root/123", first))
    }

    @Test fun sameRouteUsesSelectedSchoolLabelsAndPolicy() {
        val alternative = object : SchoolProvider {
            override val school = CampusSchool("demo", "示例大学")
            override val services = SchoolServices(
                listOf(SchoolService("bus", "通勤车", ServiceGroup.LIFE)),
                dailyOrder = listOf("bus"), platform = "示例平台"
            )
        }
        assertEquals("通勤车", DailyChannelPolicy.forSchool("bus,rooms", alternative).single().label)
        assertEquals("通勤车", CampusBusinessPolicy.visibleGroups(context(alternative)).single().entries.single().title)
        assertEquals(AccessGate.OPEN, CampusBusinessPolicy.gate(context(alternative), "bus"))
        assertEquals(AccessGate.SELECT_CAMPUS, CampusBusinessPolicy.gate(context(first), "bus"))
        assertNull(alternative.services.webRoot(first.services.assignmentRoute!!))
    }

    @Test fun allProvidersHaveConsistentServices() {
        for (provider in SchoolRegistry.providers) {
            val services = provider.services
            assertEquals(services.capabilities.keys, (services.tools + services.links).map { it.route }.toSet() +
                listOfNotNull(services.byRoute["notices"]?.route))
            assertTrue(services.channels.all { channel -> services.tools.any { it.route == channel.route } })
            assertTrue(services.links.all { it.externalUrl?.startsWith("https://") == true })
        }
    }
}
