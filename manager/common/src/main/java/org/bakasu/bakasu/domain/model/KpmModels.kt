package org.bakasu.bakasu.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class KpmModule(
    val id: String,
    val name: String = id,
    val version: String = "",
    val author: String = "",
    val description: String = "",
    val args: String = "",
)

@Immutable
data class KpmStatus(
    val host: String = "",
    val version: String = "",
    val count: Int = 0,
    val modules: List<KpmModule> = emptyList(),
)

data class KpmCommandResult(
    val success: Boolean,
    val stdout: String,
    val stderr: String,
) {
    val errorMessage: String
        get() = stderr.ifBlank { stdout }
}
