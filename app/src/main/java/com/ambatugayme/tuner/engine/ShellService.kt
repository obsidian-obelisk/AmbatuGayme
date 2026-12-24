package com.ambatugayme.tuner.engine

import android.content.Context
import androidx.annotation.Keep
import com.ambatugayme.tuner.IShellService
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

@Keep
class ShellService() : IShellService.Stub() {

    @Keep
    @Suppress("UNUSED_PARAMETER")
    constructor(context: Context) : this()

    override fun destroy() {
        exitProcess(0)
    }

    override fun exec(command: String): String {
        return try {
            val process = ProcessBuilder("sh", "-c", command)
                .redirectErrorStream(true)
                .start()
            runCatching { process.outputStream.close() }
            val output = BufferedReader(InputStreamReader(process.inputStream)).use {
                it.readText()
            }
            val finished = process.waitFor(45, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return "__EXIT__-1\nCommand timed out (45s)"
            }
            "__EXIT__${process.exitValue()}\n${output.trimEnd()}"
        } catch (t: Throwable) {
            "__EXIT__-1\n${t.message ?: "Shell error"}"
        }
    }
}
