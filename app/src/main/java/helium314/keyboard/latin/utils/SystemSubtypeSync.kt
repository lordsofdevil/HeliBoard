// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.utils

import android.inputmethodservice.InputMethodService
import android.os.Build
import android.view.inputmethod.InputMethodSubtype
import helium314.keyboard.latin.RichInputMethodManager

/**
 * Tells Android about the languages enabled in HeliBoard, so Android shows its own globe button
 * below the keyboard and can switch between them.
 *
 * HeliBoard manages languages itself and only declares a dummy one in method_dummy.xml. Android 14
 * is the first version where a keyboard can enable its own languages, so nothing happens below that.
 */
object SystemSubtypeSync {
    private val TAG = SystemSubtypeSync::class.simpleName

    /** Gives Android the full list of enabled languages. It replaces the list Android had before. */
    fun updateLanguageList() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        if (!RichInputMethodManager.isInitialized()) return
        try {
            val richImm = RichInputMethodManager.getInstance()
            val imeId = richImm.inputMethodInfoOfThisIme.id
            val subtypes = SubtypeSettings.getSubtypesForAndroid()
            @Suppress("DEPRECATION") // there is no other way to add languages at runtime
            richImm.inputMethodManager.setAdditionalInputMethodSubtypes(imeId, subtypes.toTypedArray())
            // for subtypes with an ID, which all of ours have, hashCode is that ID
            richImm.inputMethodManager.setExplicitlyEnabledInputMethodSubtypes(imeId, subtypes.map { it.hashCode() }.toIntArray())
        } catch (e: RuntimeException) {
            Log.w(TAG, "could not give Android the language list", e)
        }
    }

    /**
     * Tells Android which language HeliBoard is using now, if Android has a different one.
     * Android then calls onCurrentInputMethodSubtypeChanged, which ignores the language already in use.
     */
    fun updateCurrentLanguage(service: InputMethodService) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        try {
            val richImm = RichInputMethodManager.getInstance()
            val subtype = getSubtypeToReport(
                richImm.currentSubtype.rawSubtype,
                richImm.inputMethodManager.currentInputMethodSubtype,
                SubtypeSettings.getSubtypesForAndroid()
            ) ?: return
            service.switchInputMethod(richImm.inputMethodInfoOfThisIme.id, subtype)
        } catch (e: RuntimeException) {
            Log.w(TAG, "could not tell Android the current language", e)
        }
    }

    /** @return [current] if Android should be told about it. Null if Android already uses it, or
     *  doesn't know it: that's the case for the extra language HeliBoard adds on the lock screen. */
    fun getSubtypeToReport(
        current: InputMethodSubtype,
        android: InputMethodSubtype?,
        known: List<InputMethodSubtype>
    ): InputMethodSubtype? = current.takeIf { it != android && it in known }
}
