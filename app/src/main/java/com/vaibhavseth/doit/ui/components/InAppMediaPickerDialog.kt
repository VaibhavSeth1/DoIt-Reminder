package com.vaibhavseth.doit.ui.components

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.vaibhavseth.doit.data.local.entity.AttachmentEntity
import com.vaibhavseth.doit.data.local.entity.AttachmentType
import com.vaibhavseth.doit.media.MediaRepository
import com.vaibhavseth.doit.security.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class LocalMediaEntry(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val durationMs: Long = 0L
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InAppMediaPickerDialog(
    mediaType: AttachmentType,
    mediaRepository: MediaRepository,
    onPicked: (List<AttachmentEntity>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasAccess by remember { mutableStateOf(PermissionHelper.hasPhotosAndVideosPermission(context)) }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var isImporting by remember { mutableStateOf(false) }
    val itemsList = remember { mutableStateListOf<LocalMediaEntry>() }
    val selectedUris = remember { mutableStateListOf<Uri>() }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val nowHas = PermissionHelper.hasPhotosAndVideosPermission(context)
        if (nowHas != hasAccess) {
            hasAccess = nowHas
            refreshTrigger++
        }
    }

    val mediaPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        hasAccess = PermissionHelper.hasPhotosAndVideosPermission(context)
        refreshTrigger++
        if (!hasAccess) {
            Toast.makeText(context, "Grant Photos & Videos permission to browse gallery.", Toast.LENGTH_SHORT).show()
        }
    }

    val openDocsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                isImporting = true
                val imported = uris.mapNotNull { mediaRepository.importUriToPrivateAttachment(it, mediaType) }
                isImporting = false
                if (imported.isNotEmpty()) {
                    onPicked(imported)
                } else {
                    Toast.makeText(context, "Unable to import selected file(s).", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val fallbackGetContent = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                isImporting = true
                val imported = uris.mapNotNull { mediaRepository.importUriToPrivateAttachment(it, mediaType) }
                isImporting = false
                if (imported.isNotEmpty()) {
                    onPicked(imported)
                } else {
                    Toast.makeText(context, "Unable to import selected file(s).", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(hasAccess, refreshTrigger, mediaType) {
        if (!hasAccess) return@LaunchedEffect
        isLoading = true
        val loaded = queryDeviceMedia(context, mediaType)
        itemsList.clear()
        itemsList.addAll(loaded)
        isLoading = false
    }

    Dialog(
        onDismissRequest = { if (!isImporting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            if (mediaType == AttachmentType.PHOTO) "Select Photos" else "Select Video",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { if (!isImporting) onDismiss() }) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    },
                    actions = {
                        if (selectedUris.isNotEmpty()) {
                            TextButton(
                                enabled = !isImporting,
                                onClick = {
                                    scope.launch {
                                        isImporting = true
                                        val imported = selectedUris.mapNotNull {
                                            mediaRepository.importUriToPrivateAttachment(it, mediaType)
                                        }
                                        isImporting = false
                                        if (imported.isNotEmpty()) {
                                            onPicked(imported)
                                        } else {
                                            Toast.makeText(context, "Could not import selected media.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            ) {
                                Text("ADD (${selectedUris.size})", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val mime = if (mediaType == AttachmentType.PHOTO) "image/*" else "video/*"
                            try {
                                openDocsLauncher.launch(arrayOf(mime))
                            } catch (_: Throwable) {
                                PermissionHelper.safeLaunch(context, "External files browser unavailable on this device.") {
                                    fallbackGetContent.launch(mime)
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Browse Files Folder")
                    }
                }

                if (isImporting) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Importing safely into DoIt...")
                    }
                }

                if (!hasAccess) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Allow Photos & Videos Access",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Grant permission so DoIt can display your device photos & videos offline, or tap Browse Files Folder above.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = {
                            PermissionHelper.safeLaunch(context, "Open Settings -> Permissions to allow Photos & Videos.") {
                                mediaPermLauncher.launch(PermissionHelper.visualMediaPermissions())
                            }
                        }) {
                            Text("Grant Photos & Videos Permission")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        FilledTonalButton(onClick = { PermissionHelper.openAppSettings(context) }) {
                            Text("Open App Settings")
                        }
                    }
                } else if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (itemsList.isEmpty()) {
                    EmptyStateView(
                        title = if (mediaType == AttachmentType.PHOTO) "No photos found" else "No videos found",
                        subtitle = "Take one with Camera or use Browse Files Folder above."
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(itemsList, key = { it.id }) { entry ->
                            val isSelected = selectedUris.contains(entry.uri)
                            MediaGridTile(
                                entry = entry,
                                mediaType = mediaType,
                                isSelected = isSelected,
                                onToggle = {
                                    if (mediaType == AttachmentType.VIDEO) {
                                        selectedUris.clear()
                                        selectedUris.add(entry.uri)
                                    } else {
                                        if (isSelected) selectedUris.remove(entry.uri)
                                        else selectedUris.add(entry.uri)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaGridTile(
    entry: LocalMediaEntry,
    mediaType: AttachmentType,
    isSelected: Boolean,
    onToggle: () -> Unit
) {
    val context = LocalContext.current
    var thumb by remember(entry.uri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(entry.uri) {
        thumb = loadMediaThumbnail(context, entry, mediaType)
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = if (isSelected) 3.dp else 0.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onToggle)
    ) {
        if (thumb != null) {
            Image(
                bitmap = thumb!!.asImageBitmap(),
                contentDescription = entry.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (mediaType == AttachmentType.VIDEO) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color.Black.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                    Text(
                        formatDuration(entry.durationMs),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

private suspend fun queryDeviceMedia(
    context: Context,
    mediaType: AttachmentType
): List<LocalMediaEntry> = withContext(Dispatchers.IO) {
    val result = mutableListOf<LocalMediaEntry>()
    val collection = if (mediaType == AttachmentType.PHOTO) {
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    } else {
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI
    }
    val projection = if (mediaType == AttachmentType.PHOTO) {
        arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME)
    } else {
        arrayOf(MediaStore.Video.Media._ID, MediaStore.Video.Media.DISPLAY_NAME, MediaStore.Video.Media.DURATION)
    }
    val sortOrder = "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"

    runCatching {
        context.contentResolver.query(collection, projection, null, null, sortOrder)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val durCol = if (mediaType == AttachmentType.VIDEO) {
                cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
            } else -1

            var count = 0
            while (cursor.moveToNext() && count < 300) {
                val id = cursor.getLong(idCol)
                val name = cursor.getString(nameCol) ?: "media_$id"
                val dur = if (durCol >= 0) cursor.getLong(durCol) else 0L
                val uri = ContentUris.withAppendedId(collection, id)
                result.add(LocalMediaEntry(id, uri, name, dur))
                count++
            }
        }
    }
    result
}

@Suppress("DEPRECATION")
private suspend fun loadMediaThumbnail(
    context: Context,
    entry: LocalMediaEntry,
    mediaType: AttachmentType
): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.contentResolver.loadThumbnail(entry.uri, Size(256, 256), null)
        } else {
            if (mediaType == AttachmentType.PHOTO) {
                MediaStore.Images.Thumbnails.getThumbnail(
                    context.contentResolver,
                    entry.id,
                    MediaStore.Images.Thumbnails.MINI_KIND,
                    null
                )
            } else {
                MediaStore.Video.Thumbnails.getThumbnail(
                    context.contentResolver,
                    entry.id,
                    MediaStore.Video.Thumbnails.MINI_KIND,
                    null
                )
            }
        }
    }.getOrNull()
}
