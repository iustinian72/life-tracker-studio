package com.lifetracker.studio.bus

import com.lifetracker.studio.Host
import com.lifetracker.studio.Linux
import org.freedesktop.dbus.*
import org.freedesktop.dbus.annotations.*
import org.freedesktop.dbus.connections.impl.*
import org.freedesktop.dbus.interfaces.*
import org.freedesktop.dbus.messages.DBusSignal
import org.freedesktop.dbus.types.*

/** D-Bus, over which the programs of a Linux desktop talk to each other. The icon by the clock lives there, and nothing of it is loaded on other systems. */
object Bus { private var line: DBusConnection? = null
    @Synchronized fun line(): DBusConnection? { line?.let { if (it.isConnected) return it }; line = if (!Host.linux) null else runCatching { DBusConnectionBuilder.forSessionBus().withShared(false).build() }.getOrNull(); return line }
    /** Seconds without mouse or keyboard, from GNOME. */
    fun idle(): Long? = runCatching { line()?.getRemoteObject("org.gnome.Mutter.IdleMonitor", "/org/gnome/Mutter/IdleMonitor/Core", IdleMonitor::class.java)?.GetIdletime()?.toLong()?.div(1000) }.getOrNull()
    /** Who shows the icons at the moment, or null. A new panel is a new somebody. */
    fun panel(): String? = runCatching { line()?.getRemoteObject("org.freedesktop.DBus", "/org/freedesktop/DBus", org.freedesktop.dbus.interfaces.DBus::class.java)?.GetNameOwner(WATCHER) }.getOrNull()
    const val WATCHER = "org.kde.StatusNotifierWatcher" }

@DBusInterfaceName("org.gnome.Mutter.IdleMonitor") interface IdleMonitor : DBusInterface { fun GetIdletime(): UInt64 }
@DBusInterfaceName(Bus.WATCHER) interface Watcher : DBusInterface { fun RegisterStatusNotifierItem(service: String) }

/** One size of the picture: width, height, and the points with the see-through part first. */
class Pix(@field:Position(0) val w: Int, @field:Position(1) val h: Int, @field:Position(2) val d: ByteArray) : Struct()
class Tip(@field:Position(0) val icon: String, @field:Position(1) val pix: List<Pix>, @field:Position(2) val title: String, @field:Position(3) val text: String) : Struct()
@DBusInterfaceName("org.kde.StatusNotifierItem") interface Item : DBusInterface {
    fun Activate(x: Int, y: Int); fun SecondaryActivate(x: Int, y: Int); fun ContextMenu(x: Int, y: Int); fun Scroll(delta: Int, way: String)
    class NewToolTip(path: String) : DBusSignal(path) }

/** A line of the icon's menu, as the desktop draws it. */
class Node(@field:Position(0) val id: Int, @field:Position(1) val props: Map<String, Variant<*>>, @field:Position(2) val under: List<Variant<*>>) : Struct()
/** Two answers to one question. The library only takes them with their kinds left open. */
class Two<A, B>(@field:Position(0) val a: A, @field:Position(1) val b: B) : Tuple()
class Props(@field:Position(0) val id: Int, @field:Position(1) val props: Map<String, Variant<*>>) : Struct()
@DBusInterfaceName("com.canonical.dbusmenu") interface Menu : DBusInterface {
    fun GetLayout(parent: Int, depth: Int, names: List<String>): Two<UInt32, Node>; fun GetGroupProperties(ids: List<Int>, names: List<String>): List<Props>; fun GetProperty(id: Int, name: String): Variant<*>
    fun Event(id: Int, what: String, data: Variant<*>, time: UInt32); fun AboutToShow(id: Int): Boolean }

