package com.kewen.pureheadphone.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ConsoleBackPolicyTest {
    @Test
    fun sheetOpen_takesPriorityOverSettingsAndTab() {
        assertEquals(
            ConsoleBackAction.CloseSheet,
            resolveConsoleBack(sheetOpen = true, settingsOpen = true, activeTab = ConsoleTab.Touch),
        )
        assertEquals(
            ConsoleBackAction.CloseSheet,
            resolveConsoleBack(sheetOpen = true, settingsOpen = false, activeTab = ConsoleTab.Control),
        )
    }

    @Test
    fun settingsOpen_takesPriorityOverTouchTab() {
        assertEquals(
            ConsoleBackAction.CloseSettings,
            resolveConsoleBack(sheetOpen = false, settingsOpen = true, activeTab = ConsoleTab.Touch),
        )
        assertEquals(
            ConsoleBackAction.CloseSettings,
            resolveConsoleBack(sheetOpen = false, settingsOpen = true, activeTab = ConsoleTab.Control),
        )
    }

    @Test
    fun touchTab_backGoesToControl() {
        assertEquals(
            ConsoleBackAction.GoToControl,
            resolveConsoleBack(sheetOpen = false, settingsOpen = false, activeTab = ConsoleTab.Touch),
        )
    }

    @Test
    fun controlTabWithoutOverlays_asksToConfirmExit() {
        assertEquals(
            ConsoleBackAction.ConfirmExit,
            resolveConsoleBack(sheetOpen = false, settingsOpen = false, activeTab = ConsoleTab.Control),
        )
    }

    @Test
    fun landingRootWithoutOverlays_alsoAsksToConfirmExit() {
        // 落地页没有 Tab 概念，ConsoleApp 以 activeTab = Control 调用同一解析函数
        assertEquals(
            ConsoleBackAction.ConfirmExit,
            resolveConsoleBack(sheetOpen = false, settingsOpen = false, activeTab = ConsoleTab.Control),
        )
    }

    @Test
    fun exitConfirmNeverPreemptsInnerLayers() {
        val actions = listOf(
            resolveConsoleBack(sheetOpen = true, settingsOpen = false, activeTab = ConsoleTab.Control),
            resolveConsoleBack(sheetOpen = false, settingsOpen = true, activeTab = ConsoleTab.Control),
            resolveConsoleBack(sheetOpen = false, settingsOpen = false, activeTab = ConsoleTab.Touch),
        )
        assertEquals(
            listOf(ConsoleBackAction.CloseSheet, ConsoleBackAction.CloseSettings, ConsoleBackAction.GoToControl),
            actions,
        )
    }
}
