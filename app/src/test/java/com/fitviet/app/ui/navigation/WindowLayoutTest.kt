package com.fitviet.app.ui.navigation

import androidx.compose.ui.unit.Dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WindowLayoutTest {
    @Test
    fun phonePortraitKeepsTheBottomBarAndFullWidth() {
        listOf(360 to 640, 411 to 891, 599 to 960).forEach { (w, h) ->
            val layout = WindowLayout.from(w, h)
            assertEquals(WidthClass.Compact, layout.widthClass)
            assertEquals(NavStyle.BottomBar, layout.navStyle)
            assertEquals(Dp.Unspecified, layout.contentMaxWidth)
            assertFalse(layout.listDetail)
        }
    }

    @Test
    fun phoneLandscapeUsesTheRailButOnePane() {
        // A typical phone on its side: wide enough for a rail, too short for two panes.
        val layout = WindowLayout.from(widthDp = 891, heightDp = 411)
        assertEquals(WidthClass.Expanded, layout.widthClass)
        assertEquals(NavStyle.Rail, layout.navStyle)
        assertFalse(layout.listDetail)
        assertEquals(WindowLayout.ContentMaxWidth, layout.contentMaxWidth)
    }

    @Test
    fun foldableAndSmallTabletPortraitAreMedium() {
        val layout = WindowLayout.from(widthDp = 673, heightDp = 841)
        assertEquals(WidthClass.Medium, layout.widthClass)
        assertEquals(NavStyle.Rail, layout.navStyle)
        assertFalse(layout.listDetail)
        assertEquals(WindowLayout.ContentMaxWidth, layout.contentMaxWidth)
    }

    @Test
    fun tabletShowsRailCappedContentAndTwoPanes() {
        listOf(1280 to 800, 840 to 1200).forEach { (w, h) ->
            val layout = WindowLayout.from(w, h)
            assertEquals(WidthClass.Expanded, layout.widthClass)
            assertEquals(NavStyle.Rail, layout.navStyle)
            assertTrue(layout.listDetail)
            assertEquals(WindowLayout.ContentMaxWidth, layout.contentMaxWidth)
        }
    }

    @Test
    fun breakpointsAreMaterials() {
        assertEquals(WidthClass.Compact, WindowLayout.from(599, 800).widthClass)
        assertEquals(WidthClass.Medium, WindowLayout.from(600, 800).widthClass)
        assertEquals(WidthClass.Medium, WindowLayout.from(839, 800).widthClass)
        assertEquals(WidthClass.Expanded, WindowLayout.from(840, 800).widthClass)
    }

    @Test
    fun defaultIsAPhone() {
        assertEquals(NavStyle.BottomBar, WindowLayout.Phone.navStyle)
    }
}
