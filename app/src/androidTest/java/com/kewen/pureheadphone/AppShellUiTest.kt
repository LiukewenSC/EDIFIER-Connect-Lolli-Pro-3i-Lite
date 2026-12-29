package com.kewen.pureheadphone

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppShellUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    /** 冷启动会自动尝试连接：等待入口落定到落地页（权限/未连接/连接中/失败）或就绪控制台。 */
    private fun awaitEntrySettled(): Boolean {
        composeRule.waitUntil(timeoutMillis = 20_000) {
            composeRule.onAllNodesWithTag("landing_root").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithTag("console_root").fetchSemanticsNodes().isNotEmpty()
        }
        return composeRule.onAllNodesWithTag("landing_root").fetchSemanticsNodes().isNotEmpty()
    }

    private fun landingStatusText(): String =
        composeRule.onNodeWithTag("landing_status")
            .fetchSemanticsNode().config[SemanticsProperties.Text]
            .joinToString("") { it.text }

    private val forbidden = listOf("社区", "商城", "登录", "注册", "漫翻译", "漫问漫答", "AI", "购物", "直播", "帖子", "论坛")

    @Test
    fun entryShowsLandingFallbackOrReadyConsole_andForbiddenEntriesAbsent() {
        val landingShown = awaitEntrySettled()
        if (landingShown) {
            composeRule.onNodeWithTag("landing_primary").assertIsDisplayed()
            composeRule.onNodeWithTag("landing_status").assertIsDisplayed()
            composeRule.onNodeWithText("Lolli Pro 3i").assertIsDisplayed()
            val allowed = setOf("未连接", "需要附近设备权限", "正在连接", "正在校验设备", "连接失败", "连接已断开")
            val status = landingStatusText()
            assertTrue("unexpected landing status: $status", status in allowed)
        } else {
            composeRule.onNodeWithTag("console_root").assertExists()
            composeRule.onNodeWithTag("console_tab_control").assertExists()
            composeRule.onNodeWithTag("console_tab_touch").assertExists()
        }
        forbidden.forEach { word ->
            composeRule.onAllNodesWithText(word, substring = true).assertCountEquals(0)
        }
    }

    @Test
    fun entryShowsGuidanceOrConsole_andOldSixTabsGone() {
        val landingShown = awaitEntrySettled()
        if (landingShown) {
            composeRule.onNodeWithText("连接前请确认").assertIsDisplayed()
            composeRule.onNodeWithText("已在系统蓝牙中配对并连接 Lolli Pro 3i").assertIsDisplayed()
            composeRule.onNodeWithText("EDIFIER Lite · 离线可用").assertIsDisplayed()
            // 落地页不出现旧 6 个调试 tab，也不出现就绪态双 Tab（控制 / 触控）
            listOf("连接/状态", "降噪", "音效", "解码", "双设备", "触控", "控制").forEach { tabText ->
                composeRule.onAllNodesWithText(tabText).assertCountEquals(0)
            }
        } else {
            composeRule.onNodeWithTag("console_status_pill").assertExists()
            composeRule.onNodeWithTag("console_tab_control").assertExists()
            composeRule.onNodeWithTag("console_tab_touch").assertExists()
            // 就绪态底部只有「控制」「触控」，不存在旧调试 tab
            listOf("连接/状态", "双设备").forEach { oldTab ->
                composeRule.onAllNodesWithText(oldTab, substring = true).assertCountEquals(0)
            }
        }
    }
}
