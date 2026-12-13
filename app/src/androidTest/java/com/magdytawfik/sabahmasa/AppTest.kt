package com.magdytawfik.sabahmasa
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.json.JSONArray
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import android.os.ParcelFileDescriptor

@RunWith(AndroidJUnit4::class)
class AppTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private fun q(tag: String) = ui.onNodeWithTag(tag)
    private fun seen(tag: String) { ui.waitUntil(20000){ui.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()} }
    private fun press(tag: String) { seen(tag); q(tag).performClick() }
    private fun shot(name: String) {
        ui.waitForIdle()
        val inst=InstrumentationRegistry.getInstrumentation()
        val bmp=inst.uiAutomation.takeScreenshot()
        val path=java.io.File(inst.targetContext.filesDir,"$name.png")
        path.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) }
        bmp.recycle()
    }
    private fun shell(cmd: String) { ParcelFileDescriptor.AutoCloseInputStream(InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(cmd)).use { it.readBytes() } }
    @Test fun fullDailyJourney() {
        seen("morning"); shot("01-home"); press("morning"); seen("count-m2"); shot("02-reading")
        assertTrue(q("dhikr-text").fetchSemanticsNode().config.contains(SemanticsProperties.StateDescription))
        press("virtue"); ui.onAllNodes(hasText("المصدر",substring=true)).assertCountEquals(0); press("close-virtue")
        press("dhikr-text"); seen("count-m3"); press("item-m2"); press("fold")
        press("count-m3"); ui.onNodeWithText("اضغط للعدّ   •   المتبقّي ٢").assertExists()
        ui.activityRule.scenario.recreate(); seen("count-m3"); ui.onNodeWithText("اضغط للعدّ   •   المتبقّي ٢").assertExists()
        press("reset"); press("cancel-reset"); seen("count-m3"); press("reset"); press("confirm-reset"); seen("count-m2")
        shell("cmd connectivity airplane-mode enable")
        val c=InstrumentationRegistry.getInstrumentation().targetContext
        val catalog=JSONArray(c.assets.open("adhkar.json").bufferedReader().use{it.readText()})
        try {
            for (idx in 0 until catalog.length()) {
                val d=catalog.getJSONObject(idx)
                if (d.getString("category")!="morning") continue
                repeat(d.getInt("repeat")) { press("count-${d.getString("id")}") }
            }
            seen("home-return"); shot("03-complete"); press("review"); seen("session"); press("back")
            press("evening"); seen("count-e2"); press("back"); press("settings")
            press("theme-dark"); shot("04-settings-dark"); press("theme-light"); press("theme-system")
            q("font-size").performSemanticsAction(SemanticsActions.SetProgress){it(1.5f)}
            press("haptics"); press("haptics")
            val scroll=ui.onNode(hasScrollAction())
            scroll.performScrollToNode(hasTestTag("time-morning")); press("time-morning"); press("cancel-time")
            scroll.performScrollToNode(hasTestTag("time-evening")); press("time-evening"); press("save-time")
            scroll.performScrollToNode(hasTestTag("toggle-morning")); shell("pm grant com.magdytawfik.sabahmasa android.permission.POST_NOTIFICATIONS"); press("toggle-morning"); press("toggle-morning")
            scroll.performScrollToNode(hasTestTag("toggle-evening")); press("toggle-evening"); press("toggle-evening")
            press("back"); press("morning"); seen("home-return"); press("home-return")
        } finally { shell("cmd connectivity airplane-mode disable") }
    }
}
