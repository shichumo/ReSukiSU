package org.bakasu.bakasu.data.kpm

import android.app.Application
import android.net.Uri
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.bakasu.bakasu.data.shell.KsuCliRepository
import org.bakasu.bakasu.domain.model.KpmCommandResult
import org.bakasu.bakasu.domain.model.KpmModule
import org.bakasu.bakasu.domain.model.KpmStatus

class KpmRepository(
    private val application: Application,
    private val ksuCliRepository: KsuCliRepository,
) {
    suspend fun getStatus(): Result<KpmStatus> = withContext(Dispatchers.IO) {
        runCatching {
            val version = exec("version")
            if (!version.success) {
                throw IllegalStateException(version.errorMessage.ifBlank { "ksud kpm unavailable" })
            }
            val host = exec("host").stdout.ifBlank { "none" }
            val num = exec("num").stdout.trim().toIntOrNull()
            val modules = ArrayList<KpmModule>()
            if (num == null || num > 0) {
                val list = exec("list")
                if (list.success) {
                    for (rawLine in list.stdout.lineSequence()) {
                        val name = rawLine.trim()
                        if (name.isNotEmpty()) {
                            modules.add(loadModuleInfo(name))
                        }
                    }
                } else if (num == null) {
                    throw IllegalStateException(list.errorMessage.ifBlank { "ksud kpm list failed" })
                }
            }
            KpmStatus(
                host = host.trim(),
                version = version.stdout.trim(),
                count = num ?: modules.size,
                modules = modules,
            )
        }
    }

    private suspend fun loadModuleInfo(name: String): KpmModule {
        val info = exec("info ${shellQuote(name)}").stdout
        val properties = parseProperties(info)
        return KpmModule(
            id = name,
            name = properties["name"] ?: name,
            version = properties["version"].orEmpty(),
            author = properties["author"].orEmpty(),
            description = properties["description"].orEmpty(),
            args = properties["args"].orEmpty(),
        )
    }

    suspend fun loadFromUri(uri: Uri, args: String = ""): KpmCommandResult = withContext(Dispatchers.IO) {
        val tempFile = runCatching { copyToCache(uri) }.getOrNull()
            ?: return@withContext KpmCommandResult(false, "", "")
        try {
            val extraArgs = if (args.isBlank()) "" else " ${shellQuote(args)}"
            exec("load ${shellQuote(tempFile.absolutePath)}$extraArgs")
        } finally {
            tempFile.delete()
        }
    }

    suspend fun unload(name: String): KpmCommandResult = withContext(Dispatchers.IO) {
        exec("unload ${shellQuote(name)}")
    }

    suspend fun run(name: String, args: String): KpmCommandResult = withContext(Dispatchers.IO) {
        val suffix = if (args.isBlank()) "" else " ${shellQuote(args)}"
        exec("run ${shellQuote(name)}$suffix")
    }

    private suspend fun exec(args: String): KpmCommandResult = withContext(Dispatchers.IO) {
        val stdout = ArrayList<String>()
        val stderr = ArrayList<String>()
        val result = ksuCliRepository.withNewRootShell {
            newJob()
                .add("${ksuCliRepository.getKsuDaemonPath()} kpm $args")
                .to(stdout, stderr)
                .exec()
        }
        KpmCommandResult(
            success = result.isSuccess,
            stdout = stdout.joinToString("\n").trim(),
            stderr = stderr.joinToString("\n").trim(),
        )
    }

    private fun copyToCache(uri: Uri): File? {
        val input = application.contentResolver.openInputStream(uri) ?: return null
        val file = File.createTempFile("kpm-", ".kpm", application.cacheDir)
        return try {
            input.use { source -> file.outputStream().use { sink -> source.copyTo(sink) } }
            if (file.length() == 0L) {
                file.delete()
                null
            } else {
                file
            }
        } catch (e: Exception) {
            file.delete()
            null
        }
    }

    private fun parseProperties(info: String): Map<String, String> {
        val properties = LinkedHashMap<String, String>()
        for (line in info.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
            val separator = trimmed.indexOf('=')
            if (separator <= 0) continue
            properties[trimmed.substring(0, separator).trim()] = trimmed.substring(separator + 1).trim()
        }
        return properties
    }

    private fun shellQuote(value: String): String = "'${value.replace("'", "'\"'\"'")}'"
}
