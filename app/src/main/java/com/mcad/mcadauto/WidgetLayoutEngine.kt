package com.mcad.mcadauto

/** Coordenadas normalizadas (0..1) de un widget; se comparten con la lógica pura de colocación y con los tests. */
data class WidgetLayout(val id: String, var x: Float, var y: Float, var w: Float, var h: Float)

/** Reglas de colocación sin dependencias de Android: testeables en JVM. */
object WidgetLayoutEngine {
    const val OUTER_MARGIN = 0.012f
    const val SNAP_STEP = 0.005f
    const val EPSILON = 0.001f
    const val SEARCH_STEP = 0.01f
    const val SEARCH_MAX_RADIUS = 0.8f

    fun snap(value: Float, step: Float = SNAP_STEP): Float =
        (Math.round(value / step) * step).coerceIn(0f, 1f)

    fun clamp(
        box: WidgetLayout,
        minW: Float,
        minH: Float,
        margin: Float = OUTER_MARGIN
    ) {
        box.w = box.w.coerceIn(minW, (1f - margin * 2f).coerceAtLeast(minW))
        box.h = box.h.coerceIn(minH, (1f - margin * 2f).coerceAtLeast(minH))
        box.x = box.x.coerceIn(margin, (1f - margin - box.w).coerceAtLeast(margin))
        box.y = box.y.coerceIn(margin, (1f - margin - box.h).coerceAtLeast(margin))
    }

    fun overlaps(a: WidgetLayout, b: WidgetLayout): Boolean =
        a.x < b.x + b.w - EPSILON && a.x + a.w > b.x + EPSILON &&
            a.y < b.y + b.h - EPSILON && a.y + a.h > b.y + EPSILON

    fun collides(candidate: WidgetLayout, others: List<WidgetLayout>): Boolean =
        others.any { it.id != candidate.id && overlaps(candidate, it) }

    /** Devuelve la posición libre más cercana a la solicitada, o null si no cabe ninguna. */
    fun nearestFreePosition(
        candidate: WidgetLayout,
        others: List<WidgetLayout>,
        minW: Float,
        minH: Float,
        margin: Float = OUTER_MARGIN
    ): Pair<Float, Float>? {
        val probe = candidate.copy()
        clamp(probe, minW, minH, margin)
        probe.x = snap(probe.x); probe.y = snap(probe.y)
        clamp(probe, minW, minH, margin)
        if (!collides(probe, others)) return probe.x to probe.y

        var radius = SEARCH_STEP
        while (radius <= SEARCH_MAX_RADIUS) {
            var k = -radius
            while (k <= radius) {
                val attempts = listOf(
                    probe.x + k to probe.y - radius,
                    probe.x + k to probe.y + radius,
                    probe.x - radius to probe.y + k,
                    probe.x + radius to probe.y + k
                )
                for ((ax, ay) in attempts) {
                    val t = probe.copy(x = ax, y = ay)
                    clamp(t, minW, minH, margin)
                    if (!collides(t, others)) return t.x to t.y
                }
                k += SEARCH_STEP
            }
            radius += SEARCH_STEP
        }
        return null
    }

    /** Reubica un widget en la posición libre más cercana; si no hay hueco lo deja donde estaba. */
    fun resolvePosition(
        moving: WidgetLayout,
        others: List<WidgetLayout>,
        minW: Float,
        minH: Float,
        margin: Float = OUTER_MARGIN
    ): Boolean {
        val original = moving.copy()
        clamp(moving, minW, minH, margin)
        val free = nearestFreePosition(moving, others, minW, minH, margin)
        if (free == null) {
            moving.x = original.x; moving.y = original.y
            return false
        }
        moving.x = free.first
        moving.y = free.second
        return true
    }

    /** Busca la primera posición libre en rejilla para añadir un widget nuevo. */
    fun findFreeSpot(
        candidate: WidgetLayout,
        others: List<WidgetLayout>,
        minW: Float,
        minH: Float,
        margin: Float = OUTER_MARGIN
    ): WidgetLayout? {
        clamp(candidate, minW, minH, margin)
        var y = margin
        while (y <= 1f - margin - candidate.h + EPSILON) {
            var x = margin
            while (x <= 1f - margin - candidate.w + EPSILON) {
                val t = candidate.copy(x = snap(x), y = snap(y))
                clamp(t, minW, minH, margin)
                if (!collides(t, others)) return t
                x += 0.02f
            }
            y += 0.02f
        }
        return null
    }

    /** Aplica un cambio de tamaño solo si no invade a otros widgets ni los bordes. */
    fun resizeSafe(
        box: WidgetLayout,
        newW: Float,
        newH: Float,
        others: List<WidgetLayout>,
        minW: Float,
        minH: Float,
        margin: Float = OUTER_MARGIN
    ): Boolean {
        val previous = box.copy()
        box.w = newW
        box.h = newH
        clamp(box, minW, minH, margin)
        if (collides(box, others)) {
            box.w = previous.w; box.h = previous.h
            return false
        }
        return true
    }

    /** Normaliza una lista cargada de preferences: recorta a bordes y resuelve solapes. */
    fun normalize(items: List<WidgetLayout>, minSize: (String) -> Pair<Float, Float>): MutableList<WidgetLayout> {
        val result = items.map { it.copy() }.toMutableList()
        result.forEach { box ->
            val (mw, mh) = minSize(box.id)
            clamp(box, mw, mh)
        }
        // Los widgets grandes se quedan donde están; los pequeños se reubican si se pisan.
        val order = result.sortedByDescending { it.w * it.h }.map { it.id }
        for (id in order) {
            val box = result.firstOrNull { it.id == id } ?: continue
            val (mw, mh) = minSize(box.id)
            if (collides(box, result)) resolvePosition(box, result, mw, mh)
        }
        result.forEach { box -> val (mw, mh) = minSize(box.id); clamp(box, mw, mh) }
        return result
    }
}