/** The icon by the clock. [words] is asked every time the menu opens, so it follows the language. An empty text is a line between two groups. */
class Tray(private val picture: java.awt.Image, private val words: () -> List<Pair<String, () -> Unit>>, private val click: (right: Boolean, at: java.awt.Point?) -> Unit) { private var shown: String? = null; private var name: String? = null; private var tip = "Life Tracker"; private val pix by lazy { listOf(22, 24, 32, 48, 64).map(::pix) }
    /** Whether there is a place for the icon and it is in it. */ val on get() = shown != null
    private fun pix(s: Int): Pix { val i = java.awt.image.BufferedImage(s, s, java.awt.image.BufferedImage.TYPE_INT_ARGB); i.createGraphics().run { setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC); drawImage(picture.getScaledInstance(s, s, java.awt.Image.SCALE_SMOOTH).let { javax.swing.ImageIcon(it).image }, 0, 0, null); dispose() }
        val b = java.nio.ByteBuffer.allocate(s * s * 4); i.getRGB(0, 0, s, s, null, 0, s).forEach { b.putInt(it) }; return Pix(s, s, b.array()) }
    private fun later(f: () -> Unit) = java.awt.EventQueue.invokeLater(f)
    private inner class It : Item, Properties { override fun getObjectPath() = "/StatusNotifierItem"
        override fun Activate(x: Int, y: Int) = later { click(false, java.awt.Point(x, y)) }; override fun SecondaryActivate(x: Int, y: Int) = Activate(x, y); override fun ContextMenu(x: Int, y: Int) = later { click(true, java.awt.Point(x, y)) }; override fun Scroll(delta: Int, way: String) {}
        private fun all(): Map<String, Variant<*>> = mapOf("Category" to Variant("ApplicationStatus"), "Id" to Variant(Linux.ID), "Title" to Variant("Life Tracker"), "Status" to Variant("Active"), "WindowId" to Variant(UInt32(0)), "IconName" to Variant(""), "IconThemePath" to Variant(""), "AttentionIconName" to Variant(""), "OverlayIconName" to Variant(""), "IconPixmap" to Variant(pix, "a(iiay)"), "ItemIsMenu" to Variant(false), "Menu" to Variant(DBusPath("/MenuBar")), "ToolTip" to Variant(Tip("", emptyList(), "Life Tracker", tip), "(sa(iiay)ss)"))
        @Suppress("UNCHECKED_CAST") override fun <A> Get(i: String, p: String): A = all()[p] as A
        override fun <A> Set(i: String, p: String, v: A) {}
        override fun GetAll(i: String): Map<String, Variant<*>> = if (i == "org.kde.StatusNotifierItem") all() else emptyMap() }
    private inner class List1 : Menu, Properties { override fun getObjectPath() = "/MenuBar"
        private fun props(id: Int): Map<String, Variant<*>> { if (id == 0) return mapOf("children-display" to Variant("submenu")); val t = words().getOrNull(id - 1)?.first ?: return emptyMap(); return if (t.isEmpty()) mapOf("type" to Variant("separator")) else mapOf("label" to Variant(t.replace("_", "__")), "enabled" to Variant(true), "visible" to Variant(true)) }
        override fun GetLayout(parent: Int, depth: Int, names: List<String>) = Two(UInt32(1), Node(parent, props(parent), if (parent != 0 || depth == 0) emptyList() else words().indices.map { Variant(Node(it + 1, props(it + 1), emptyList()), "(ia{sv}av)") }))
        override fun GetGroupProperties(ids: List<Int>, names: List<String>) = (ids.ifEmpty { (0..words().size).toList() }).map { Props(it, props(it)) }
        override fun GetProperty(id: Int, name: String): Variant<*> = props(id)[name] ?: Variant("")
        override fun Event(id: Int, what: String, data: Variant<*>, time: UInt32) { if (what == "clicked") words().getOrNull(id - 1)?.let { later(it.second) } }
        override fun AboutToShow(id: Int) = true
        private fun all(): Map<String, Variant<*>> = mapOf("Version" to Variant(UInt32(3)), "Status" to Variant("normal"), "TextDirection" to Variant("ltr"), "IconThemePath" to Variant(emptyList<String>(), "as"))
        @Suppress("UNCHECKED_CAST") override fun <A> Get(i: String, p: String): A = all()[p] as A
        override fun <A> Set(i: String, p: String, v: A) {}
        override fun GetAll(i: String): Map<String, Variant<*>> = if (i == "com.canonical.dbusmenu") all() else emptyMap() }
    /** Puts the icon there. Asked again every few seconds, because a panel can start later than the app, or start anew. */
    @Synchronized fun show(): Boolean { val who = Bus.panel(); if (who == shown) return who != null; shown = null; if (who == null) return false
        runCatching { val l = Bus.line()!!; if (name == null) { l.exportObject("/StatusNotifierItem", It()); l.exportObject("/MenuBar", List1()); name = "org.kde.StatusNotifierItem-${ProcessHandle.current().pid()}-1".also(l::requestBusName) }; l.getRemoteObject(Bus.WATCHER, "/StatusNotifierWatcher", Watcher::class.java).RegisterStatusNotifierItem(name!!); shown = who }.onFailure { why = it }; return on }
    /** Why the icon isn't there, for whoever looks for the reason. */ var why: Throwable? = null; private set
    fun say(s: String) { if (s == tip) return; tip = s; if (on) runCatching { Bus.line()?.sendMessage(Item.NewToolTip("/StatusNotifierItem")) } }
    @Synchronized fun hide() { if (name != null) runCatching { Bus.line()?.disconnect() }; name = null; shown = null }
}
