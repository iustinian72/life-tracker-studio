import com.lifetracker.studio.Outside;
import java.io.File;

/** Opens the app's own window for choosing a file and says what came back. Only for tools/linux/dialog.sh. */
class Dialog { public static void main(String[] a) { File f = Outside.INSTANCE.getFile().invoke("Choose a backup", Integer.parseInt(a[0]), a[1]); System.out.println("chosen: " + f); System.exit(0); } }
