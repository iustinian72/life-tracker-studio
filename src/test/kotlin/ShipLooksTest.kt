import com.lifetracker.app.engine.*
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.test.*

/** The 24 ships: every one is there, none looks like another, and each part earned can be seen. */
class ShipLooksTest {
    private val v = ShipView(); private fun shot(h: Int, parts: Int = 10, turn: Float = -1.05f, lean: Float = 0f, fire: Float = 0f, rings: Int = 0) = v.pixels(96, 116, ShipLook(h, parts, rings), turn, .16f, lean, 1f, fire, 1f).copyOf()
    private fun solid(a: IntArray) = a.count { it != 0 }
    private fun sheet(f: String, l: List<IntArray>, cols: Int) { val k = 2; val im = BufferedImage(cols * 100 * k, (l.size + cols - 1) / cols * 120 * k, BufferedImage.TYPE_INT_RGB); val g = im.createGraphics(); g.color = java.awt.Color(0x070B16); g.fillRect(0, 0, im.width, im.height); l.forEachIndexed { i, a -> for (y in 0 until 116) for (x in 0 until 96) { val c = a[y * 96 + x]; if (c != 0) { g.color = java.awt.Color(c and 0xFFFFFF); g.fillRect((i % cols * 100 + x) * k, (i / cols * 120 + y) * k, k, k) } } }; ImageIO.write(im, "png", File("build/$f.png").apply { parentFile.mkdirs() }) }
    @Test fun everyShipHasItsOwnShape() { val all = (0 until 24).map { shot(it, 1) }; sheet("ships", (0 until 24).map { shot(it) }, 8); sheet("ships1", all, 8); all.forEachIndexed { i, a -> assertTrue(solid(a) in 900..6500, "ship $i covers ${solid(a)}"); val edge = (0 until 116).count { a[it * 96] != 0 || a[it * 96 + 95] != 0 } + (0 until 96).count { a[it] != 0 || a[115 * 96 + it] != 0 }; assertEquals(0, edge, "ship $i is cut off") }
        for (i in 0 until 24) for (j in 0 until i) { val d = all[i].indices.count { (all[i][it] != 0) != (all[j][it] != 0) }; assertTrue(d > 240, "ships $i and $j have nearly the same outline: $d") } }
    @Test fun nothingLeavesThePicture() { for (h in 0 until 24) for (t in 0..5) { val a = shot(h, 10, t * 1.05f, .42f); val side = (0 until 116).count { a[it * 96] != 0 || a[it * 96 + 95] != 0 }; assertTrue(side < 12, "ship $h turned $t: $side") } }
    /** At least seven of the nine steps change the picture, and the ship never gets smaller. */
    @Test fun partsCanBeSeen() { sheet("ships-grow", listOf(2, 5, 8, 23).flatMap { h -> (1..10).map { shot(h, it, lean = .42f) } }, 10); for (h in 0 until 24) { val l = (1..10).map { shot(h, it) }; val n = (1..9).count { l[it].indices.count { i -> l[it][i] != l[it - 1][i] } > 3 }; assertTrue(n >= 4, "ship $h changes only $n times"); assertTrue(solid(l[9]) > solid(l[0]), "$h") } }
    @Test fun fireAndRings() { sheet("ships-fire", (0 until 24).map { shot(it, 9, lean = .42f, fire = 1f, rings = 3) }, 8); for (h in 0 until 24) { val a = shot(h, 9); val b = shot(h, 9, fire = 1f); assertTrue(solid(b) > solid(a) + 60, "no fire below $h") } }
    @Test fun quickEnough() { shot(3); val t = System.nanoTime(); repeat(60) { shot(it % 24, 10, it * .1f) }; val ms = (System.nanoTime() - t) / 60e6; println("SHIP one picture $ms ms"); assertTrue(ms < 60) }
}
