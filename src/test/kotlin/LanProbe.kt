import com.lifetracker.app.sync.*
import java.io.File
import java.net.InetAddress
import java.util.concurrent.CountDownLatch

/** Tries the link between a real or emulated phone and this PC. "pc" waits, "phone <address>" calls. */
fun main(a: Array<String>) {
    if (a[0] == "pc") { var key: ByteArray? = null; val done = CountDownLatch(1)
        LanHost("pc", { key }, LAN_PORT, InetAddress.getLoopbackAddress()) { w -> if (w.pairing) { println("PC shows ${w.digits}"); key = w.confirm() } else { val m = w.read(); println("PC got ${m.length} characters"); w.send(m.reversed()); done.countDown() } }.use { it.pairing = true; println("PC waits"); println(if (done.await(100, java.util.concurrent.TimeUnit.SECONDS).also { Thread.sleep(3000) }) "PC done" else "PC gave up") }
    } else { val key = Wire.call(a[1], LAN_PORT, "phone", null).use { println("Phone shows ${it.digits}"); it.confirm() }; Thread.sleep(200)
        val m = "0123456789".repeat(70_000); val t = System.nanoTime(); Wire.call(a[1], LAN_PORT, "phone", key).use { it.send(m); check(it.read() == m.reversed()) }; println("Phone sent and got back 700 KB in ${(System.nanoTime() - t) / 1_000_000} ms")
        println(runCatching { Wire.call(a[1], LAN_PORT, "phone", ByteArray(32)).use { it.send("x"); it.read() } }.fold({ "WRONG KEY WAS ACCEPTED" }, { "Wrong key refused: ${it.message}" })) }
}
