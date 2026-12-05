package com.forge.workout.ui

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.forge.workout.R
import com.forge.workout.preferences.PreferencesRepository
import com.forge.workout.ui.screens.settings.UpdateSettings
import com.forge.workout.updates.UpdateCheckResult
import com.forge.workout.viewmodel.UpdateViewModel
import java.util.UUID
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "en-rUS-w400dp-h800dp-mdpi")
@LooperMode(LooperMode.Mode.PAUSED)
class UpdateSettingsHostTest {
    @get:Rule val compose = createComposeRule()

    @Test fun labeledSwitchOptsOutAndManualCheckRemainsAvailable() {
        val context = RuntimeEnvironment.getApplication()
        val preferences = PreferencesRepository(context, "update-settings-" + UUID.randomUUID())
        val updates = UpdateViewModel(preferences, { true }, { UpdateCheckResult.UpToDate })
        compose.setContent {
            MaterialTheme {
                Column {
                    UpdateSettings(updates, enabled = true, onCheck = { updates.checkManually("settings") },
                        onDownload = {})
                }
            }
        }
        val label = context.getString(R.string.update_automatic_check)
        compose.waitUntil(5_000) {
            compose.onAllNodes(hasText(label) and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(label).assertIsOn().assertIsEnabled().performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasText(label) and isOff()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(context.getString(R.string.update_check)).assertIsEnabled().performClick()
        val current = context.getString(R.string.update_current)
        compose.waitUntil(5_000) { compose.onAllNodes(hasText(current)).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(current).assertIsDisplayed()
    }
}
