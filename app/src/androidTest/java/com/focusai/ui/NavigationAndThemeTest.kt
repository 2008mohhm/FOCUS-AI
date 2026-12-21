package com.focusai.ui

import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.focusai.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationAndThemeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun allPrimaryDestinationsOpenAndThemeOptionsToggle() {
        composeRule.onNodeWithText("تغيير الكائن").assertExists()

        composeRule.onNodeWithTag("nav_activity").performClick()
        composeRule.onNodeWithText("استخدام التطبيقات").assertExists()

        composeRule.onNodeWithTag("nav_focus").performClick()
        composeRule.onNodeWithText("خطة تقليل الإدمان").assertExists()

        composeRule.onNodeWithTag("nav_tasks").performClick()
        composeRule.onNodeWithText("تنظيم يومك").assertExists()

        composeRule.onNodeWithTag("nav_assistant").performClick()
        composeRule.onNodeWithText("محرك محلي للقواعد والقوالب — لا إرسال خارج الجهاز").assertExists()

        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.onNodeWithText("تغيير الكائن").assertExists()
        composeRule.onNodeWithContentDescription("الإعدادات").performClick()

        composeRule.onNodeWithText("الوضع الداكن").assertExists()
        composeRule.onNodeWithTag("theme_toggle").performClick()
        composeRule.onNodeWithText("الوضع الفاتح").assertExists()

        composeRule.onNodeWithTag("reduce_motion_toggle").performClick()
        composeRule.onNodeWithText("تقليل الحركة").assertExists()
    }
}
