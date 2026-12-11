package com.example

import android.content.Context
import android.view.inputmethod.EditorInfo
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.EnterActionType
import com.example.ime.LumaTyperImeService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun appNameMatchesLumaTyper() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("LumaTyper", appName)
    }

    @Test
    fun systemClipboardPreservesBanglaUnicodeMultilineAndEmojis() {
        val app = ApplicationProvider.getApplicationContext<LumaTyperApplication>()
        val sample = "আমি বাংলা ভালোবাসি 🇧🇩✨\nকেমন আছো?\nপৃথিবী সুন্দর 👨‍👩‍👧‍👦"

        app.clipboardRepository.writeSystemClipboard(sample, "TestClip")
        val read = app.clipboardRepository.readSystemClipboardNow()

        assertEquals(sample, read.text)
        assertFalse(read.isSensitive)
    }

    @Test
    fun enterActionResolvesIntelligentlyForEditorInfoFields() {
        assertEquals(EnterActionType.RETURN, LumaTyperImeService.resolveEnterAction(null))

        val searchInfo = EditorInfo().apply { imeOptions = EditorInfo.IME_ACTION_SEARCH }
        assertEquals(EnterActionType.SEARCH, LumaTyperImeService.resolveEnterAction(searchInfo))

        val sendInfo = EditorInfo().apply { imeOptions = EditorInfo.IME_ACTION_SEND }
        assertEquals(EnterActionType.SEND, LumaTyperImeService.resolveEnterAction(sendInfo))

        val doneInfo = EditorInfo().apply { imeOptions = EditorInfo.IME_ACTION_DONE }
        assertEquals(EnterActionType.DONE, LumaTyperImeService.resolveEnterAction(doneInfo))

        val nextInfo = EditorInfo().apply { imeOptions = EditorInfo.IME_ACTION_NEXT }
        assertEquals(EnterActionType.NEXT, LumaTyperImeService.resolveEnterAction(nextInfo))

        val goInfo = EditorInfo().apply { imeOptions = EditorInfo.IME_ACTION_GO }
        assertEquals(EnterActionType.GO, LumaTyperImeService.resolveEnterAction(goInfo))

        val noEnterActionInfo = EditorInfo().apply {
            imeOptions = EditorInfo.IME_ACTION_DONE or EditorInfo.IME_FLAG_NO_ENTER_ACTION
        }
        assertEquals(EnterActionType.RETURN, LumaTyperImeService.resolveEnterAction(noEnterActionInfo))
    }
}
