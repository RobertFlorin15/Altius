package io.github.robertflorin15.altius.gym

import io.github.robertflorin15.altius.core.data.MuscleGroup

/** A dot of the drawn body. [muscle] is null for the head, hands, knees and feet. */
data class BodyDot(val x: Float, val y: Float, val muscle: MuscleGroup?)

/**
 * A stylized body in dots, front and back, in a box of [WIDTH] by [HEIGHT].
 * Shapes are given for the left side; the right side is its mirror.
 */
object Body {
    const val WIDTH = 150f
    const val HEIGHT = 320f
    const val DOT_RADIUS = 1.9f
    private const val CELL = 5f

    private sealed interface Shape {
        fun contains(x: Float, y: Float): Boolean
    }

    private class Oval(val cx: Float, val cy: Float, val rx: Float, val ry: Float) : Shape {
        override fun contains(x: Float, y: Float): Boolean {
            val dx = (x - cx) / rx
            val dy = (y - cy) / ry
            return dx * dx + dy * dy <= 1f
        }
    }

    private class Polygon(val points: List<Pair<Float, Float>>) : Shape {
        /** Counts how many edges a ray to the right crosses. */
        override fun contains(x: Float, y: Float): Boolean {
            var inside = false
            var previous = points.last()
            for (point in points) {
                val (x1, y1) = previous
                val (x2, y2) = point
                if ((y1 > y) != (y2 > y) && x < x1 + (y - y1) / (y2 - y1) * (x2 - x1)) inside = !inside
                previous = point
            }
            return inside
        }
    }

    private class Part(val muscle: MuscleGroup?, val shape: Shape)

    private fun polygon(muscle: MuscleGroup?, vararg xy: Int) =
        Part(muscle, Polygon(xy.toList().chunked(2) { (x, y) -> x.toFloat() to y.toFloat() }))

    private fun oval(muscle: MuscleGroup?, cx: Int, cy: Int, rx: Int, ry: Int) =
        Part(muscle, Oval(cx.toFloat(), cy.toFloat(), rx.toFloat(), ry.toFloat()))

    private fun Part.mirrored(): Part = Part(
        muscle,
        when (shape) {
            is Oval -> Oval(WIDTH - shape.cx, shape.cy, shape.rx, shape.ry)
            is Polygon -> Polygon(shape.points.map { (x, y) -> WIDTH - x to y })
        },
    )

    private fun pair(part: Part) = listOf(part, part.mirrored())

    private val shared = listOf(oval(null, 75, 19, 13, 16), polygon(null, 69, 34, 81, 34, 82, 45, 68, 45)) +
        pair(oval(null, 29, 169, 6, 9)) + pair(oval(null, 63, 243, 7, 9)) + pair(oval(null, 62, 307, 8, 6))

    private val upperArm = intArrayOf(38, 74, 52, 76, 45, 111, 32, 109)
    private val forearm = intArrayOf(32, 114, 45, 116, 37, 161, 26, 159)

    private val frontParts = shared +
        pair(oval(MuscleGroup.SHOULDERS, 46, 62, 11, 13)) +
        pair(polygon(MuscleGroup.CHEST, 61, 49, 73, 51, 73, 81, 64, 86, 59, 80, 59, 64)) +
        pair(polygon(MuscleGroup.BICEPS, *upperArm)) +
        pair(polygon(MuscleGroup.FOREARMS, *forearm)) +
        polygon(MuscleGroup.ABS, 63, 90, 87, 90, 86, 138, 75, 151, 64, 138) +
        pair(polygon(MuscleGroup.ABS, 50, 82, 60, 91, 61, 137, 54, 143, 54, 112)) +
        polygon(null, 54, 146, 62, 144, 75, 156, 88, 144, 96, 146, 98, 161, 75, 164, 52, 161) +
        pair(polygon(MuscleGroup.QUADS, 52, 166, 73, 168, 71, 205, 69, 235, 57, 235, 51, 200)) +
        pair(polygon(MuscleGroup.CALVES, 56, 252, 71, 252, 71, 273, 67, 300, 58, 300, 54, 273))

    private val backParts = shared +
        polygon(MuscleGroup.BACK, 69, 40, 81, 40, 97, 52, 85, 62, 75, 93, 65, 62, 53, 52) +
        pair(oval(MuscleGroup.SHOULDERS, 45, 64, 11, 13)) +
        pair(polygon(MuscleGroup.BACK, 50, 78, 60, 74, 72, 101, 73, 125, 61, 127, 53, 100)) +
        polygon(MuscleGroup.LOWER_BACK, 61, 131, 89, 131, 93, 146, 57, 146) +
        pair(polygon(MuscleGroup.TRICEPS, *upperArm)) +
        pair(polygon(MuscleGroup.FOREARMS, *forearm)) +
        pair(oval(MuscleGroup.GLUTES, 63, 162, 12, 14)) +
        pair(polygon(MuscleGroup.HAMSTRINGS, 52, 180, 73, 180, 71, 206, 69, 235, 57, 235, 52, 206)) +
        pair(polygon(MuscleGroup.CALVES, 55, 251, 71, 251, 73, 270, 67, 300, 59, 300, 53, 270))

    /**
     * A dot wherever a grid point falls inside a part. The left half is computed and
     * mirrored, so both sides match; one column sits on the middle line.
     */
    private fun dots(parts: List<Part>): List<BodyDot> = buildList {
        var y = CELL / 2
        while (y < HEIGHT) {
            var x = (WIDTH / 2) % CELL
            while (x <= WIDTH / 2) {
                parts.firstOrNull { it.shape.contains(x, y) }?.let {
                    add(BodyDot(x, y, it.muscle))
                    if (x < WIDTH / 2) add(BodyDot(WIDTH - x, y, it.muscle))
                }
                x += CELL
            }
            y += CELL
        }
    }

    val front: List<BodyDot> = dots(frontParts)
    val back: List<BodyDot> = dots(backParts)
}
