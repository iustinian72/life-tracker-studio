import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.*
import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import java.io.File
import kotlin.test.*

/** Icons and medals in the grain of the ships, at the sizes in which they appear. */
class PixelLookTest {
    @Test fun sheet() { val l = listOf(Icons.Rounded.Home, Icons.Rounded.RocketLaunch, Icons.Rounded.Settings, Icons.Rounded.Favorite, Icons.Rounded.Bedtime, Icons.Rounded.DirectionsRun, Icons.Rounded.ShoppingCart, Icons.Rounded.Savings, Icons.Rounded.MenuBook, Icons.Rounded.PhoneAndroid, Icons.Rounded.EmojiEvents, Icons.Rounded.CheckCircle, Icons.Rounded.CalendarMonth, Icons.Rounded.WaterDrop, Icons.Rounded.Restaurant, Icons.Rounded.Search)
        for ((n, d) in listOf("pc" to 1f, "pc150" to 1.5f, "phone" to 2.625f)) { val s = Stage((760 * d).toInt(), (420 * d).toInt()) { CompositionLocalProvider(LocalDensity provides Density(d)) { Themed(PRESETS[0]) { Column(Modifier.background(Color(0xFF07090D)).padding(12.dp), Arrangement.spacedBy(12.dp)) { for (z in listOf(16, 20, 24, 34, 44)) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { l.forEach { Icon(it, null, Modifier.size(z.dp), Color(0xFFF2F4F7)) } }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) { Rarity.entries.forEach { r -> FEATS.first { it.rarity == r }.let { Badge(it, true, 74.dp) } }; Badge(FEATS[3], false, 74.dp) } } } } }; s.render(0); val o = File("build/look").apply { mkdirs() }; File(o, "$n.png").writeBytes(s.render(500_000_000).encodeToData(org.jetbrains.skia.EncodedImageFormat.PNG)!!.bytes); s.close() } }
}
