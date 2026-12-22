package it.casachiara.app

import android.content.Context
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import it.casachiara.app.data.SettingsManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appLaunchesAndShowsHome() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val homeTitle = context.getString(R.string.main_home_title_line1)
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
            runCatching {
                composeRule.onAllNodesWithText(homeTitle).fetchSemanticsNodes().isNotEmpty()
            }.getOrDefault(false)
        }

        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.onNodeWithText(homeTitle).assertExists()
        composeRule.onNodeWithText(context.getString(R.string.main_nav_home)).assertExists()
    }

    @Test
    fun darkModeSwitchUpdatesAndPersistsPreference() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settingsManager = SettingsManager(context)
        val initialDarkMode = runBlocking {
            settingsManager.settings.first().darkModeEnabled
        }
        val initialSubtitle = context.getString(
            if (initialDarkMode) {
                R.string.settings_dark_mode_subtitle_on
            } else {
                R.string.settings_dark_mode_subtitle_off
            }
        )
        val homeTitle = context.getString(R.string.main_home_title_line1)

        try {
            composeRule.waitUntil(timeoutMillis = 10_000) {
                composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
                runCatching {
                    composeRule.onAllNodesWithText(homeTitle).fetchSemanticsNodes().isNotEmpty()
                }.getOrDefault(false)
            }
            composeRule.onNodeWithContentDescription(
                context.getString(R.string.main_cd_open_settings)
            ).performClick()
            composeRule.waitUntil(timeoutMillis = 10_000) {
                runCatching {
                    composeRule.onAllNodesWithText(initialSubtitle).fetchSemanticsNodes().isNotEmpty()
                }.getOrDefault(false)
            }

            composeRule.onNodeWithTag("dark_mode_switch")
                .performScrollTo()
                .performClick()

            composeRule.waitUntil(timeoutMillis = 10_000) {
                runBlocking {
                    settingsManager.settings.first().darkModeEnabled == !initialDarkMode
                }
            }
            val expectedSubtitle = context.getString(
                if (initialDarkMode) {
                    R.string.settings_dark_mode_subtitle_off
                } else {
                    R.string.settings_dark_mode_subtitle_on
                }
            )
            composeRule.onNodeWithText(expectedSubtitle).assertExists()
        } finally {
            runBlocking {
                settingsManager.setDarkModeEnabled(initialDarkMode)
            }
        }
    }
}
