package com.example.studymate

import android.content.Context
import android.content.SharedPreferences
import com.example.studymate.data.ThemeStore
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.*
import org.junit.Test

class ThemeStoreTest {

    @Test
    fun saveDarkMode_savesToSharedPreferences() {
        val context = mockk<Context>()
        val prefs = mockk<SharedPreferences>()
        val editor = mockk<SharedPreferences.Editor>(relaxed = true)

        every { context.getSharedPreferences("studymate_theme_prefs", Context.MODE_PRIVATE) } returns prefs
        every { prefs.edit() } returns editor

        ThemeStore.saveDarkMode(context, true)
        verify { editor.putBoolean("is_dark_mode", true) }
    }

    @Test
    fun loadDarkMode_readsFromSharedPreferences() {
        val context = mockk<Context>()
        val prefs = mockk<SharedPreferences>()

        every { context.getSharedPreferences("studymate_theme_prefs", Context.MODE_PRIVATE) } returns prefs
        every { prefs.getBoolean("is_dark_mode", false) } returns true

        val isDark = ThemeStore.loadDarkMode(context)
        assertTrue(isDark)
    }
}
