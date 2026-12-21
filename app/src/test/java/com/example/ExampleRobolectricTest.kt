package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.airdropfarmer.app.integrations.future.FutureModuleRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches branding`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("AI Airdrop Farmer", context.getString(R.string.app_name))
    }

    @Test
    fun `future roadmap registry lists all 12 modular integrations`() {
        assertTrue(FutureModuleRegistry.allModules.size == 12)
    }
}
