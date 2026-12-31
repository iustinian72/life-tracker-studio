import com.lifetracker.app.engine.*
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.*

/** Every ship and every world as a small picture without a background, for the websites and for GitHub: gradle test -Ponly=ArtTest */
class ArtTest {
    private fun keep(name: String, a: IntArray, w: Int) { val h = a.size / w; val im = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB); im.setRGB(0, 0, w, h, a, 0, w); ImageIO.write(im, "png", File("build/art/$name.png").apply { parentFile.mkdirs() }) }
    @Test fun pictures() { val v = ShipView(); for (h in 0 until 24) { keep("ship-$h", v.pixels(150, 150, ShipLook(h, 10, 3), -1.05f, .10f, .0f, .95f, 0f, 0f), 150); keep("plain-$h", v.pixels(150, 150, ShipLook(h, 4, 0), -1.05f, .10f, .0f, .95f, 0f, 0f), 150); keep("fly-$h", v.pixels(150, 150, ShipLook(h, 10, 3), -1.05f, .10f, -.42f, .80f, 1f, .3f), 150) }
        keep("big", v.pixels(210, 210, ShipLook(12, 10, 0), -1.05f, .10f, -.42f, .82f, 1f, .3f), 210)
        for (w in World.entries) { keep(w.name.lowercase(), world(w, 180), 180) }; keep("earth-low", world(World.EARTH, 460, spin = 1.5f), 460); keep("station", dock(true), DOCK_W); assertTrue(File("build/art").listFiles()!!.size > 50) }
    /** For the website: one ship from 36 sides, and all hulls on one sheet, small. The page enlarges them without smoothing. */
    @Test fun website() { val v = ShipView()
        fun sheet(name: String, cols: Int, w: Int, h: Int, n: Int, f: (Int) -> IntArray) { val im = BufferedImage(cols * w, (n + cols - 1) / cols * h, BufferedImage.TYPE_INT_ARGB); for (i in 0 until n) im.setRGB(i % cols * w, i / cols * h, w, h, f(i), 0, w); ImageIO.write(im, "png", File("build/art/$name.png").apply { parentFile.mkdirs() }) }
        sheet("web-turn", 6, 130, 150, 36) { v.pixels(130, 150, ShipLook(2, 10, 3), -1.05f + it * (Math.PI / 18).toFloat(), .16f, 0f, .94f, 0f, 0f) }; sheet("web-parade", 16, 100, 116, 384) { v.pixels(100, 116, ShipLook(it / 16, 10, if (it / 16 > 11) 3 else 0), -1.05f + it % 16 * (Math.PI / 8).toFloat(), .13f, 0f, .96f, 0f, 0f) }; sheet("web-hulls", 12, 100, 116, 24) { v.pixels(100, 116, ShipLook(it, 10, 0), -1.05f, .12f, 0f, .96f, 0f, 0f) }
        sheet("web-hero", 6, 170, 210, 6) { v.pixels(170, 210, ShipLook(12, 10, 0), -1.05f, .10f, -.38f, .74f, 1f, it / 14f) }; keep("web-moon", world(World.MOON, 164), 164); keep("web-mars", world(World.MARS, 112), 112); keep("web-earth", world(World.EARTH, 480, spin = 1.5f), 480) }
}
