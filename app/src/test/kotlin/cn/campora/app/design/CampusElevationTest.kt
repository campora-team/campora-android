package cn.campora.app.design
import org.junit.Assert.*
import org.junit.Test
class CampusElevationTest {
    @Test fun levelsAreMonotone() {
        assertTrue(CampusShadows.lobes(CampusElevation.Flat).isEmpty())
        val levels=CampusElevation.entries.drop(1)
        assertTrue(levels.zipWithNext().all { (a,b) ->
            CampusShadows.lobes(a).maxOf { it.extent+it.y } < CampusShadows.lobes(b).maxOf { it.extent+it.y }
        })
    }
}
