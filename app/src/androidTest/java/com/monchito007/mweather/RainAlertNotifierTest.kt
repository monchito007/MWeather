package com.monchito007.mweather

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.monchito007.mweather.alerts.RainAlertNotifier
import com.monchito007.mweather.domain.model.RainAlert
import com.monchito007.mweather.ui.weather.AppLanguage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RainAlertNotifierTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val alert = RainAlert("Madrid", "2026-12-17T14:00", 70, 1.2)

    @Before
    fun allowNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            instrumentation.uiAutomation.grantRuntimePermission(
                context.packageName,
                Manifest.permission.POST_NOTIFICATIONS
            )
        }
    }

    @After
    fun clear() {
        manager.cancel(RainAlertNotifier.NOTIFICATION_ID)
    }

    /** Title and text of the notification shown for [alert]. Posting is asynchronous, so it waits. */
    private fun shown(alert: RainAlert, language: AppLanguage): Pair<String, String> {
        RainAlertNotifier(context).notify(alert, language)
        val deadline = System.currentTimeMillis() + 5_000
        while (System.currentTimeMillis() < deadline) {
            val notification = manager.activeNotifications
                .firstOrNull { it.id == RainAlertNotifier.NOTIFICATION_ID }?.notification
            if (notification != null) {
                assertNotNull(notification.contentIntent)
                val extras = notification.extras
                return extras.getCharSequence(Notification.EXTRA_TITLE).toString() to
                    extras.getCharSequence(Notification.EXTRA_TEXT).toString()
            }
            Thread.sleep(50)
        }
        throw AssertionError("Notification not shown")
    }

    @Test
    fun spanishAlertShowsCityTimeProbabilityAndAmount() {
        val (title, text) = shown(alert, AppLanguage.SPANISH)

        assertEquals("Lluvia en Madrid", title)
        assertEquals("Hacia las 14:00 · 70% de probabilidad · 1,2 mm", text)
    }

    @Test
    fun englishAlertForAnUnknownPlace() {
        val (title, text) = shown(alert.copy(locationName = ""), AppLanguage.ENGLISH)

        assertEquals("Rain expected near you", title)
        assertEquals("Around 14:00 · 70% chance · 1.2 mm", text)
    }
}
