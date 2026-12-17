package com.monchito007.mweather

import android.Manifest
import android.location.Location
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.tasks.CancellationToken
import com.google.android.gms.tasks.TaskCompletionSource
import com.google.android.gms.tasks.Tasks
import com.monchito007.mweather.data.location.DeviceLocationProviderImpl
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.lang.reflect.Proxy

@RunWith(AndroidJUnit4::class)
class DeviceLocationProviderTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private var freshLocationToken: CancellationToken? = null

    @Before
    fun grantLocationPermission() {
        listOf(
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION
        ).forEach { instrumentation.uiAutomation.grantRuntimePermission(context.packageName, it) }
    }

    @Test
    fun locationThatNeverArrives_givesUpAndCancelsTheRequest() = runBlocking {
        val provider = DeviceLocationProviderImpl(context, locationTimeoutMs = 300) {
            fakeClient(lastLocation = null)
        }

        val location = withTimeout(5_000) { provider.getCurrentLocation() }

        assertNull(location)
        assertTrue(freshLocationToken!!.isCancellationRequested)
    }

    @Test
    fun lastKnownLocation_isUsedWithoutAskingForAFreshOne() = runBlocking {
        val madrid = Location("test").apply {
            latitude = 40.4
            longitude = -3.7
        }
        val provider = DeviceLocationProviderImpl(context) { fakeClient(lastLocation = madrid) }

        val location = provider.getCurrentLocation()

        assertEquals(40.4, location!!.latitude, 0.0)
        assertEquals(-3.7, location.longitude, 0.0)
        assertNull(freshLocationToken)
    }

    /** Client whose fresh location request never completes, like a device without signal. */
    private fun fakeClient(lastLocation: Location?): FusedLocationProviderClient =
        Proxy.newProxyInstance(
            javaClass.classLoader,
            arrayOf(FusedLocationProviderClient::class.java)
        ) { _, method, args ->
            when (method.name) {
                "getLastLocation" -> Tasks.forResult(lastLocation)
                "getCurrentLocation" -> {
                    freshLocationToken = args[1] as CancellationToken
                    TaskCompletionSource<Location>().task
                }
                else -> throw UnsupportedOperationException(method.name)
            }
        } as FusedLocationProviderClient
}
