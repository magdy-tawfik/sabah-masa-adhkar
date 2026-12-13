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
import kotlinx.coroutines.runBlocking
import dagger.hilt.android.EntryPointAccessors
import android.app.NotificationManager

@RunWith(AndroidJUnit4::class)
class AppTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private fun q(tag: String) = ui.onNodeWithTag(tag)
    private fun seen(tag: String) {
        try { ui.waitUntil(20000){ui.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()} }
        catch(e: Throwable) { throw AssertionError("Missing node: $tag",e) }
    }
    private fun press(tag: String) { seen(tag); q(tag).performClick() }
    private fun shot(name: String) {
        ui.waitForIdle()
        Thread.sleep(500) // Wait for the emulator compositor, not just Compose semantics.
        val inst=InstrumentationRegistry.getInstrumentation()
        val bmp=inst.uiAutomation.takeScreenshot()
        val path=java.io.File(inst.targetContext.filesDir,"$name.png")
        path.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) }
        bmp.recycle()
    }
    private fun shell(cmd: String) { ParcelFileDescriptor.AutoCloseInputStream(InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(cmd)).use { it.readBytes() } }
    private fun remaining2() {
        ui.waitUntil(10000) { ui.onAllNodes(hasTestTag("count-m3") and hasText("٢")).fetchSemanticsNodes().isNotEmpty() }
    }
    @Test fun fullDailyJourney() {
        seen("morning"); q("morning").assertIsDisplayed(); q("evening").assertIsDisplayed(); Thread.sleep(1500); shot("01-home"); press("morning"); seen("dhikr-text"); shot("02-reading")
        assertTrue(q("dhikr-text").fetchSemanticsNode().config.contains(SemanticsProperties.StateDescription))
        q("session").performScrollToNode(hasTestTag("virtue")); shot("05-verse-end"); press("virtue"); ui.onAllNodes(hasText("المصدر",substring=true)).assertCountEquals(0); ui.onNodeWithText("من قالها حين يصبح أُجير من الجن حتى يمسي.").assertExists(); shot("06-virtue"); press("close-virtue")
        press("count-m2"); seen("count-m3"); q("session").performScrollToIndex(0); press("item-m2"); press("fold"); q("session").performScrollToIndex(1)
        press("count-m3"); remaining2()
        ui.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.CREATED)
        ui.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        remaining2(); shot("08-resumed")
        ui.activityRule.scenario.recreate(); seen("dhikr-text"); remaining2()
        press("reset"); press("cancel-reset"); seen("dhikr-text"); press("reset"); press("confirm-reset"); seen("count-m2")
        shell("cmd connectivity airplane-mode enable")
        val c=InstrumentationRegistry.getInstrumentation().targetContext
        val catalog=JSONArray(c.assets.open("adhkar.json").bufferedReader().use{it.readText()})
        try {
            for (idx in 0 until catalog.length()) {
                val d=catalog.getJSONObject(idx)
                if (d.getString("category")!="morning") continue
                val tag="count-${d.getString("id")}"
                seen(tag)
                if(d.getString("id")=="m4") {
                    ui.onAllNodesWithTag("virtue").assertCountEquals(0)
                    shot("07-no-virtue")
                }
                repeat(d.getInt("repeat")) { q(tag).performClick() }
            }
            seen("home-return"); shot("03-complete");
            shell("pm grant com.magdytawfik.sabahmasa android.permission.POST_NOTIFICATIONS")
            runBlocking {
                val graph=EntryPointAccessors.fromApplication(c,WorkerDependencies::class.java)
                val store=graph.store()
                val scheduler=graph.scheduler()
                try {
                    store.setReminder(Group.MORNING,true)
                    assertTrue(scheduler.canNotify())
                    scheduler.deliver(Group.MORNING,store.local.today())
                    assertTrue(c.getSystemService(NotificationManager::class.java).activeNotifications.isEmpty())
                    store.setReminder(Group.EVENING,true)
                    scheduler.deliver(Group.EVENING,store.local.today())
                    assertTrue(c.getSystemService(NotificationManager::class.java).activeNotifications.any { it.id == 32 })
                } finally {
                    store.setReminder(Group.MORNING,false); store.setReminder(Group.EVENING,false)
                    scheduler.clearNotification(Group.EVENING)
                }
            }
             press("review"); seen("session"); press("back")
            q("home-scroll").performScrollToNode(hasTestTag("evening")); press("evening"); seen("count-e2"); shot("10-evening"); press("back"); q("home-scroll").performScrollToNode(hasTestTag("settings")); press("settings")
            press("theme-dark"); shot("04-settings-dark"); press("back"); press("evening"); seen("count-e2"); shot("11-reading-dark"); press("back"); press("settings"); press("theme-light"); press("theme-system")
            q("font-size").performSemanticsAction(SemanticsActions.SetProgress){it(1.33f)}
            q("settings-scroll").performScrollToNode(hasTestTag("dynamic-color")); press("dynamic-color"); press("dynamic-color")
            q("settings-scroll").performScrollToNode(hasTestTag("haptics"))
            press("haptics"); press("haptics")
            val scroll=q("settings-scroll")
            scroll.performScrollToNode(hasTestTag("time-morning")); press("time-morning"); press("cancel-time")
            scroll.performScrollToNode(hasTestTag("time-evening")); press("time-evening"); press("save-time")
            scroll.performScrollToNode(hasTestTag("toggle-morning")); shell("pm grant com.magdytawfik.sabahmasa android.permission.POST_NOTIFICATIONS"); press("toggle-morning"); press("toggle-morning")
            scroll.performScrollToNode(hasTestTag("toggle-evening")); press("toggle-evening"); press("toggle-evening")
            press("back"); press("morning"); seen("home-return"); press("home-return")
            q("home-scroll").performScrollToNode(hasTestTag("history")); press("history"); seen("history-calendar"); shot("09-history"); press("history-previous"); press("history-next"); press("history-back")
        } finally { shell("cmd connectivity airplane-mode disable") }
    }
}

