package cn.campora.app.feature.account

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthOtpAndGuideTest {
    @Test
    fun extractOtpDigits_handlesPlainAndEmbeddedText() {
        assertEquals("482910", extractOtpDigits("482910"))
        assertEquals("482910", extractOtpDigits("你的 Campora 验证码是 482910，10分钟内有效。"))
        assertEquals("482910", extractOtpDigits("482-910"))
        assertEquals("123456", extractOtpDigits("12345678"))
        assertEquals("48", extractOtpDigits("48"))
        assertEquals("", extractOtpDigits("没有数字"))
        assertEquals("", extractOtpDigits("   "))
    }

    @Test
    fun guideStepsAndForwardDirectionWorkProperly() {
        assertTrue(AuthFlowStep.WELCOME.isGuideStep)
        assertTrue(AuthFlowStep.LEGAL.isGuideStep)
        assertTrue(AuthFlowStep.STATS.isGuideStep)
        assertTrue(AuthFlowStep.ACCOUNT_CHOICE.isGuideStep)
        assertFalse(AuthFlowStep.EMAIL.isGuideStep)
        assertFalse(AuthFlowStep.VERIFY_CODE.isGuideStep)
        assertFalse(AuthFlowStep.SET_PASSWORD.isGuideStep)
        assertFalse(AuthFlowStep.ENTER_PASSWORD.isGuideStep)

        assertTrue(authStepForward(AuthFlowStep.ACCOUNT_CHOICE, AuthFlowStep.EMAIL))
        assertFalse(authStepForward(AuthFlowStep.EMAIL, AuthFlowStep.ACCOUNT_CHOICE))
        assertTrue(authStepForward(AuthFlowStep.EMAIL, AuthFlowStep.VERIFY_CODE))
        assertTrue(authStepForward(AuthFlowStep.VERIFY_CODE, AuthFlowStep.SET_PASSWORD))
        assertFalse(authStepForward(AuthFlowStep.SET_PASSWORD, AuthFlowStep.VERIFY_CODE))
    }
}
