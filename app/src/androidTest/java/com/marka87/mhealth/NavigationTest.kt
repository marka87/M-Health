package com.marka87.mhealth

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class NavigationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun allDestinationsOpen() {
        for (title in listOf("Übersicht", "Gesundheit", "Schlaf", "Aktivitäten", "Radfahren",
            "Trends", "Einblicke", "Datenquellen", "Einstellungen")) {
            val menu = hasText("Menü", substring = true)
            if (compose.onAllNodes(menu).fetchSemanticsNodes().isNotEmpty()) {
                compose.onNode(menu).performClick()
            }
            compose.onNode(hasText(title) and hasClickAction()).performScrollTo().performClick()
            compose.onNode(hasText(title) and !hasClickAction()).assertIsDisplayed()
        }
        compose.waitUntil(5000) { compose.onAllNodesWithText("Dunkel").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Dunkel").performScrollTo().performClick()
        compose.waitUntil(5000) {
            compose.onAllNodes(isSelected() and hasText("Dunkel"))
                .fetchSemanticsNodes().isNotEmpty()
        }
    }
}
