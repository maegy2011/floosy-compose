package com.amr.floosy.data.migration

import android.content.SharedPreferences
import com.amr.floosy.domain.model.BankCard
import io.mockk.every
import io.mockk.mockk
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LegacyParsersTest {

    @Test
    fun `parseBankCards returns empty when no data`() {
        val prefs = mockk<SharedPreferences>(relaxed = true)
        every { prefs.getString(any(), any()) } returns null
        every { prefs.getStringSet(any(), any()) } returns null
        every { prefs.all } returns emptyMap()
        val result = LegacyParsers.parseBankCards(prefs)
        assertTrue(result.isEmpty())
    }

    @Test
    fun `parseSalaryPosts empty on null`() {
        val prefs = mockk<SharedPreferences>(relaxed = true)
        every { prefs.getString(any(), any()) } returns null
        every { prefs.getStringSet(any(), any()) } returns null
        every { prefs.all } returns emptyMap()
        val result = LegacyParsers.parseSalaryPosts(prefs)
        assertTrue(result.isEmpty())
    }
}