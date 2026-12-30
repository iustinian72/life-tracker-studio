import com.lifetracker.app.engine.Snd;
import com.lifetracker.app.sync.*;
import com.lifetracker.studio.*;
import java.util.List;
import java.util.concurrent.*;
import kotlin.Unit;

/** Only for the tests in tools/linux: "web <address>" opens a page the way the app does; "sound" plays one; "start <program>" makes it start with the computer; "pc" and "phone" find and pair each other over a real network. */
class Probe { public static void main(String[] a) throws Exception {
    if (a[0].equals("web")) { Outside.INSTANCE.getWeb().invoke(a[1]); Thread.sleep(2000); }
    else if (a[0].equals("sound")) { Sound.INSTANCE.of(Snd.DONE, 0); Thread.sleep(3500); System.exit(0); }
    else if (a[0].equals("start")) { System.out.println("written: " + Linux.INSTANCE.start(true, new java.io.File(System.getProperty("user.home")), a[1], System::getenv)); System.exit(0); }
    else if (a[0].equals("pc")) { byte[][] key = new byte[1][]; CountDownLatch done = new CountDownLatch(1);
        LanHost h = new LanHost("pc", x -> key[0], LanKt.LAN_PORT, null, w -> { if (w.getPairing()) { System.out.println("computer shows " + w.getDigits()); key[0] = w.confirm(120000); } else { String m = w.read(20000); w.send(new StringBuilder(m).reverse().toString()); done.countDown(); } return Unit.INSTANCE; });
        h.setPairing(true); System.out.println("computer waits"); System.out.println(done.await(60, TimeUnit.SECONDS) ? "computer done" : "computer gave up"); Thread.sleep(1500); System.exit(0); }
    else { var pc = LanKt.findHost(null, 15000, LanKt.LAN_PORT, List.of()); if (pc == null) { System.out.println("FAIL  the phone finds no computer"); System.exit(1); } System.out.println("ok  the phone finds the computer at " + pc.getFirst());
        byte[] key; try (Wire w = Wire.Companion.call(pc.getFirst(), pc.getSecond(), "phone", null, 4000)) { System.out.println("phone shows " + w.getDigits()); key = w.confirm(120000); } Thread.sleep(300);
        String m = "0123456789".repeat(70000); try (Wire w = Wire.Companion.call(pc.getFirst(), pc.getSecond(), "phone", key, 4000)) { w.send(m); if (!w.read(20000).equals(new StringBuilder(m).reverse().toString())) throw new IllegalStateException("changed on the way"); }
        System.out.println("ok  700 KB there and back, encrypted"); System.exit(0); } } }
