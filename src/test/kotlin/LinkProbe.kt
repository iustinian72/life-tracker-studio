import com.lifetracker.app.engine.*
import com.lifetracker.studio.*
import kotlinx.coroutines.*
import java.io.File
import java.net.InetAddress

/** The desktop's real listener without a window, saying yes to the first phone. For trying the phone app: LinkProbe <folder> <seconds> */
object LinkProbe { @JvmStatic fun main(a: Array<String>) = runBlocking { val scope = CoroutineScope(Dispatchers.Default.limitedParallelism(1) + SupervisorJob()); val st = withContext(scope.coroutineContext) { Store(File(a[0]), scope) }; val l = PhoneLink(st, scope, at = InetAddress.getLoopbackAddress()); if (l.phone == null) l.add(); println("waiting"); var last = ""; val end = System.currentTimeMillis() + a[1].toLong() * 1000; var said = false
        while (System.currentTimeMillis() < end) { delay(200); l.digits?.let { if (!said) { said = true; println("PC shows $it"); delay(6000); l.say(true) } }; val t = st.today; val x = "days ${st.data.days.size}, money ${st.data.txs.size}, habits ${st.data.habitSlots(t).size}, name '${st.data.name}', phone ${l.phone?.name}, synced ${l.phone?.last ?: 0 > 0}, trouble ${l.trouble}"; if (x != last) { last = x; println(x) }; if (File(a[0], "edit").delete()) { st.edit { it.copy(prefs = it.prefs + ("name" to "Studio")) }; println("edited here") } }; l.close(); println("done"); System.exit(0) } }
