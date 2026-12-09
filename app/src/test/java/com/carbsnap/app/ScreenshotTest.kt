package com.carbsnap.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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

    private fun snapshotHome(darkTheme: Boolean) {
        paparazzi.snapshot {
            CarbSnapTheme(darkTheme = darkTheme) {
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
                                        CarbItem("Батончик", 60.0, 37.0),
                                        CarbItem("Кофе с молоком", 200.0, 8.0)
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
                                        CarbItem("Овсянка на молоке", 250.0, 30.0)
                                    ),
                                    totalCarbsG = 30.0,
                                    rangeMinG = 26.0,
                                    rangeMaxG = 34.0,
                                    confidence = "medium",
                                    note = ""
                                ),
                                photoCount = 0,
                                text = "Овсянка на молоке, 250 г"
                            )
                        ),
                        onHistoryClick = {},
                        onClearHistory = {}
                    )
                }
            }
        }
    }

    private fun snapshotSettings(darkTheme: Boolean) {
        paparazzi.snapshot {
            CarbSnapTheme(darkTheme = darkTheme) {
                Box(Modifier.fillMaxSize()) {
                    AuroraBackground(Modifier.fillMaxSize())
                    SettingsScreen(
                        initialKey = "",
                        onSave = {},
                        onClose = {}
                    )
                }
            }
        }
    }

    private fun snapshotResult(darkTheme: Boolean) {
        paparazzi.snapshot {
            CarbSnapTheme(darkTheme = darkTheme) {
                Box(Modifier.fillMaxSize()) {
                    AuroraBackground(Modifier.fillMaxSize())
                    ResultScreen(
                        result = CarbResult(
                            items = listOf(
                                CarbItem("Батончик", 60.0, 37.0),
                                CarbItem("Кофе с молоком", 200.0, 8.0)
                            ),
                            totalCarbsG = 45.0,
                            rangeMinG = 40.0,
                            rangeMaxG = 52.0,
                            confidence = "high",
                            note = "Этикетка прочитана, вес нетто 60 г."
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
