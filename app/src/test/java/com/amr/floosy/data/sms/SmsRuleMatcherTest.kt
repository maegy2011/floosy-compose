package com.amr.floosy.data.sms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsRuleMatcherTest {

    @Test
    fun normalizeArabicDigits_convertsArabicIndicAndPersian() {
        assertEquals("1234567890", SmsRuleMatcher.normalizeArabicDigits("١٢٣٤٥٦٧٨٩٠"))
        assertEquals("0123456789", SmsRuleMatcher.normalizeArabicDigits("۰۱۲۳۴۵۶۷۸۹"))
        assertEquals("abc 123", SmsRuleMatcher.normalizeArabicDigits("abc ١٢٣"))
        assertEquals("", SmsRuleMatcher.normalizeArabicDigits(""))
    }

    @Test
    fun ruleKeys_splitsOnHash_andNormalizesArabic() {
        val keys = SmsRuleMatcher.ruleKeys("تم خصم # مبلغ # من حسابك")
        assertEquals(listOf("تم خصم", "مبلغ", "من حسابك"), keys)

        // تشكيل واختلاف الهمزات والتاء المربوطة يتوحدوا
        val normalized = SmsRuleMatcher.ruleKeys("تَمّ الخَصْم # إيداع # تحويله")
        assertEquals(listOf("تم الخصم", "ايداع", "تحويله"), normalized)

        // أجزاء فارغة تُتجاهل
        assertEquals(listOf("خصم"), SmsRuleMatcher.ruleKeys("# خصم #"))
        assertTrue(SmsRuleMatcher.ruleKeys("").isEmpty())
    }

    @Test
    fun matches_requiresAllPartsInOrder() {
        val rule = "تم خصم # من حسابك"
        assertTrue(SmsRuleMatcher.matches(rule, "تم خصم 500 جنيه من حسابك رقم 1234"))
        // ترتيب معكوس = لا مطابقة
        assertFalse(SmsRuleMatcher.matches(rule, "من حسابك تم خصم 500"))
        // جزء ناقص = لا مطابقة
        assertFalse(SmsRuleMatcher.matches(rule, "تم خصم 500 جنيه"))
        // قاعدة فاضية = لا مطابقة
        assertFalse(SmsRuleMatcher.matches("", "أي رسالة"))
    }

    @Test
    fun matches_toleratesArabicDigitsAndTashkeel() {
        val rule = "خصم # جنيه"
        assertTrue(SmsRuleMatcher.matches(rule, "خَصْم ١٢٣٤ جُنَيْه"))
        assertTrue(SmsRuleMatcher.matches("رصيد # 100", "رصيدك الحالي ١٠٠ جنيه"))
    }

    @Test
    fun previewCount_countsMatchingBodiesOnly() {
        val rule = "تم خصم # جنيه"
        val bodies = listOf(
            "تم خصم 25 جنيه من حسابك",
            "تم إيداع 100 جنيه",
            "تم خصم 10 دولار",
            "تم خصم ٥٠ جنيه",
        )
        assertEquals(2, SmsRuleMatcher.previewCount(rule, bodies))
        assertEquals(0, SmsRuleMatcher.previewCount(rule, emptyList()))
        assertEquals(0, SmsRuleMatcher.previewCount("", bodies))
    }

    @Test
    fun nearScore_countsOrderedPrefixParts() {
        val parts = SmsRuleMatcher.ruleKeys("تم خصم # مبلغ # حسابك")
        assertEquals(3, SmsRuleMatcher.nearScore("تم خصم مبلغ من حسابك", parts))
        assertEquals(2, SmsRuleMatcher.nearScore("تم خصم مبلغ كبير", parts))
        assertEquals(0, SmsRuleMatcher.nearScore("رسالة أخرى", parts))
    }
}
