import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import java.util.concurrent.*
import kotlin.test.*

/** The window changes its size while the ship is being drawn: the old drawing still runs when the new one begins. */
class ShipRaceTest { @Test fun twoDrawingsAtOnce() { val pool = Executors.newFixedThreadPool(4); try { repeat(40) { n -> val v = ShipView(); val go = CountDownLatch(1); val l = (0 until 4).map { k -> pool.submit(Callable { go.await(); shipShot(v, ShipLook(3, 2 + (n + k) % 9), 24 + 8 * k, 48 + 8 * k, .3f * k, fine = k % 2 == 0) }) }; go.countDown(); l.forEachIndexed { k, f -> assertEquals(24 + 8 * k, f.get(60, TimeUnit.SECONDS).width) } } } finally { pool.shutdownNow() } } }
