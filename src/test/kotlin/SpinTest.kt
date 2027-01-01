@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class)

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.unit.dp
import com.lifetracker.app.engine.ShipLook
import com.lifetracker.studio.*
import kotlin.math.abs
import kotlin.test.*

/** The ship used to stop dead when it was let go. */
class SpinTest {
    /** Drags the ship [px] pixels in 100 ms, waits [rest] ms with the button down and lets go. Says how far it turned after that, every half second for 10 seconds. */
    private fun flick(px: Float, rest: Int = 0, motion: Float = 1f): List<Float> { val turn = Animatable(-1.05f); val s = Stage(400, 400) { Themed(PRESETS[0].copy(motion = motion)) { TurnShip(ShipLook(2, 6), Modifier.size(400.dp), turn = turn) } }
        try { var t = 0L; fun draw(ms: Int) { repeat(ms / 20) { t += 20; s.render(t * 1_000_000) } }; draw(3000); fun hand(x: Float, e: PointerEventType, down: Boolean) = s.scene.sendPointerEvent(e, Offset(x, 200f), Offset.Zero, t, buttons = PointerButtons(isPrimaryPressed = down), button = if (e == PointerEventType.Move) null else PointerButton.Primary)
            hand(100f, PointerEventType.Move, false); hand(100f, PointerEventType.Press, true); for (i in 1..5) { draw(20); hand(100f + px * i / 5, PointerEventType.Move, true) }; if (rest > 0) draw(rest); hand(100f + px, PointerEventType.Release, false); s.render(t * 1_000_000); val from = turn.value; assertEquals(px / 170f - 1.05f, from, .1f, "it follows the hand"); return List(20) { draw(500); turn.value - from } } finally { s.close() } }
    @Test fun itKeepsTurningAndSlowsDownSoftly() { val l = flick(120f); val steps = l.zipWithNext { a, b -> b - a }; assertTrue(l[0] > .5f, "it goes on: $l"); assertTrue(l[2] > l[1] && l[1] > l[0], "not for a moment only: $l"); assertTrue(steps.zipWithNext().all { (a, b) -> b <= a + .001f }, "slower and slower: $l"); assertEquals(0f, steps.last(), .001f, "and it comes to rest: $l") }
    @Test fun aHarderFlickTurnsLonger() = assertTrue(flick(200f).last() > flick(60f).last() * 1.5f)
    @Test fun toTheLeftToo() = assertTrue(flick(-90f).last() < -.5f)
    @Test fun whoWaitsBeforeLettingGoPutsItDown() = assertTrue(abs(flick(120f, rest = 400).last()) < .05f)
    @Test fun withLessMotionItStays() = assertEquals(0f, flick(120f, motion = 0f).last(), .001f)
}
