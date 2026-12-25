package com.oushnikbhaduri.jivanos.ui.theme

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LookStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `the look stays after a restart`() {
        assertEquals("Maroon", LookStore(context).settings.value.theme)
        val chosen = LookSettings("Mint", ColorMode.DARK, lessMotion = true, vibrate = false)
        LookStore(context).set(chosen)
        assertEquals(chosen, LookStore(context).settings.value)
    }
}
