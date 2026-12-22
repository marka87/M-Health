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
        for (title in listOf("Overview", "Health", "Sleep", "Activities", "Cycling",
            "Trends", "Insights", "Data Sources", "Settings")) {
            val menu = hasText("Menu", substring = true)
            if (compose.onAllNodes(menu).fetchSemanticsNodes().isNotEmpty()) {
                compose.onNode(menu).performClick()
            }
            compose.onNode(hasText(title) and hasClickAction()).performScrollTo().performClick()
            compose.onNode(hasText(title) and !hasClickAction()).assertIsDisplayed()
        }
        compose.waitUntil(5000) { compose.onAllNodesWithText("Dark").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Dark").performScrollTo().performClick()
        compose.waitUntil(5000) {
            compose.onAllNodes(isSelected() and hasText("Dark"))
                .fetchSemanticsNodes().isNotEmpty()
        }
    }
}
