package com.example.dailyhabittrackingapp.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.theme.TextStyles
import top.yukonga.miuix.kmp.theme.defaultTextStyles

private fun habitStyle(size: Int, lineHeight: Int, semiBold: Boolean = false) = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = if (semiBold) FontWeight.SemiBold else FontWeight.Normal,
    fontSize = size.sp,
    lineHeight = lineHeight.sp
)

/** 中文安全字重：仅 400 / 600，无 200/500/800，无斜体标题。 */
val DailyHabitTextStyles: TextStyles = defaultTextStyles(
    main = habitStyle(16, 24),
    paragraph = habitStyle(16, 24),
    body1 = habitStyle(16, 24),
    body2 = habitStyle(14, 20),
    button = habitStyle(15, 22, semiBold = true),
    footnote1 = habitStyle(13, 18),
    footnote2 = habitStyle(12, 16),
    headline1 = habitStyle(18, 26, semiBold = true),
    headline2 = habitStyle(16, 24, semiBold = true),
    subtitle = habitStyle(14, 20, semiBold = true),
    title1 = habitStyle(32, 38, semiBold = true),
    title2 = habitStyle(24, 30, semiBold = true),
    title3 = habitStyle(20, 26, semiBold = true),
    title4 = habitStyle(18, 24, semiBold = true)
)

/** 统计、百分比、连续天数数字使用等宽数字。 */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")
