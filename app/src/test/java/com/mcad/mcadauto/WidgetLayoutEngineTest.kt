package com.mcad.mcadauto

import org.junit.Assert.*
import org.junit.Test

class WidgetLayoutEngineTest {
    private val minSize: (String) -> Pair<Float, Float> = { 0.12f to 0.16f }

    @Test fun `clamp keeps widgets inside margins`() {
        val b = WidgetLayout("a", -0.2f, 0.98f, 0.5f, 0.5f)
        WidgetLayoutEngine.clamp(b, 0.12f, 0.16f)
        assertTrue(b.x >= WidgetLayoutEngine.OUTER_MARGIN)
        assertTrue(b.y + b.h <= 1f - WidgetLayoutEngine.OUTER_MARGIN + 0.0001f)
    }

    @Test fun `overlaps detects intersecting boxes only`() {
        val a = WidgetLayout("a", 0.1f, 0.1f, 0.3f, 0.3f)
        val b = WidgetLayout("b", 0.2f, 0.2f, 0.2f, 0.2f)
        val c = WidgetLayout("c", 0.5f, 0.1f, 0.2f, 0.2f)
        assertTrue(WidgetLayoutEngine.overlaps(a, b))
        assertFalse(WidgetLayoutEngine.overlaps(a, c))
    }

    @Test fun `nearestFreePosition avoids collisions`() {
        val a = WidgetLayout("a", 0.02f, 0.02f, 0.4f, 0.4f)
        val b = WidgetLayout("b", 0.02f, 0.02f, 0.2f, 0.2f)
        val free = WidgetLayoutEngine.nearestFreePosition(b, listOf(a), 0.2f, 0.2f)
        assertNotNull(free)
        b.x = free!!.first; b.y = free.second
        assertFalse(WidgetLayoutEngine.collides(b, listOf(a)))
    }

    @Test fun `resizeSafe rejects overlap and restores size`() {
        val a = WidgetLayout("a", 0.02f, 0.02f, 0.2f, 0.2f)
        val b = WidgetLayout("b", 0.30f, 0.02f, 0.2f, 0.2f)
        assertFalse(WidgetLayoutEngine.resizeSafe(b, 0.6f, 0.2f, listOf(a), 0.12f, 0.16f))
        assertEquals(0.2f, b.w, 0.0001f)
        assertTrue(WidgetLayoutEngine.resizeSafe(b, 0.25f, 0.2f, listOf(a), 0.12f, 0.16f))
    }

    @Test fun `normalize removes overlaps from saved layout`() {
        val list = mutableListOf(
            WidgetLayout("a", 0.05f, 0.05f, 0.3f, 0.3f),
            WidgetLayout("b", 0.06f, 0.06f, 0.2f, 0.2f),
            WidgetLayout("c", 0.5f, 0.5f, 0.2f, 0.2f)
        )
        val out = WidgetLayoutEngine.normalize(list, minSize)
        for (i in out.indices) {
            assertFalse(WidgetLayoutEngine.collides(out[i], out))
        }
    }

    @Test fun `findFreeSpot places a new widget without overlap`() {
        val occupied = listOf(WidgetLayout("a", 0.012f, 0.012f, 0.45f, 0.45f))
        val added = WidgetLayoutEngine.findFreeSpot(
            WidgetLayout("new", 0.012f, 0.012f, 0.2f, 0.2f), occupied, 0.12f, 0.16f
        )
        assertNotNull(added)
        assertFalse(WidgetLayoutEngine.collides(added!!, occupied))
    }
}
