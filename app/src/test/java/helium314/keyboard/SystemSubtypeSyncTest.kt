// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import android.app.KeyguardManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodSubtype
import helium314.keyboard.latin.InputAttributes
import helium314.keyboard.latin.LatinIME
import helium314.keyboard.latin.RichInputMethodManager
import helium314.keyboard.latin.common.LocaleUtils.constructLocale
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.settings.SettingsSubtype
import helium314.keyboard.latin.settings.SettingsSubtype.Companion.toSettingsSubtype
import helium314.keyboard.latin.utils.LayoutType
import helium314.keyboard.latin.utils.SubtypeSettings
import helium314.keyboard.latin.utils.SubtypeUtilsAdditional
import helium314.keyboard.latin.utils.SystemSubtypeSync
import helium314.keyboard.latin.utils.prefs
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Locale
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(shadows = [ShadowInputMethodManager2::class])
class SystemSubtypeSyncTest {
    private val latinIME = Robolectric.setupService(LatinIME::class.java)
    private val shadow = shadowOf(RichInputMethodManager.getInstance().inputMethodManager) as ShadowInputMethodManager2
    private val english = SubtypeSettings.getResourceSubtypesForLocale(Locale.US).first()
    private val arabic = SubtypeSettings.getResourceSubtypesForLocale("ar".constructLocale()).first()

    @BeforeTest fun reset() {
        latinIME.prefs().edit()
            .putString(Settings.PREF_ENABLED_SUBTYPES, "")
            .putString(Settings.PREF_ADDITIONAL_SUBTYPES, "")
            .apply()
        SubtypeSettings.reloadEnabledSubtypes(latinIME)
        shadow.additionalSubtypes = null
        shadow.enabledHashCodes = null
    }

    private fun assertAndroidHas(vararg subtypes: InputMethodSubtype) {
        assertEquals(subtypes.toList(), shadow.additionalSubtypes)
        assertEquals(subtypes.map { it.hashCode() }, shadow.enabledHashCodes)
    }

    @Test fun addingAndRemovingLanguagesUpdatesAndroid() {
        SubtypeSettings.addEnabledSubtype(latinIME.prefs(), english)
        SubtypeSettings.addEnabledSubtype(latinIME.prefs(), arabic)
        assertAndroidHas(arabic, english)

        SubtypeSettings.removeEnabledSubtype(latinIME, arabic)
        assertAndroidHas(english)
    }

    @Test fun systemLanguagesAreUsedIfNoneAreChosen() {
        SystemSubtypeSync.updateLanguageList()
        assertTrue(shadow.additionalSubtypes!!.isNotEmpty())
        assertEquals(SubtypeSettings.getEnabledSubtypes(true), shadow.additionalSubtypes)
    }

    @Test fun customizedLanguageIsGivenToAndroid() {
        SubtypeSettings.addEnabledSubtype(latinIME.prefs(), arabic)
        val changed = arabic.toSettingsSubtype().withLayout(LayoutType.SYMBOLS, "symbols_arabic")
        SubtypeUtilsAdditional.changeAdditionalSubtype(arabic.toSettingsSubtype(), changed, latinIME)
        assertEquals(changed, shadow.additionalSubtypes!!.single().toSettingsSubtype())
    }

    @Test fun lockScreenLanguageIsNotGivenToAndroid() {
        SubtypeSettings.addEnabledSubtype(latinIME.prefs(), arabic)
        shadowOf(latinIME.getSystemService(KeyguardManager::class.java)).setIsDeviceLocked(true)
        Settings.getInstance().loadSettings(latinIME, Locale.US, InputAttributes(EditorInfo(), false, latinIME.packageName))
        val lockScreenSubtype = SettingsSubtype.fallbackSubtype.toAdditionalSubtype()
        assertTrue(lockScreenSubtype in SubtypeSettings.getEnabledSubtypes())

        SystemSubtypeSync.updateLanguageList()
        assertAndroidHas(arabic)
        assertNull(SystemSubtypeSync.getSubtypeToReport(lockScreenSubtype, arabic, SubtypeSettings.getSubtypesForAndroid()))
    }

    @Test fun currentLanguageIsOnlyReportedIfAndroidHasAnother() {
        val known = listOf(arabic, english)
        assertEquals(arabic, SystemSubtypeSync.getSubtypeToReport(arabic, english, known))
        assertEquals(arabic, SystemSubtypeSync.getSubtypeToReport(arabic, null, known))
        assertNull(SystemSubtypeSync.getSubtypeToReport(arabic, arabic, known))
    }

    @Test @Config(sdk = [33]) fun nothingHappensBelowAndroid14() {
        SubtypeSettings.addEnabledSubtype(latinIME.prefs(), english)
        assertNull(shadow.additionalSubtypes)
        assertNull(shadow.enabledHashCodes)
    }
}
