import com.lifetracker.app.engine.*
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.*

/** The Moon, the Earth and Mars in pixels. */
class WorldsTest {
    @Test fun ballsAreRound() { val n = 96; val l = World.entries.map { world(it, n) } + listOf(world(World.MOON, n, .5f), world(World.MOON, n, .2f, false), world(World.EARTH, n, spin = 1.5f), world(World.MOON, 31), world(World.MARS, 24)); val im = BufferedImage(8 * 200, 200, BufferedImage.TYPE_INT_RGB); val g = im.createGraphics(); g.color = java.awt.Color(0x070B16); g.fillRect(0, 0, 1600, 200)
        l.forEachIndexed { i, a -> val m = Math.sqrt(a.size.toDouble()).toInt(); for (y in 0 until m) for (x in 0 until m) { val c = a[y * m + x]; if (c ushr 24 > 40) { g.color = java.awt.Color(c); g.fillRect(i * 200 + x * 2, y * 2, 2, 2) } }; val solid = a.count { it ushr 24 == 255 }; assertTrue(solid in (m * m * .68).toInt()..(m * m * .80).toInt(), "$i: $solid of ${m * m}"); assertTrue(a.filter { it != 0 }.toSet().size >= 5) }; val d = dock(true); for (i in d.indices) if (d[i] != 0) { g.color = java.awt.Color(d[i]); g.fillRect(1410 + i % DOCK_W * 4, 110 + i / DOCK_W * 4, 4, 4) }; ImageIO.write(im, "png", File("build/worlds.png").apply { parentFile.mkdirs() }) }
    /** The lit part follows the phase. */
    @Test fun phases() { val n = 80; val bright: (IntArray, Boolean) -> Int = { a, left -> a.indices.count { (it % n < n / 2) == left && a[it] ushr 24 == 255 && a[it] != 0xFF161830.toInt() && a[it] != 0xFF1C1F3C.toInt() } }; val w = world(World.MOON, n, .25f, true); assertTrue(bright(w, false) > 20 * bright(w, true) + 100); val e = world(World.MOON, n, .25f, false); assertTrue(bright(e, true) > 20 * bright(e, false) + 100); val a = (1..9).map { k -> val q = world(World.MOON, n, k / 10f); bright(q, true) + bright(q, false) }; assertEquals(a.sorted(), a) }
}
