package com.kewen.pureheadphone

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppShellUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun landingVisible_andForbiddenEntriesAbsent() {
        composeRule.onNodeWithTag("landing_root").assertExists()
        composeRule.onNodeWithTag("landing_primary").assertIsDisplayed()
        composeRule.onNodeWithTag("landing_status").assertIsDisplayed()
        composeRule.onNodeWithText("Lolli Pro 3i").assertIsDisplayed()
        listOf("社区", "商城", "登录", "注册", "漫翻译", "漫问漫答", "AI", "购物", "直播", "帖子", "论坛").forEach { forbidden ->
            composeRule.onAllNodesWithText(forbidden, substring = true).assertCountEquals(0)
        }
    }

    @Test
    fun landingShowsGuidance_andOldBottomTabsGone() {
        composeRule.onNodeWithText("连接前请确认").assertIsDisplayed()
        composeRule.onNodeWithText("已在系统蓝牙中配对并连接 Lolli Pro 3i").assertIsDisplayed()
        composeRule.onNodeWithText("EDIFIER Lite · 离线可用").assertIsDisplayed()
        // 落地页不出现旧 6 个调试 tab，也不出现就绪态双 Tab（控制 / 触控）
        listOf("连接/状态", "降噪", "音效", "解码", "双设备", "触控", "控制").forEach { tabText ->
            composeRule.onAllNodesWithText(tabText).assertCountEquals(0)
        }
    }
}
