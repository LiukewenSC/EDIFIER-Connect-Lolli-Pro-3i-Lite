package com.kewen.pureheadphone

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppShellUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun sixSectionsVisible_andForbiddenEntriesAbsent() {
        HeadphoneSection.entries.forEach { section ->
            composeRule.onNodeWithTag("nav_${section.name}").assertIsDisplayed()
        }
        listOf("社区", "商城", "登录", "注册", "漫翻译", "漫问漫答", "AI", "购物", "直播", "帖子", "论坛").forEach { forbidden ->
            composeRule.onAllNodesWithText(forbidden, substring = true).assertCountEquals(0)
        }
    }

    @Test
    fun clickingEachSectionShowsItsTitle() {
        HeadphoneSection.entries.forEach { section ->
            composeRule.onNodeWithTag("nav_${section.name}").performClick()
            composeRule.onNodeWithTag("section_title").assertTextEquals(section.title)
        }
    }
}
