package com.example.util

import java.util.Locale
import kotlin.math.ln
import kotlin.math.pow

object FormatUtils {

  fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB", "PB")
    val digitGroups = (ln(bytes.toDouble()) / ln(1024.0)).toInt().coerceIn(0, units.lastIndex)
    val value = bytes / 1024.0.pow(digitGroups.toDouble())
    return if (digitGroups >= 2) {
      String.format(Locale.US, "%.1f %s", value, units[digitGroups])
    } else {
      String.format(Locale.US, "%.0f %s", value, units[digitGroups])
    }
  }

  fun formatRate(bytesPerSec: Double): String {
    if (bytesPerSec <= 1.0) return "0 B/s"
    val units = arrayOf("B/s", "KB/s", "MB/s", "GB/s")
    val digitGroups = (ln(bytesPerSec) / ln(1024.0)).toInt().coerceIn(0, units.lastIndex)
    val value = bytesPerSec / 1024.0.pow(digitGroups.toDouble())
    return if (digitGroups >= 2) {
      String.format(Locale.US, "%.2f %s", value, units[digitGroups])
    } else {
      String.format(Locale.US, "%.1f %s", value, units[digitGroups])
    }
  }

  fun formatPercent(value: Float): String {
    return String.format(Locale.US, "%.1f%%", value.coerceIn(0f, 100f))
  }
}
