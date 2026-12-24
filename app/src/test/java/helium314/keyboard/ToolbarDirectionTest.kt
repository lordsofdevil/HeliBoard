// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import android.view.View
import android.view.View.LAYOUT_DIRECTION_LTR
import android.view.View.LAYOUT_DIRECTION_RTL
import android.view.inputmethod.EditorInfo
import androidx.core.content.edit
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.latin.InputAttributes
import helium314.keyboard.latin.LatinIME
import helium314.keyboard.latin.R
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.suggestions.SuggestionStripView
import helium314.keyboard.latin.utils.ToolbarMode
import helium314.keyboard.latin.utils.prefs
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@RunWith(RobolectricTestRunner::class)
@Config(shadows = [ShadowInputMethodService::class])
class ToolbarDirectionTest {
    private val latinIME = Robolectric.setupService(LatinIME::class.java)
    private lateinit var strip: SuggestionStripView

    private fun createStrip(variable: Boolean, alwaysRight: Boolean?) {
        latinIME.prefs().edit {
            putString(Settings.PREF_TOOLBAR_MODE, ToolbarMode.EXPANDABLE.name)
            putBoolean(Settings.PREF_VARIABLE_TOOLBAR_DIRECTION, variable)
            if (alwaysRight == null) remove(Settings.PREF_TOOLBAR_ALWAYS_RIGHT)
            else putBoolean(Settings.PREF_TOOLBAR_ALWAYS_RIGHT, alwaysRight)
        }
        Settings.getInstance().loadSettings(latinIME, Locale.US, InputAttributes(EditorInfo(), false, latinIME.packageName))
        KeyboardSwitcher.getInstance().onCreateInputView(latinIME, true)
        strip = KeyboardSwitcher.getInstance().stripContainer.findViewById(R.id.suggestion_strip_view)
    }

    private fun arrow() = strip.findViewById<View>(R.id.suggestions_strip_toolbar_key)

    private fun wordsDirection() = strip.findViewById<View>(R.id.suggestions_strip).layoutDirection

    /** does the actual layout and checks where the arrow is, and that it points away from its edge */
    private fun assertArrow(right: Boolean) {
        val width = 1000
        strip.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.EXACTLY)
        )
        strip.layout(0, 0, width, 100)
        assertEquals(right, arrow().left > width / 2)
        assertEquals(if (right) -1f else 1f, arrow().scaleX)
    }

    @Test fun newOptionIsOffByDefault() {
        assertFalse(Defaults.PREF_TOOLBAR_ALWAYS_RIGHT)
        createStrip(variable = true, alwaysRight = null)
        assertFalse(Settings.getValues().mToolbarAlwaysRight)
    }

    @Test fun variableDirectionStillFollowsLanguage() {
        createStrip(variable = true, alwaysRight = false)
        strip.setRtl(true)
        assertArrow(right = true)
        strip.setRtl(false)
        assertArrow(right = false)
    }

    @Test fun fixedDirectionStaysLeft() {
        createStrip(variable = false, alwaysRight = false)
        strip.setRtl(true)
        assertArrow(right = false)
        strip.setRtl(false)
        assertArrow(right = false)
    }

    @Test fun alwaysRightInAllLanguages() {
        for (variable in listOf(true, false)) {
            createStrip(variable, alwaysRight = true)
            strip.setRtl(false)
            assertArrow(right = true)
            strip.setRtl(true)
            assertArrow(right = true)
        }
    }

    @Test fun arrowTurnsAroundWhenToolbarOpens() {
        createStrip(variable = true, alwaysRight = true)
        strip.setRtl(false)
        strip.setToolbarVisibility(true)
        assertEquals(1f, arrow().scaleX)
        strip.setRtl(false)
        assertEquals(1f, arrow().scaleX)
        strip.setToolbarVisibility(false)
        assertArrow(right = true)
    }

    @Test fun suggestedWordsKeepTheirDirection() {
        createStrip(variable = true, alwaysRight = true)
        strip.setRtl(false)
        assertEquals(LAYOUT_DIRECTION_LTR, wordsDirection())
        strip.setRtl(true)
        assertEquals(LAYOUT_DIRECTION_RTL, wordsDirection())
    }
}
