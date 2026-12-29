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
    fun controlTabWithoutOverlays_handsBackToSystem() {
        assertEquals(
            ConsoleBackAction.System,
            resolveConsoleBack(sheetOpen = false, settingsOpen = false, activeTab = ConsoleTab.Control),
        )
    }
}
