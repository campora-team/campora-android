package cn.campora.app.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LegalWebSyncTest {
    @Test fun inAppBrowserAcceptsOnlyOfficialLegalPages() {
        assertEquals("使用条款", legalPageTitle("https://campora.cn/terms"))
        assertEquals("隐私政策", legalPageTitle("https://www.campora.cn/privacy/?from=app#s1"))
        assertEquals("开源许可", legalPageTitle("https://campora.cn/licenses.html"))
        assertNull(legalPageTitle("http://campora.cn/privacy"))
        assertNull(legalPageTitle("https://campora.cn.example.org/terms"))
        assertNull(legalPageTitle("https://campora.cn/help"))
    }
}
