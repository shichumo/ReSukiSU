package org.bakasu.bakasu.ui.screen.main

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.Add
import androidx.compose.material.icons.twotone.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.collectLatest
import org.bakasu.bakasu.R
import org.bakasu.bakasu.domain.model.KpmModule
import org.bakasu.bakasu.ui.component.AppTopAppBar
import org.bakasu.bakasu.ui.component.SwipeableSnackbarHost
import org.bakasu.bakasu.ui.util.LocalSnackbarHost
import org.bakasu.bakasu.ui.util.adaptiveScaffoldWindowInsets
import org.bakasu.bakasu.ui.util.showReplacingSnackbar
import org.bakasu.bakasu.ui.viewmodel.KpmUiEvent
import org.bakasu.bakasu.ui.viewmodel.KpmUiState
import org.bakasu.bakasu.ui.viewmodel.KpmViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun KpmPage(bottomPadding: Dp) {
    val viewModel = koinViewModel<KpmViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackBarHost = LocalSnackbarHost.current
    val resources = LocalResources.current
    var runArgs by remember { mutableStateOf("") }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.loadFromUri(uri)
        }
    }

    LaunchedEffect(viewModel, resources) {
        viewModel.events.collectLatest { event ->
            val messageRes = when (event) {
                KpmUiEvent.LoadSuccess -> R.string.kpm_load_success
                KpmUiEvent.LoadFailed -> R.string.kpm_load_failed
                KpmUiEvent.UnloadSuccess -> R.string.kpm_unload_success
                KpmUiEvent.UnloadFailed -> R.string.kpm_unload_failed
            }
            snackBarHost.showReplacingSnackbar(resources.getString(messageRes))
        }
    }

    Scaffold(
        contentWindowInsets = adaptiveScaffoldWindowInsets(),
        topBar = {
            AppTopAppBar(
                title = {
                    Text(stringResource(R.string.kpm))
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.refresh() },
                        enabled = !uiState.isLoading && !uiState.isRefreshing && !uiState.isBusy,
                    ) {
                        Icon(
                            imageVector = Icons.TwoTone.Refresh,
                            contentDescription = stringResource(R.string.kpm_refresh),
                        )
                    }
                    IconButton(
                        onClick = { filePicker.launch(arrayOf("*/*")) },
                        enabled = !uiState.isBusy,
                    ) {
                        Icon(
                            imageVector = Icons.TwoTone.Add,
                            contentDescription = stringResource(R.string.kpm_load),
                        )
                    }
                },
            )
        },
        snackbarHost = { SwipeableSnackbarHost(hostState = snackBarHost) },
        containerColor = Color.Transparent,
    ) { paddingValues ->
        KpmContent(
            uiState = uiState,
            bottomPadding = bottomPadding,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            onUnload = viewModel::unload,
            onRun = { name ->
                runArgs = ""
                viewModel.openRunDialog(name)
            },
        )
    }

    if (uiState.runTarget != null) {
        KpmRunDialog(
            target = uiState.runTarget.orEmpty(),
            args = runArgs,
            onArgsChange = { runArgs = it },
            running = uiState.isRunning,
            output = uiState.runOutput,
            onRun = { viewModel.runModule(runArgs) },
            onDismiss = {
                if (!uiState.isRunning) {
                    runArgs = ""
                    viewModel.closeRunDialog()
                }
            },
        )
    }
}

@Composable
private fun KpmContent(
    uiState: KpmUiState,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
    onUnload: (String) -> Unit,
    onRun: (String) -> Unit,
) {
    if (uiState.isLoading) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = bottomPadding + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            KpmStatusCard(uiState = uiState)
        }
        if (!uiState.available) {
            item { KpmUnavailableText(uiState = uiState) }
        } else {
            if (uiState.status.modules.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.kpm_no_modules),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(uiState.status.modules, key = { it.id }) { module ->
                KpmModuleCard(
                    module = module,
                    enabled = !uiState.isBusy,
                    onUnload = { onUnload(module.id) },
                    onRun = { onRun(module.id) },
                )
            }
        }
    }
}

@Composable
private fun KpmStatusCard(uiState: KpmUiState) {
    val rawHost = uiState.status.host
    val host = when (rawHost) {
        "boot" -> stringResource(R.string.kpm_host_boot)
        "module" -> stringResource(R.string.kpm_host_module)
        "unknown" -> stringResource(R.string.kpm_host_unknown)
        "none", "" -> stringResource(R.string.kpm_host_none)
        else -> rawHost
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(
                    R.string.kpm_host_label,
                    host,
                ),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(R.string.kpm_version_label, uiState.status.version),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = stringResource(R.string.kpm_count_label, uiState.status.count),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun KpmUnavailableText(uiState: KpmUiState) {
    Text(
        text = stringResource(
            R.string.kpm_unavailable,
            uiState.errorMessage.orEmpty(),
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
    )
}

@Composable
private fun KpmModuleCard(
    module: KpmModule,
    enabled: Boolean,
    onUnload: () -> Unit,
    onRun: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = module.name,
                style = MaterialTheme.typography.titleMedium,
            )
            if (module.version.isNotBlank()) {
                Text(
                    text = stringResource(R.string.kpm_module_version, module.version),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (module.author.isNotBlank()) {
                Text(
                    text = stringResource(R.string.kpm_module_author, module.author),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (module.description.isNotBlank()) {
                Text(
                    text = module.description,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onRun, enabled = enabled) {
                    Text(stringResource(R.string.kpm_run))
                }
                TextButton(onClick = onUnload, enabled = enabled) {
                    Text(
                        text = stringResource(R.string.kpm_unload),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun KpmRunDialog(
    target: String,
    args: String,
    onArgsChange: (String) -> Unit,
    running: Boolean,
    output: String?,
    onRun: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(R.string.kpm_run_title, target))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = args,
                    onValueChange = onArgsChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.kpm_run_args)) },
                    singleLine = true,
                    enabled = !running,
                )
                if (output != null) {
                    Text(
                        text = stringResource(R.string.kpm_run_output_label),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        text = output,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onRun, enabled = !running) {
                Text(stringResource(R.string.kpm_run))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !running) {
                Text(stringResource(R.string.kpm_close))
            }
        },
    )
}
