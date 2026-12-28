package com.kewen.pureheadphone

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SYNCED_AT_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

/** 将同步时间戳格式化为 HH:mm（24 小时制，默认系统时区；分钟向下取整）。 */
fun formatSyncedAt(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
    SYNCED_AT_FORMATTER.format(Instant.ofEpochMilli(epochMillis).atZone(zoneId))
