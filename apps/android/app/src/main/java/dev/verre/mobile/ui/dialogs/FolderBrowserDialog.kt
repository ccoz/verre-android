package dev.verre.mobile.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.verre.mobile.data.VerreSessionManager
import dev.verre.mobile.ffi.FfiFsList
import dev.verre.mobile.ffi.FfiProject
import dev.verre.mobile.ui.components.VerreAlert
import dev.verre.mobile.ui.components.VerreAlertTone
import dev.verre.mobile.ui.components.VerreButton
import dev.verre.mobile.ui.components.VerreButtonVariant
import dev.verre.mobile.ui.components.VerreDialog
import dev.verre.mobile.ui.components.VerreDivider
import dev.verre.mobile.ui.components.VerreIconButton
import dev.verre.mobile.ui.components.VerreSpinner
import dev.verre.mobile.ui.components.VerreTextField
import dev.verre.mobile.ui.theme.VerreL10n
import dev.verre.mobile.ui.theme.VerrePalette
import dev.verre.mobile.ui.theme.VerreRadius
import dev.verre.mobile.ui.theme.VerreType
import kotlinx.coroutines.launch

/**
 * Exact 1:1 Jetpack Compose port of `verre-remote/apps/desktop/src/ui/folder_browser.rs`.
 */
@Composable
fun FolderBrowserDialog(
    canManageHost: Boolean,
    sessionManager: VerreSessionManager,
    onAdded: (FfiProject) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = VerrePalette.colors
    val s = VerreL10n.strings
    val scope = rememberCoroutineScope()

    var loading by remember { mutableStateOf(true) }
    var adding by remember { mutableStateOf(false) }
    var typedPath by remember { mutableStateOf("") }
    var listingResult by remember { mutableStateOf<Result<FfiFsList>?>(null) }
    var addError by remember { mutableStateOf<String?>(null) }

    fun navigate(path: String?) {
        if (!canManageHost) return
        loading = true
        addError = null
        if (path != null) typedPath = path
        scope.launch {
            val res = sessionManager.listDirectory(path)
            loading = false
            listingResult = res
            res.getOrNull()?.let { typedPath = it.path }
        }
    }

    LaunchedEffect(canManageHost) {
        if (canManageHost) navigate(null) else loading = false
    }

    val listingOk = listingResult?.getOrNull()
    val atRoots = listingOk?.path?.isEmpty() == true
    val parentPath = listingOk?.parent

    VerreDialog(
        title = s.folderTitle,
        onDismiss = { if (!adding) onDismiss() },
        maxWidth = 520.dp,
    ) {
        if (!canManageHost) {
            VerreAlert(text = s.settingsManageHostHint, tone = VerreAlertTone.Warning)
        }

        // Top path bar: [↑] [monospace path input]
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            VerreIconButton(
                icon = Icons.Outlined.ArrowUpward,
                contentDescription = s.folderUp,
                onClick = { parentPath?.let { navigate(it) } },
                enabled = canManageHost && !loading && parentPath != null,
                size = 34.dp,
                iconSize = 16.dp,
            )
            VerreTextField(
                value = typedPath,
                onValueChange = { typedPath = it },
                placeholder = s.folderDrives,
                mono = true,
                enabled = canManageHost && !adding,
                imeAction = ImeAction.Go,
                onSubmit = {
                    if (canManageHost && !adding) navigate(typedPath.trim())
                },
                modifier = Modifier.weight(1f),
            )
        }

        addError?.let { VerreAlert(text = it, tone = VerreAlertTone.Danger) }

        // Scrollable host folder list (320dp rounded-lg border container)
        val shape = RoundedCornerShape(VerreRadius.md)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(shape)
                .background(c.background)
                .border(1.dp, c.border, shape)
                .padding(4.dp),
        ) {
            when {
                !canManageHost -> Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    Text(s.remoteAddFolderLocal, style = VerreType.sm, color = c.mutedForeground)
                }
                loading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    VerreSpinner(size = 18.dp)
                }
                listingResult?.isFailure == true -> Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    VerreAlert(text = listingResult?.exceptionOrNull()?.message ?: "Failed", tone = VerreAlertTone.Danger)
                    Spacer(Modifier.size(10.dp))
                    VerreButton(
                        text = s.actionRetry,
                        onClick = { navigate(typedPath.trim().ifEmpty { null }) },
                        icon = Icons.Outlined.Refresh,
                        small = true,
                    )
                }
                listingOk != null && listingOk.entries.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(s.folderEmpty, style = VerreType.sm, color = c.mutedForeground)
                }
                listingOk != null -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    items(listingOk.entries, key = { it.path }) { entry ->
                        val icon = when {
                            atRoots -> Icons.Outlined.Storage
                            entry.isDir -> Icons.Outlined.Folder
                            else -> Icons.Outlined.Description
                        }
                        val iconColor = if (entry.isDir) c.mutedForeground else c.mutedForeground.copy(alpha = 0.55f)
                        val textColor = if (entry.isDir) c.foreground else c.mutedForeground.copy(alpha = 0.68f)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(VerreRadius.sm))
                                .clickable(enabled = entry.isDir && !adding) { navigate(entry.path) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(15.dp))
                            Text(
                                text = entry.name,
                                style = VerreType.sm,
                                color = textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (entry.isDir) {
                                Icon(Icons.Rounded.ChevronRight, null, tint = c.mutedForeground.copy(alpha = 0.68f), modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }

        VerreDivider()

        val chosenPath = typedPath.trim().ifEmpty { listingOk?.path.orEmpty() }.takeIf { it.isNotEmpty() }
        val canChoose = canManageHost && !loading && !adding && chosenPath != null && !(atRoots && typedPath.isBlank())

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VerreButton(
                text = s.actionCancel,
                onClick = onDismiss,
                variant = VerreButtonVariant.Ghost,
                enabled = !adding,
            )
            Spacer(Modifier.size(8.dp))
            VerreButton(
                text = if (adding) s.actionLoading else s.folderChoose,
                onClick = {
                    val path = chosenPath ?: return@VerreButton
                    adding = true
                    addError = null
                    scope.launch {
                        val res = sessionManager.addProject(path)
                        adding = false
                        res.onSuccess { proj ->
                            onAdded(proj)
                            onDismiss()
                        }.onFailure { err ->
                            addError = err.message ?: "Failed to add project"
                        }
                    }
                },
                variant = VerreButtonVariant.Primary,
                enabled = canChoose,
                loading = adding,
            )
        }
    }
}
