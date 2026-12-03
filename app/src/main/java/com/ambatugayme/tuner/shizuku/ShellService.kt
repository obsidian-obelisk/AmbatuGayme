package com.ambatugayme.tuner.shizuku

import android.content.Context
import androidx.annotation.Keep
import com.ambatugayme.tuner.IShellService
import java.io.BufferedReader
import java.io.InputStreamReader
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
            val output = BufferedReader(InputStreamReader(process.inputStream)).use {
                it.readText()
            }
            val code = process.waitFor()
            "__EXIT__$code\n${output.trimEnd()}"
        } catch (t: Throwable) {
            "__EXIT__-1\n${t.message ?: "Shell execution error"}"
        }
    }
}
