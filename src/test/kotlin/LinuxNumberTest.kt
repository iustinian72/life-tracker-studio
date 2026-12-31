import com.lifetracker.studio.*
import kotlin.test.*

/** Windows and Linux carry the same number since 6.0, and the packages are named after it. */
class LinuxNumberTest { @Test fun linuxFollowsWindows() { assertEquals(VERSION, Host.LINUX); assertEquals("$VERSION for Linux", Host.version(onMac = false, onLinux = true)) } }
