package com.carbsnap.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Rule
import org.junit.Test

class ScreenshotTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        theme = "android:Theme.Material.NoActionBar"
    )

    @Test
    fun homeDark() = snapshotHome(darkTheme = true)

    @Test
    fun homeLight() = snapshotHome(darkTheme = false)

    @Test
    fun settingsDark() = snapshotSettings(darkTheme = true)

    @Test
    fun settingsLight() = snapshotSettings(darkTheme = false)

    @Test
    fun resultDark() = snapshotResult(darkTheme = true)

    @Test
    fun resultLight() = snapshotResult(darkTheme = false)

    @Test
    fun homeDarkEnglish() = snapshotHome(darkTheme = true, strings = EnglishStrings)

    @Test
    fun homeLightEnglish() = snapshotHome(darkTheme = false, strings = EnglishStrings)

    @Test
    fun settingsDarkEnglish() = snapshotSettings(darkTheme = true, strings = EnglishStrings)

    @Test
    fun settingsLightEnglish() = snapshotSettings(darkTheme = false, strings = EnglishStrings)

    @Test
    fun resultDarkEnglish() = snapshotResult(darkTheme = true, strings = EnglishStrings)

    @Test
    fun resultLightEnglish() = snapshotResult(darkTheme = false, strings = EnglishStrings)

    private fun snapshotHome(darkTheme: Boolean, strings: Strings = RussianStrings) {
        val english = strings.language == Language.ENGLISH
        val bar = if (english) "Chocolate bar" else "Батончик"
        val coffee = if (english) "Coffee with milk" else "Кофе с молоком"
        val oatmeal = if (english) "Oatmeal with milk" else "Овсянка на молоке"
        val oatmealText = if (english) "Oatmeal with milk, 250 g" else "Овсянка на молоке, 250 г"
        paparazzi.snapshot {
            CarbSnapTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(
                    LocalStrings provides strings,
                    LocalLanguage provides strings.language
                ) {
                    Box(Modifier.fillMaxSize()) {
                        AuroraBackground(Modifier.fillMaxSize())
                        HomeScreen(
                            onCamera = {},
                            onSubmitText = {},
                            onSettings = {},
                            history = listOf(
                                HistoryEntry(
                                    id = "1",
                                    createdAt = 1733660400000,
                                    result = CarbResult(
                                        items = listOf(
                                            CarbItem(bar, 60.0, 37.0),
                                            CarbItem(coffee, 200.0, 8.0)
                                        ),
                                        totalCarbsG = 45.0,
                                        rangeMinG = 40.0,
                                        rangeMaxG = 52.0,
                                        confidence = "high",
                                        note = ""
                                    ),
                                    photoCount = 2
                                ),
                                HistoryEntry(
                                    id = "2",
                                    createdAt = 1733574000000,
                                    result = CarbResult(
                                        items = listOf(
                                            CarbItem(oatmeal, 250.0, 30.0)
                                        ),
                                        totalCarbsG = 30.0,
                                        rangeMinG = 26.0,
                                        rangeMaxG = 34.0,
                                        confidence = "medium",
                                        note = ""
                                    ),
                                    photoCount = 0,
                                    text = oatmealText
                                )
                            ),
                            onHistoryClick = {},
                            onClearHistory = {}
                        )
                    }
                }
            }
        }
    }

    private fun snapshotSettings(darkTheme: Boolean, strings: Strings = RussianStrings) {
        paparazzi.snapshot {
            CarbSnapTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(
                    LocalStrings provides strings,
                    LocalLanguage provides strings.language
                ) {
                    Box(Modifier.fillMaxSize()) {
                        AuroraBackground(Modifier.fillMaxSize())
                        SettingsScreen(
                            initialKey = "",
                            language = AppLanguage.SYSTEM,
                            onLanguageChange = {},
                            onSave = {},
                            onClose = {}
                        )
                    }
                }
            }
        }
    }

    private fun snapshotResult(darkTheme: Boolean, strings: Strings = RussianStrings) {
        val english = strings.language == Language.ENGLISH
        val bar = if (english) "Chocolate bar" else "Батончик"
        val coffee = if (english) "Coffee with milk" else "Кофе с молоком"
        val note = if (english) {
            "Label read, net weight 60 g."
        } else {
            "Этикетка прочитана, вес нетто 60 г."
        }
        paparazzi.snapshot {
            CarbSnapTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(
                    LocalStrings provides strings,
                    LocalLanguage provides strings.language
                ) {
                    Box(Modifier.fillMaxSize()) {
                        AuroraBackground(Modifier.fillMaxSize())
                        ResultScreen(
                            result = CarbResult(
                                items = listOf(
                                    CarbItem(bar, 60.0, 37.0),
                                    CarbItem(coffee, 200.0, 8.0)
                                ),
                                totalCarbsG = 45.0,
                                rangeMinG = 40.0,
                                rangeMaxG = 52.0,
                                confidence = "high",
                                note = note
                            ),
                            photoCount = 2,
                            onAddText = {},
                            onAnother = {},
                            onHome = {}
                        )
                    }
                }
            }
        }
    }
}
