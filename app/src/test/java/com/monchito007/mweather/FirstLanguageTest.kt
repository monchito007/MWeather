package com.monchito007.mweather

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.monchito007.mweather.data.preferences.DataStoreUserPreferencesRepository
import com.monchito007.mweather.ui.weather.AppLanguage
import com.monchito007.mweather.ui.weather.TemperatureUnit
import com.monchito007.mweather.ui.weather.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FirstLanguageTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun startsInThePhonesFirstLanguageThatTheAppHas() {
        assertEquals(AppLanguage.SPANISH, AppLanguage.forPhone(listOf("es", "en")))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.forPhone(listOf("en", "es")))
        assertEquals(AppLanguage.SPANISH, AppLanguage.forPhone(listOf("ca", "es", "en")))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.forPhone(listOf("fr", "de")))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.forPhone(emptyList()))
    }

    @Test
    fun theSavedLanguageWinsOverThePhones() = runTest {
        val store = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { folder.root.resolve("prefs.preferences_pb") }
        )
        val repository = DataStoreUserPreferencesRepository(store) { listOf("en") }
        assertEquals(AppLanguage.ENGLISH, repository.preferences.first().language)

        repository.saveDisplaySettings(TemperatureUnit.CELSIUS, AppLanguage.SPANISH, ThemeMode.SYSTEM, isHappyMode = false)

        assertEquals(AppLanguage.SPANISH, repository.preferences.first().language)
    }
}
