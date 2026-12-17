package com.amr.floosy.domain.engine

import com.amr.floosy.data.sms.SmsRuleMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleTemplateEngineTest {

    @Test
    fun template_replacesAmountWithPlaceholder() {
        val sms = "تم خصم 500 جنيه من حسابك"
        assertEquals("تم خصم # جنيه من حسابك", RuleTemplateEngine.template(sms))
    }

    @Test
    fun template_replacesDecimalsDatesAndTimes() {
        assertEquals(
            "تم شراء # جنيه يوم # الساعة #",
            RuleTemplateEngine.template("تم شراء 1,500.50 جنيه يوم 12/03/2026 الساعة 14:30")
        )
        assertEquals(
            "رصيدك # جنيه",
            RuleTemplateEngine.template("رصيدك ١٢٣٤٫٥ جنيه")
        )
    }

    @Test
    fun template_noDigits_keepsFixedText() {
        assertEquals("تم ايداع الراتب", RuleTemplateEngine.template("تم إيداع الراتب."))
        assertEquals("", RuleTemplateEngine.template(""))
        assertEquals("", RuleTemplateEngine.template(null))
        assertEquals("", RuleTemplateEngine.template("500"))
    }

    @Test
    fun template_multipleNumbers_collapsePlaceholders() {
        assertEquals(
            "تحويل # من # الي #",
            RuleTemplateEngine.template("تحويل 1000 من 1234 الي 5678")
        )
    }

    @Test
    fun keys_splitsAndNormalizes() {
        assertEquals(
            listOf("تم خصم", "جنيه"),
            RuleTemplateEngine.keys("تم خصم # جنيه")
        )
        assertEquals(
            listOf("تم الخصم", "ايداع", "تحويله"),
            RuleTemplateEngine.keys("تَمّ الخَصْم # إيداع # تحويله")
        )
        assertTrue(RuleTemplateEngine.keys("").isEmpty())
        assertTrue(RuleTemplateEngine.keys("# #").isEmpty())
    }

    @Test
    fun isTemplate_and_autoTemplate() {
        assertTrue(RuleTemplateEngine.isTemplate("تم خصم # جنيه"))
        assertFalse(RuleTemplateEngine.isTemplate("تم خصم 500 جنيه"))

        // فيه # بالفعل: يفضل زي ما هو
        assertEquals("تم خصم # جنيه", RuleTemplateEngine.autoTemplate("  تم خصم # جنيه  "))
        // مفيش #: يتحول لقالب تلقائي
        assertEquals(
            "تم خصم # جنيه",
            RuleTemplateEngine.autoTemplate("تم خصم 250 جنيه")
        )
        assertEquals("", RuleTemplateEngine.autoTemplate("   "))
        assertEquals("", RuleTemplateEngine.autoTemplate(null))
    }

    @Test
    fun template_matchesOriginalBody_andOtherAmounts() {
        val body = "تم خصم 500 جنيه من حسابك رقم 1234"
        val tpl = RuleTemplateEngine.template(body)
        assertTrue(SmsRuleMatcher.matches(tpl, body))
        assertTrue(SmsRuleMatcher.matches(tpl, "تم خصم 99 جنيه من حسابك رقم 77"))
        assertFalse(SmsRuleMatcher.matches(tpl, "تم إيداع 500 جنيه في حسابك"))
    }

    @Test
    fun template_resultIsNearMissWhenPartMissing() {
        val tpl = RuleTemplateEngine.template("تم خصم 500 جنيه من حسابك")
        assertTrue(SmsRuleMatcher.matches(tpl, "تم خصم 80 جنيه من حسابك رقم 1234"))
        assertTrue(SmsRuleMatcher.isNearMiss(tpl, "تم خصم 80 جنيه"))
        assertFalse(SmsRuleMatcher.isNearMiss(tpl, "رسالة تانية خالص"))
    }
}
