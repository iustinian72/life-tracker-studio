package com.lifetracker.studio

import java.io.*
import java.nio.channels.FileLock
import java.util.concurrent.TimeUnit

const val VERSION = "1.1.0"
/** What only Windows knows. */
object Windows {
    /** The installed program, or null while it runs from the build. */
    val exe: String? = System.getProperty("jpackage.app-path")
    private const val RUN = "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Run"; private const val NAME = "Life Tracker Studio"
    private fun reg(vararg a: String) = runCatching { ProcessBuilder("reg", *a).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start().let { it.waitFor(5, TimeUnit.SECONDS) && it.exitValue() == 0 } }.getOrDefault(false)
    fun starts() = reg("query", RUN, "/v", NAME)
    fun start(on: Boolean) = if (on) exe != null && reg("add", RUN, "/v", NAME, "/t", "REG_SZ", "/d", "\\\"$exe\\\" --quiet", "/f") else reg("delete", RUN, "/v", NAME, "/f")
}
/** Makes sure the data has one owner. A second start only wakes the first and leaves. */
class Only(home: File) : AutoCloseable { private val bell = File(home, "show"); private var file: RandomAccessFile? = null; private var lock: FileLock? = null; val first: Boolean
    init { home.mkdirs(); first = runCatching { file = RandomAccessFile(File(home, "lock"), "rw"); lock = file!!.channel.tryLock(); lock != null }.getOrDefault(false); if (first) bell.delete() else runCatching { bell.writeText("") } }
    /** True once after someone started the app again. */
    fun rung() = first && bell.delete()
    override fun close() { runCatching { lock?.release() }; runCatching { file?.close() } } }
