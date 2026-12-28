package com.kewen.pureheadphone.transport

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice

/** 任务 4.1：目标耳机识别规则（只认已配对的 Lolli Pro 3i）。 */
object TargetDeviceFinder {
    private const val TARGET_MARKER = "lolli pro 3i"

    fun isTargetName(name: String?): Boolean =
        name?.trim()?.lowercase()?.contains(TARGET_MARKER) == true

    @SuppressLint("MissingPermission")
    fun findPairedTarget(adapter: BluetoothAdapter?): BluetoothDevice? {
        if (adapter == null || !adapter.isEnabled) return null
        return try {
            adapter.bondedDevices?.firstOrNull { isTargetName(it.name) }
        } catch (e: SecurityException) {
            null
        }
    }
}
