package com.azeolxc.zwrap.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.azeolxc.zwrap.R
import com.azeolxc.zwrap.data.ArchiveEngine
import com.azeolxc.zwrap.data.ArchiveEntryInfo
import com.azeolxc.zwrap.data.FileEntry
import com.azeolxc.zwrap.data.isArchive
import com.azeolxc.zwrap.data.detailedInfo
import com.azeolxc.zwrap.data.InfoRow
import com.azeolxc.zwrap.data.FileRepository
import com.azeolxc.zwrap.data.Prefs
import com.azeolxc.zwrap.data.SortMode
import com.azeolxc.zwrap.data.StorageVolumeInfo
import com.azeolxc.zwrap.data.ViewMode
import com.azeolxc.zwrap.data.formatDate
import com.azeolxc.zwrap.data.formatSize
import com.azeolxc.zwrap.data.hasAllFilesAccess
import com.azeolxc.zwrap.data.listStorageVolumes
import com.azeolxc.zwrap.data.sortEntries
import java.io.File
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val AUDIO_EXTENSIONS =
    setOf("MP3", "FLAC", "OGG", "WAV", "M4A", "AAC")
private val DOCUMENT_EXTENSIONS =
    setOf("PDF", "DOC", "DOCX", "XLS", "XLSX", "TXT", "MD")
private val IMAGE_EXTENSIONS =
    setOf("JPG", "JPEG", "PNG", "GIF", "WEBP", "BMP")
private val VIDEO_EXTENSIONS =
    setOf("MP4", "MKV", "AVI", "MOV", "WEBM")

private data class ClipboardState(val entries: List<FileEntry>, val move: Boolean)

private data class SafEntry(val documentId: String, val name: String, val isDirectory: Boolean, val size: Long)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ZWrapApp(
    darkTheme: Boolean = true,
    onDarkThemeChange: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)

    var volumes by remember { mutableStateOf(listStorageVolumes(context)) }
    var currentDir by remember {
        mutableStateOf(
            prefs.lastPath?.let { File(it) }?.takeIf { it.isDirectory }
                ?: Environment.getExternalStorageDirectory()
        )
    }
    var entries by remember { mutableStateOf<List<FileEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var selection by remember { mutableStateOf<Set<String>>(emptySet()) }
    var clipboard by remember { mutableStateOf<ClipboardState?>(null) }
    var transferring by remember { mutableStateOf(false) }
    var sortMode by remember { mutableStateOf(prefs.sortMode) }
    var sortDescending by remember { mutableStateOf(prefs.sortDescending) }
    var viewMode by remember { mutableStateOf(prefs.viewMode) }
    var showHidden by remember { mutableStateOf(prefs.showHidden) }
    var bookmarks by remember { mutableStateOf(prefs.bookmarks) }
    var rootEnabled by remember { mutableStateOf(prefs.rootEnabled) }
    var rootPending by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf<String?>(null) }
    var hasAccess by remember { mutableStateOf(hasAllFilesAccess()) }
    var safTree by remember { mutableStateOf<Uri?>(null) }
    var safStack by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var safEntries by remember { mutableStateOf<List<SafEntry>>(emptyList()) }
    var safLoading by remember { mutableStateOf(false) }

    var showViewMenu by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var contextEntry by remember { mutableStateOf<FileEntry?>(null) }
    var searchFilter by remember { mutableStateOf<String?>(null) }
    var fabExpanded by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<String?>(null) }
    var dialogClosing by remember { mutableStateOf(false) }
    val dialogGeneration = remember {
        java.util.concurrent.atomic.AtomicInteger()
    }
    fun openDialog(name: String) {
        dialogGeneration.incrementAndGet()
        dialogClosing = false
        dialog = name
    }
    fun closeDialog() {
        val closingDialog = dialog
        if (closingDialog == null || dialogClosing) return
        val generation = dialogGeneration.get()
        dialogClosing = true
        scope.launch {
            kotlinx.coroutines.delay(160)
            if (dialogGeneration.get() == generation &&
                dialog == closingDialog && dialogClosing
            ) {
                dialog = null
                dialogClosing = false
            }
        }
    }
    var dialogEntry by remember { mutableStateOf<FileEntry?>(null) }
    var dialogText by remember { mutableStateOf("") }
    var archiveFile by remember { mutableStateOf<File?>(null) }
    var archiveEntries by remember { mutableStateOf<List<ArchiveEntryInfo>>(emptyList()) }
    var archivePassword by remember { mutableStateOf("") }
    var archivePasswordPath by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf<String?>(null) }
    var testReport by remember {
        mutableStateOf<ArchiveEngine.TestReport?>(null)
    }
    var testArchiveName by remember { mutableStateOf("") }
    var createFormat by remember { mutableStateOf("7z") }
    var createLevel by remember { mutableStateOf(5) }
    var createPassword by remember { mutableStateOf("") }
    var createEncryptHeaders by remember { mutableStateOf(true) }
    var createSplit by remember { mutableStateOf("") }
    var createDeleteSources by remember { mutableStateOf(false) }
    var extractPassword by remember { mutableStateOf("") }
    var extractOverwrite by remember { mutableStateOf(ArchiveEngine.Overwrite.SKIP) }

    fun refreshVolumes() {
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                listStorageVolumes(context)
            }
            volumes = loaded
            hasAccess = hasAllFilesAccess()
        }
    }

    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) = refreshVolumes()
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_MEDIA_MOUNTED)
            addAction(Intent.ACTION_MEDIA_UNMOUNTED)
            addAction(Intent.ACTION_MEDIA_EJECT)
            addAction(Intent.ACTION_MEDIA_REMOVED)
            addDataScheme("file")
        }
        ContextCompat.registerReceiver(
            context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose { context.unregisterReceiver(receiver) }
    }

    val loadGeneration = remember { java.util.concurrent.atomic.AtomicInteger() }

    suspend fun loadEntries() {
        val generation = loadGeneration.incrementAndGet()
        loading = true
        val dir = currentDir
        val query = searchQuery
        val filter = if (query == null) null else searchFilter
        val mode = sortMode
        val descending = sortDescending
        val hidden = showHidden
        val root = rootEnabled
        val job = currentCoroutineContext()[Job]
        fun matchesFilter(file: File, isDirectory: Boolean): Boolean {
            if (filter == null) return true
            if (filter == "Folder") return isDirectory
            if (isDirectory) return false
            if (filter == "Archive") return isArchive(file)
            val ext = file.extension.uppercase(java.util.Locale.ROOT)
            return when (filter) {
                "APK" -> ext == "APK"
                "Audio" -> ext in AUDIO_EXTENSIONS
                "Document" -> ext in DOCUMENT_EXTENSIONS
                "Image" -> ext in IMAGE_EXTENSIONS
                "Video" -> ext in VIDEO_EXTENSIONS
                else -> true
            }
        }
        val (loadedEntries, loadedPaths) = withContext(Dispatchers.IO) {
            val loaded = if (query.isNullOrBlank()) {
                val normal = FileRepository.list(dir, hidden)
                val base = if (normal.isEmpty() && root &&
                    !dir.absolutePath.startsWith("/storage")
                ) {
                    FileRepository.listRoot(dir, hidden)
                } else {
                    normal
                }
                if (filter == null) {
                    base
                } else {
                    base.filter { matchesFilter(it.file, it.isDirectory) }
                }
            } else {
                FileRepository.search(
                    dir, query, hidden,
                    filter = { file, isDirectory ->
                        matchesFilter(file, isDirectory)
                    },
                    isCancelled = { job?.isActive == false }
                )
            }
            val sorted = sortEntries(loaded, mode, descending)
            sorted to sorted.mapTo(HashSet()) { it.file.absolutePath }
        }
        if (generation == loadGeneration.get()) {
            entries = loadedEntries
            selection = selection.filterTo(HashSet()) { it in loadedPaths }
            loading = false
        }
    }

    LaunchedEffect(currentDir, searchQuery) {
        selection = emptySet()
    }

    LaunchedEffect(currentDir) {
        prefs.lastPath = currentDir.absolutePath
    }

    LaunchedEffect(currentDir, sortMode, sortDescending, showHidden, searchQuery, searchFilter) {
        loadGeneration.incrementAndGet()
        if (!searchQuery.isNullOrBlank()) {
            kotlinx.coroutines.delay(250)
        }
        loadEntries()
    }

    suspend fun loadSaf() {
        val tree = safTree ?: return
        val parentId = safStack.lastOrNull()?.first
            ?: DocumentsContract.getTreeDocumentId(tree)
        safLoading = true
        val loaded = runCatching {
            withContext(Dispatchers.IO) {
                val childrenUri =
                    DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId)
                val result = mutableListOf<SafEntry>()
                context.contentResolver.query(
                    childrenUri,
                    arrayOf(
                        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                        DocumentsContract.Document.COLUMN_MIME_TYPE,
                        DocumentsContract.Document.COLUMN_SIZE
                    ),
                    null, null, null
                )?.use { cursor ->
                    while (cursor.moveToNext()) {
                        result += SafEntry(
                            documentId = cursor.getString(0) ?: "",
                            name = cursor.getString(1) ?: "",
                            isDirectory = cursor.getString(2) ==
                                DocumentsContract.Document.MIME_TYPE_DIR,
                            size = if (cursor.isNull(3)) 0L else cursor.getLong(3)
                        )
                    }
                }
                result.sortedWith(
                    compareByDescending<SafEntry> { it.isDirectory }
                        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
                )
            }
        }
        val current = safTree == tree &&
            (safStack.lastOrNull()?.first
                ?: DocumentsContract.getTreeDocumentId(tree)) == parentId
        if (!current) return
        safLoading = false
        loaded.onSuccess { safEntries = it }
            .onFailure { error ->
                if (error is CancellationException) throw error
                safEntries = emptyList()
                scope.launch {
                    snackbar.showSnackbar("Could not read this folder")
                }
            }
    }

    LaunchedEffect(safTree, safStack) { loadSaf() }

    val safLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            archiveFile = null
            safTree = uri
            safStack = emptyList()
        }
    }

    fun navigateTo(dir: File) {
        archiveFile = null
        safTree = null
        searchQuery = null
        searchFilter = null
        currentDir = dir
        scope.launch { drawerState.close() }
    }

    fun runOperation(block: () -> Result<*>, successMessage: String) {
        scope.launch {
            val result = withContext(Dispatchers.IO) { block() }
            loadEntries()
            refreshVolumes()
            result.onSuccess {
                launch { snackbar.showSnackbar(successMessage) }
            }.onFailure { error ->
                launch {
                    snackbar.showSnackbar(error.message ?: "Operation failed")
                }
            }
        }
    }

    fun knownPassword(file: File): String =
        if (archivePasswordPath == file.absolutePath) archivePassword else ""

    fun openArchive(file: File, password: String? = null) {
        busy = "Opening archive"
        scope.launch {
            val result = try {
                withContext(Dispatchers.IO) {
                    ArchiveEngine.list(file, password)
                }
            } finally {
                busy = null
            }
            result.onSuccess {
                archiveFile = file
                archiveEntries = it
                archivePassword = password ?: ""
                archivePasswordPath = file.absolutePath
            }.onFailure { error ->
                dialogEntry = FileEntry(file, false, file.length(), file.lastModified(), null)
                dialogText = ""
                openDialog("archive-password")
                scope.launch {
                    snackbar.showSnackbar(error.message ?: "Password required")
                }
            }
        }
    }

    fun openFile(file: File) {
        runCatching {
            val uri = FileProvider.getUriForFile(
                context, context.packageName + ".fileprovider", file
            )
            val mime = if (file.extension.equals("apk", true)) {
                "application/vnd.android.package-archive"
            } else {
                context.contentResolver.getType(uri) ?: "*/*"
            }
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
        }.onFailure {
            scope.launch { snackbar.showSnackbar("No app can open this file") }
        }
    }

    fun shareFiles(files: List<File>) {
        runCatching {
            val uris = ArrayList(files.map {
                FileProvider.getUriForFile(
                    context, context.packageName + ".fileprovider", it
                )
            })
            val intent = if (uris.size == 1) {
                Intent(Intent.ACTION_SEND).apply {
                    type = "*/*"
                    putExtra(Intent.EXTRA_STREAM, uris.first())
                }
            } else {
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "*/*"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                }
            }
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(Intent.createChooser(intent, "Share"))
        }.onFailure {
            scope.launch { snackbar.showSnackbar("Could not share these files") }
        }
    }


    fun toggleRoot() {
        if (rootPending) return
        if (rootEnabled) {
            rootEnabled = false
            prefs.rootEnabled = false
            scope.launch { loadEntries() }
        } else {
            rootPending = true
            scope.launch {
                val granted = withContext(Dispatchers.IO) {
                    runCatching {
                        val process = ProcessBuilder("su", "-c", "id")
                            .redirectErrorStream(true).start()
                        val output = process.inputStream.bufferedReader()
                            .use { it.readText() }
                        process.waitFor() == 0 && output.contains("uid=0")
                    }.getOrDefault(false)
                }
                rootPending = false
                rootEnabled = granted
                prefs.rootEnabled = granted
                if (granted) loadEntries()
                snackbar.showSnackbar(
                    if (granted) "Root enabled" else "Root access denied or unavailable"
                )
            }
        }
    }

    BackHandler(enabled = archiveFile != null) { archiveFile = null }
    BackHandler(enabled = safTree != null || searchQuery != null || selection.isNotEmpty()) {
        when {
            selection.isNotEmpty() -> selection = emptySet()
            searchQuery != null -> {
                searchQuery = null
                searchFilter = null
            }
            safStack.isNotEmpty() -> safStack = safStack.dropLast(1)
            else -> safTree = null
        }
    }
    BackHandler(
        enabled = safTree == null && searchQuery == null && selection.isEmpty() &&
            currentDir.parentFile != null &&
            volumes.none { it.path == currentDir.absolutePath }
    ) {
        currentDir.parentFile?.let { currentDir = it }
    }

    val selectedEntries = remember(entries, selection) {
        entries.filter { it.file.absolutePath in selection }
    }
    val currentVolume = volumes.firstOrNull {
        currentDir.absolutePath == it.path ||
            currentDir.absolutePath.startsWith(it.path + "/")
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.widthIn(max = 300.dp),
                drawerContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 20.dp, top = 24.dp, bottom = 8.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.zwrap_logo),
                            contentDescription = null,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(
                                "ZWrap",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "File & Archive Manager",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    DrawerSectionLabel("STORAGE")
                    volumes.forEach { volume ->
                        val active = safTree == null &&
                            (currentDir.absolutePath == volume.path ||
                                currentDir.absolutePath.startsWith(volume.path + "/"))
                        val used = (volume.totalBytes - volume.freeBytes).coerceAtLeast(0)
                        val fraction = if (volume.totalBytes > 0) {
                            used.toFloat() / volume.totalBytes.toFloat()
                        } else {
                            0f
                        }
                        val usedPercent = (fraction * 100).toInt()
                        Column(
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 3.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (active) {
                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                    } else {
                                        Color.Transparent
                                    }
                                )
                                .then(
                                    if (active) {
                                        Modifier
                                    } else {
                                        Modifier.border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant,
                                            RoundedCornerShape(16.dp)
                                        )
                                    }
                                )
                                .clickable { navigateTo(File(volume.path)) }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (volume.isRemovable) SdCardVector else PhoneVector,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Text(
                                        volume.label,
                                        fontSize = 16.sp,
                                        fontWeight = if (active) {
                                            FontWeight.SemiBold
                                        } else {
                                            FontWeight.Normal
                                        },
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        volume.path,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (active && volume.totalBytes > 0) {
                                Spacer(Modifier.height(10.dp))
                                LinearProgressIndicator(
                                    progress = { fraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(CircleShape),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainer
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "${formatSize(used)} / ${formatSize(volume.totalBytes)}" +
                                        " used · $usedPercent%",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (rootEnabled) {
                        DrawerRow(
                            icon = TerminalVector,
                            label = "Root",
                            sublabel = "/",
                            selected = safTree == null && currentDir.absolutePath == "/"
                        ) { navigateTo(File("/")) }
                    }
                    DrawerSectionLabel("SHORTCUTS")
                    val shortcuts = listOf(
                        Triple("Download", Environment.DIRECTORY_DOWNLOADS, DownloadVector),
                        Triple("Documents", Environment.DIRECTORY_DOCUMENTS, DocumentVector),
                        Triple("DCIM", Environment.DIRECTORY_DCIM, CameraVector),
                        Triple("Pictures", Environment.DIRECTORY_PICTURES, ImageVectorIcon),
                        Triple("Music", Environment.DIRECTORY_MUSIC, MusicVector),
                        Triple("Movies", Environment.DIRECTORY_MOVIES, MovieVector)
                    )
                    shortcuts.chunked(3).forEach { rowItems ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            rowItems.forEach { (label, type, icon) ->
                                val dir = File(
                                    Environment.getExternalStorageDirectory(), type
                                )
                                val selected = safTree == null &&
                                    currentDir.absolutePath == dir.absolutePath
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (selected) {
                                                MaterialTheme.colorScheme
                                                    .surfaceContainerHighest
                                            } else {
                                                Color.Transparent
                                            }
                                        )
                                        .clickable { navigateTo(dir) }
                                        .padding(vertical = 12.dp)
                                ) {
                                    Icon(
                                        icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        label,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                            repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                    if (bookmarks.isNotEmpty()) {
                        DrawerSectionLabel("BOOKMARKS")
                        bookmarks.forEach { path ->
                            DrawerRow(
                                icon = BookmarkVector,
                                label = File(path).name.ifBlank { path },
                                sublabel = path,
                                selected = currentDir.absolutePath == path
                            ) { navigateTo(File(path)) }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    DrawerRow(
                        icon = ExternalVector,
                        label = "Open folder…",
                        selected = safTree != null
                    ) {
                        scope.launch { drawerState.close() }
                        safLauncher.launch(null)
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                scope.launch { drawerState.close() }
                                openDialog("settings")
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            GearVector,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(14.dp))
                        Text(
                            "Settings",
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onDarkThemeChange(!darkTheme) }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            MoonVector,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(14.dp))
                        Text(
                            "Dark theme",
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = darkTheme,
                            onCheckedChange = { onDarkThemeChange(it) }
                        )
                    }
                }
            }
        }
    ) {
        Scaffold(
            snackbarHost = {
                SnackbarHost(snackbar) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(16.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        actionColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            },
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            titleContentColor =
                                MaterialTheme.colorScheme.onSurface,
                            navigationIconContentColor =
                                MaterialTheme.colorScheme.onSurface,
                            actionIconContentColor =
                                MaterialTheme.colorScheme.onSurface
                        ),
                        navigationIcon = {
                            Row {
                                IconButton(onClick = {
                                    scope.launch { drawerState.open() }
                                }) {
                                    Icon(
                                        Icons.Filled.Menu,
                                        contentDescription = "Open sidebar"
                                    )
                                }
                            IconButton(
                                enabled = archiveFile != null ||
                                    selection.isNotEmpty() ||
                                    searchQuery != null ||
                                    safStack.isNotEmpty() ||
                                    safTree != null ||
                                    (currentDir.parentFile != null &&
                                        volumes.none {
                                            it.path == currentDir.absolutePath
                                        }),
                                onClick = {
                                val parent = currentDir.parentFile
                                when {
                                    archiveFile != null -> archiveFile = null
                                    selection.isNotEmpty() -> selection = emptySet()
                                    searchQuery != null -> {
                                        searchQuery = null
                                        searchFilter = null
                                    }
                                    safStack.isNotEmpty() ->
                                        safStack = safStack.dropLast(1)
                                    safTree != null -> safTree = null
                                    parent != null &&
                                        volumes.none {
                                            it.path == currentDir.absolutePath
                                        } -> currentDir = parent
                                    else -> Unit
                                }
                            }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Up"
                                )
                            }
                            }
                        },
                        title = {
                            if (searchQuery != null) {
                                val focusRequester = remember { FocusRequester() }
                                LaunchedEffect(Unit) { focusRequester.requestFocus() }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.primary,
                                            CircleShape
                                        )
                                        .padding(start = 12.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Box(
                                        contentAlignment = Alignment.CenterStart,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (searchQuery.isNullOrEmpty()) {
                                            Text(
                                                "Search in this folder…",
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 15.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        BasicTextField(
                                            value = searchQuery ?: "",
                                            onValueChange = { searchQuery = it },
                                            singleLine = true,
                                            textStyle = androidx.compose.ui.text.TextStyle(
                                                color = MaterialTheme.colorScheme
                                                    .onSurface,
                                                fontSize = 15.sp
                                            ),
                                            cursorBrush = androidx.compose.ui.graphics.SolidColor(
                                                MaterialTheme.colorScheme.primary
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .focusRequester(focusRequester)
                                        )
                                    }
                                    IconButton(onClick = {
                                        searchQuery = null
                                        searchFilter = null
                                    }) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = "Close search",
                                            tint = MaterialTheme.colorScheme
                                                .onSurface,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            } else if (selection.isNotEmpty()) {
                                Text("${selection.size} selected")
                            } else if (safTree != null) {
                                Text(safStack.lastOrNull()?.second ?: "Folder")
                            } else {
                                val segments = currentDir.absolutePath
                                    .split('/')
                                    .filter { it.isNotEmpty() }
                                val breadcrumbScroll = rememberScrollState()
                                LaunchedEffect(currentDir) {
                                    breadcrumbScroll.scrollTo(breadcrumbScroll.maxValue)
                                }
                                val pillColor =
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(36.dp)
                                        .clip(CircleShape)
                                        .background(pillColor)
                                ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(36.dp)
                                        .horizontalScroll(breadcrumbScroll)
                                        .padding(horizontal = 14.dp)
                                ) {
                                    Icon(
                                        StorageVector,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    if (segments.isEmpty()) {
                                        Text(
                                            "Root",
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.clickable {
                                                scope.launch { drawerState.open() }
                                            }
                                        )
                                    }
                                    segments.forEachIndexed { index, segment ->
                                        if (index > 0) {
                                            Text(
                                                "  >  ",
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme
                                                    .onSurfaceVariant
                                            )
                                        }
                                        val label = if (index == 0 && segment == "storage") {
                                            "Storage"
                                        } else {
                                            segment
                                        }
                                        Text(
                                            label,
                                            fontSize = 14.sp,
                                            fontWeight = if (index == segments.lastIndex) {
                                                FontWeight.SemiBold
                                            } else {
                                                FontWeight.Normal
                                            },
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            modifier = Modifier.clickable {
                                                val target = "/" + segments
                                                    .take(index + 1)
                                                    .joinToString("/")
                                                if (File(target).isDirectory) {
                                                    navigateTo(File(target))
                                                }
                                            }
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "\u25BE",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.clickable {
                                            scope.launch { drawerState.open() }
                                        }
                                    )
                                }
                                if (breadcrumbScroll.value > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .width(32.dp)
                                            .height(36.dp)
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(pillColor, Color.Transparent)
                                                )
                                            )
                                    )
                                }
                                if (breadcrumbScroll.value < breadcrumbScroll.maxValue) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterEnd)
                                            .width(32.dp)
                                            .height(36.dp)
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(Color.Transparent, pillColor)
                                                )
                                            )
                                    )
                                }
                                }
                            }
                        },
                        actions = {
                            if (selection.isNotEmpty()) {
                                IconButton(onClick = { selection = emptySet() }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear selection")
                                }
                            } else {
                                if (searchQuery == null) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            Icons.Filled.Search,
                                            contentDescription = "Search"
                                        )
                                    }
                                }
                                Box {
                                    IconButton(onClick = { showViewMenu = true }) {
                                        Icon(SortVector, contentDescription = "View and sort")
                                    }
                                    DropdownMenu(
                                        expanded = showViewMenu,
                                        onDismissRequest = { showViewMenu = false },
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        shape = RoundedCornerShape(20.dp),
                                        shadowElevation = 12.dp
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .width(280.dp)
                                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                        ) {
                                            MenuSectionLabel("VIEW MODE")
                                            ViewMode.entries.forEach { mode ->
                                                Row(
                                                    verticalAlignment =
                                                        Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable {
                                                            viewMode = mode
                                                            prefs.viewMode = mode
                                                        }
                                                        .height(44.dp)
                                                ) {
                                                    Icon(
                                                        when (mode) {
                                                            ViewMode.DETAILED ->
                                                                DetailedVector
                                                            ViewMode.COMPACT ->
                                                                CompactVector
                                                            ViewMode.GRID -> GridVector
                                                        },
                                                        contentDescription = null,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Spacer(Modifier.width(12.dp))
                                                    Text(
                                                        mode.name.lowercase(Locale.ROOT)
                                                            .replaceFirstChar {
                                                                it.uppercase(Locale.ROOT)
                                                            },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Switch(
                                                        modifier = Modifier.scale(0.85f),
                                                        checked = viewMode == mode,
                                                        onCheckedChange = { on ->
                                                            if (on) {
                                                                viewMode = mode
                                                                prefs.viewMode = mode
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                            MenuSectionLabel("PREFERENCES")
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth().height(44.dp)
                                            ) {
                                                Icon(
                                                    EyeVector,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(Modifier.width(12.dp))
                                                Text(
                                                    "Show hidden files",
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Switch(
                                                        modifier = Modifier.scale(0.85f),
                                                    checked = showHidden,
                                                    onCheckedChange = {
                                                        showHidden = it
                                                        prefs.showHidden = it
                                                    }
                                                )
                                            }
                                            MenuSectionLabel("SORT BY")
                                            SortMode.entries.forEach { mode ->
                                                Row(
                                                    verticalAlignment =
                                                        Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable {
                                                            sortMode = mode
                                                            prefs.sortMode = mode
                                                        }
                                                        .height(44.dp)
                                                ) {
                                                    Icon(
                                                        when (mode) {
                                                            SortMode.NAME -> SortVector
                                                            SortMode.SIZE -> StorageVector
                                                            SortMode.DATE -> CalendarVector
                                                            SortMode.TYPE -> DocumentVector
                                                        },
                                                        contentDescription = null,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Spacer(Modifier.width(12.dp))
                                                    Text(
                                                        "Sort by ${mode.name.lowercase(Locale.ROOT)}",
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Switch(
                                                        modifier = Modifier.scale(0.85f),
                                                        checked = sortMode == mode,
                                                        onCheckedChange = { on ->
                                                            if (on) {
                                                                sortMode = mode
                                                                prefs.sortMode = mode
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth().height(44.dp)
                                            ) {
                                                Icon(
                                                    SortVector,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(Modifier.width(12.dp))
                                                Text(
                                                    "Descending order",
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Switch(
                                                        modifier = Modifier.scale(0.85f),
                                                    checked = sortDescending,
                                                    onCheckedChange = {
                                                        sortDescending = it
                                                        prefs.sortDescending = it
                                                    }
                                                )
                                            }
                                            MenuSectionLabel("ACTIONS")
                                            MenuActionRow(BookmarkVector, "Bookmark folder") {
                                                if (currentDir.absolutePath !in bookmarks) {
                                                    bookmarks =
                                                        bookmarks + currentDir.absolutePath
                                                    prefs.bookmarks = bookmarks
                                                }
                                                showViewMenu = false
                                            }
                                            MenuActionRow(SelectVector, "Select all") {
                                                selection = entries
                                                    .map { it.file.absolutePath }.toSet()
                                                showViewMenu = false
                                            }
                                            MenuActionRow(RefreshVector, "Refresh") {
                                                refreshVolumes()
                                                scope.launch { loadEntries() }
                                                showViewMenu = false
                                            }
                                        }
                                    }
                                }
                                Box {
                                    IconButton(onClick = { showOverflowMenu = true }) {
                                        Icon(
                                            Icons.Filled.MoreVert,
                                            contentDescription = "More"
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showOverflowMenu,
                                        onDismissRequest = {
                                            showOverflowMenu = false
                                        },
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        shape = RoundedCornerShape(20.dp),
                                        shadowElevation = 12.dp
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Multi-select") },
                                            leadingIcon = {
                                                Icon(SelectVector, contentDescription = null)
                                            },
                                            onClick = {
                                                selection =
                                                    entries.map { it.file.absolutePath }.toSet()
                                                showOverflowMenu = false
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Create folder") },
                                            leadingIcon = {
                                                Icon(FolderPlusVector, contentDescription = null)
                                            },
                                            onClick = {
                                                dialogText = ""
                                                openDialog("new-folder")
                                                showOverflowMenu = false
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Create file") },
                                            leadingIcon = {
                                                Icon(FilePlusVector, contentDescription = null)
                                            },
                                            onClick = {
                                                dialogText = ""
                                                openDialog("new-file")
                                                showOverflowMenu = false
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Create archive") },
                                            leadingIcon = {
                                                Icon(ArchiveVector, contentDescription = null)
                                            },
                                            onClick = {
                                                dialogText = "archive"
                                                createPassword = ""
                                                createSplit = ""
                                                createDeleteSources = false
                                                openDialog("create-archive")
                                                showOverflowMenu = false
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (rootEnabled) {
                                                        "Disable root"
                                                    } else {
                                                        "Enable root"
                                                    }
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(ShieldVector, contentDescription = null)
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                toggleRoot()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("About ZWrap") },
                                            leadingIcon = {
                                                Icon(InfoVector, contentDescription = null)
                                            },
                                            onClick = {
                                                openDialog("about")
                                                showOverflowMenu = false
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text("Exit", color = Color(0xFFE57373))
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    ExitVector,
                                                    contentDescription = null,
                                                    tint = Color(0xFFE57373)
                                                )
                                            },
                                            onClick = {
                                                showOverflowMenu = false
                                                (context as? android.app.Activity)?.finish()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    )
                    if (searchQuery != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val filters = listOf(
                                Triple<String?, String, ImageVector>(null, "All", GridVector),
                                Triple("Folder", "Folders", FolderVector),
                                Triple("APK", "APKs", AndroidVector),
                                Triple("Archive", "Archives", ArchiveVector),
                                Triple("Audio", "Audio", MusicVector),
                                Triple("Document", "Documents", DocumentVector),
                                Triple("Image", "Images", ImageVectorIcon),
                                Triple("Video", "Video", MovieVector)
                            )
                            filters.forEach { (value, label, icon) ->
                                FilterChip(
                                    selected = searchFilter == value,
                                    onClick = { searchFilter = value },
                                    leadingIcon = {
                                        Icon(
                                            icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(label) },
                                    shape = RoundedCornerShape(10.dp)
                                )
                            }
                        }
                    }
                    if (!hasAccess && safTree == null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "All-files access is off. Grant it for the full " +
                                    "file manager, or open a folder with SAF from the drawer.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = {
                                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                    Intent(
                                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                } else {
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                }
                                runCatching { context.startActivity(intent) }
                            }) { Text("Grant") }
                            TextButton(onClick = {
                                refreshVolumes()
                                scope.launch { loadEntries() }
                            }) { Text("Recheck") }
                        }
                    }
                }
            },
            bottomBar = {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    if (selection.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (selectedEntries.size == 1 &&
                                !selectedEntries.first().isDirectory &&
                                isArchive(selectedEntries.first().file)
                            ) {
                                SelectionAction(EyeVector, "View") {
                                    val f = selectedEntries.first().file
                                    selection = emptySet()
                                    openArchive(
                                        f, knownPassword(f).ifEmpty { null }
                                    )
                                }
                                SelectionAction(ExtractVector, "Extract") {
                                    dialogEntry = selectedEntries.first()
                                    extractPassword =
                                        knownPassword(selectedEntries.first().file)
                                    extractOverwrite = ArchiveEngine.Overwrite.SKIP
                                    openDialog("extract")
                                }
                            }
                            SelectionAction(ArchiveVector, "Compress") {
                                dialogText = if (selectedEntries.size == 1) {
                                    selectedEntries.first().name.substringBeforeLast('.')
                                        .takeIf { it.any { c -> c != '.' } }
                                        ?: selectedEntries.first().name
                                } else {
                                    "archive"
                                }
                                createPassword = ""
                                createSplit = ""
                                createDeleteSources = false
                                openDialog("create-archive")
                            }
                            SelectionAction(ShareVector, "Share") {
                                val files = selectedEntries
                                    .filter { !it.isDirectory }
                                    .map { it.file }
                                if (files.isEmpty()) {
                                    scope.launch {
                                        snackbar.showSnackbar(
                                            "Folders cannot be shared"
                                        )
                                    }
                                } else {
                                    shareFiles(files)
                                }
                            }
                            SelectionAction(CopyVector, "Copy") {
                                clipboard = ClipboardState(selectedEntries, move = false)
                                selection = emptySet()
                            }
                            SelectionAction(CutVector, "Cut") {
                                clipboard = ClipboardState(selectedEntries, move = true)
                                selection = emptySet()
                            }
                            SelectionAction(
                                Icons.Filled.Delete, "Delete", danger = true
                            ) { openDialog("delete") }
                            if (selectedEntries.size == 1) {
                                SelectionAction(PencilVector, "Rename") {
                                    dialogEntry = selectedEntries.first()
                                    dialogText = dialogEntry!!.name
                                    openDialog("rename")
                                }
                                SelectionAction(InfoVector, "Info") {
                                    dialogEntry = selectedEntries.first()
                                    openDialog("info")
                                }
                            }
                        }
                    } else if (clipboard != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${clipboard!!.entries.size} item(s) to " +
                                    if (clipboard!!.move) "move" else "copy",
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                enabled = !transferring,
                                onClick = {
                                    if (transferring) return@TextButton
                                    val clip = clipboard!!
                                    val destination = currentDir
                                    transferring = true
                                    scope.launch {
                                        try {
                                            val result = withContext(Dispatchers.IO) {
                                                FileRepository.transfer(
                                                    clip.entries, destination, clip.move
                                                )
                                            }
                                            loadEntries()
                                            refreshVolumes()
                                            if (result.isSuccess &&
                                                clipboard === clip
                                            ) {
                                                clipboard = null
                                            }
                                            launch {
                                                snackbar.showSnackbar(
                                                    if (result.isSuccess) {
                                                        if (clip.move) {
                                                            "Moved"
                                                        } else {
                                                            "Copied"
                                                        }
                                                    } else {
                                                        result.exceptionOrNull()
                                                            ?.message
                                                            ?: "Operation failed"
                                                    }
                                                )
                                            }
                                        } finally {
                                            transferring = false
                                        }
                                    }
                                }
                            ) { Text("Paste here") }
                            TextButton(
                                enabled = !transferring,
                                onClick = { clipboard = null }
                            ) { Text("Cancel") }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        val shown = if (safTree != null) safEntries.size else entries.size
                        Text(
                            "$shown items",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        if (selection.isNotEmpty()) {
                            Text(
                                formatSize(selectedEntries.sumOf { it.size }),
                                style = MaterialTheme.typography.bodySmall
                            )
                        } else if (currentVolume != null && safTree == null) {
                            val freePercent = if (currentVolume.totalBytes > 0) {
                                (currentVolume.freeBytes * 100 /
                                    currentVolume.totalBytes).toInt()
                            } else {
                                0
                            }
                            val usedFraction = if (currentVolume.totalBytes > 0) {
                                (currentVolume.totalBytes - currentVolume.freeBytes)
                                    .toFloat() / currentVolume.totalBytes.toFloat()
                            } else {
                                0f
                            }
                            Text(
                                "${formatSize(currentVolume.freeBytes)} free of " +
                                    "${formatSize(currentVolume.totalBytes)} " +
                                    "($freePercent%)",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1
                            )
                            Spacer(Modifier.width(10.dp))
                            LinearProgressIndicator(
                                progress = { usedFraction },
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .align(Alignment.CenterVertically),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor =
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (safTree == null && selection.isEmpty()) {
                    Column(horizontalAlignment = Alignment.End) {
                        AnimatedVisibility(
                            visible = fabExpanded,
                            enter = fadeIn(tween(160)) + slideInVertically(
                                spring(dampingRatio = 0.72f, stiffness = 380f)
                            ) { it / 3 } + scaleIn(
                                spring(dampingRatio = 0.72f, stiffness = 380f),
                                initialScale = 0.85f,
                                transformOrigin = TransformOrigin(1f, 1f)
                            ),
                            exit = fadeOut(tween(120)) + slideOutVertically(
                                tween(140)
                            ) { it / 4 } + scaleOut(
                                tween(140),
                                targetScale = 0.9f,
                                transformOrigin = TransformOrigin(1f, 1f)
                            )
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                            FabPill(FolderVector, "New Folder") {
                                fabExpanded = false
                                dialogText = ""
                                openDialog("new-folder")
                            }
                            Spacer(Modifier.height(10.dp))
                            FabPill(DocumentVector, "New File") {
                                fabExpanded = false
                                dialogText = ""
                                openDialog("new-file")
                            }
                            Spacer(Modifier.height(10.dp))
                            FabPill(ArchiveVector, "Create archive") {
                                fabExpanded = false
                                dialogText = "archive"
                                createPassword = ""
                                createSplit = ""
                                createDeleteSources = false
                                openDialog("create-archive")
                            }
                            Spacer(Modifier.height(12.dp))
                            }
                        }
                        FloatingActionButton(
                            onClick = { fabExpanded = !fabExpanded },
                            containerColor = if (fabExpanded) {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            contentColor = if (fabExpanded) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                Color.White
                            },
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Icon(
                                if (fabExpanded) Icons.Filled.Close else Icons.Filled.Add,
                                contentDescription = "New"
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when {
                    archiveFile != null -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    archiveFile!!.name,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TextButton(onClick = {
                                    dialogEntry = FileEntry(
                                        archiveFile!!, false,
                                        archiveFile!!.length(),
                                        archiveFile!!.lastModified(), null
                                    )
                                    extractPassword = archivePassword
                                    extractOverwrite = ArchiveEngine.Overwrite.SKIP
                                    openDialog("extract")
                                }) { Text("Extract") }
                                TextButton(onClick = {
                                    busy = "Testing archive"
                                    scope.launch {
                                        val result = try {
                                            withContext(Dispatchers.IO) {
                                                ArchiveEngine.test(
                                                    archiveFile!!,
                                                    archivePassword.ifEmpty { null }
                                                )
                                            }
                                        } finally {
                                            busy = null
                                        }
                                        testReport = result
                                        testArchiveName = archiveFile!!.name
                                        openDialog("test-result")
                                    }
                                }) { Text("Test") }
                                TextButton(onClick = { archiveFile = null }) {
                                    Text("Close")
                                }
                            }
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                if (archiveEntries.isEmpty()) {
                                    item {
                                        Text(
                                            "Empty archive",
                                            color = MaterialTheme.colorScheme
                                                .onSurfaceVariant,
                                            modifier = Modifier.padding(16.dp)
                                        )
                                    }
                                }
                                itemsIndexed(
                                    archiveEntries,
                                    key = { index, entry -> "$index:${entry.path}" }
                                ) { _, entry ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (entry.isDirectory) {
                                            FolderWithEmblem(
                                                entry.path.substringAfterLast('/'),
                                                32.dp
                                            )
                                        } else {
                                            FilePackIcon(
                                                entry.path.substringAfterLast('/'),
                                                32.dp
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                entry.path,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                if (entry.isDirectory) {
                                                    "Folder"
                                                } else {
                                                    formatSize(entry.size)
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            entry.modified,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    safTree != null -> {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            if (safStack.isNotEmpty()) {
                                item {
                                    SafRow("..", true, 0L) {
                                        if (!safLoading) {
                                            safStack = safStack.dropLast(1)
                                        }
                                    }
                                }
                            }
                            if (safEntries.isEmpty() && !safLoading) {
                                item {
                                    Text(
                                        "Empty folder",
                                        color = MaterialTheme.colorScheme
                                            .onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                            items(safEntries, key = { it.documentId }) { entry ->
                                SafRow(entry.name, entry.isDirectory, entry.size) {
                                    if (entry.isDirectory && !safLoading) {
                                        safStack = safStack + (entry.documentId to entry.name)
                                    }
                                }
                            }
                        }
                    }
                    loading && entries.isEmpty() -> {
                        Text(
                            "Loading…",
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    entries.isEmpty() -> {
                        PullToRefreshBox(
                            isRefreshing = refreshing,
                            onRefresh = {
                                refreshing = true
                                scope.launch {
                                    refreshVolumes()
                                    loadEntries()
                                    refreshing = false
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            LazyColumn(modifier = Modifier.fillMaxSize()) {
                                item {
                                    Box(
                                        modifier = Modifier.fillParentMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            if (searchQuery.isNullOrBlank()) {
                                                "Empty folder"
                                            } else {
                                                "No matches"
                                            },
                                            color = MaterialTheme.colorScheme
                                                .onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    viewMode == ViewMode.GRID -> {
                        PullToRefreshBox(
                            isRefreshing = refreshing,
                            onRefresh = {
                                refreshing = true
                                scope.launch {
                                    refreshVolumes()
                                    loadEntries()
                                    refreshing = false
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        ) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(96.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(entries, key = { it.file.absolutePath }) { entry ->
                                EntryGridCell(
                                    entry = entry,
                                    selected = entry.file.absolutePath in selection,
                                    onIconClick = {
                                        selection = toggle(selection, entry)
                                    },
                                    onClick = {
                                        if (selection.isNotEmpty()) {
                                            selection = toggle(selection, entry)
                                        } else if (entry.isDirectory) {
                                            navigateTo(entry.file)
                                        } else {
                                            contextEntry = entry
                                        }
                                    },
                                    onLongClick = { contextEntry = entry }
                                )
                            }
                        }
                        }
                    }
                    else -> {
                        PullToRefreshBox(
                            isRefreshing = refreshing,
                            onRefresh = {
                                refreshing = true
                                scope.launch {
                                    refreshVolumes()
                                    loadEntries()
                                    refreshing = false
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        ) {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            if (searchQuery.isNullOrBlank() &&
                                currentDir.parentFile != null &&
                                volumes.none { it.path == currentDir.absolutePath }
                            ) {
                                item {
                                    ParentRow {
                                        currentDir.parentFile?.let { currentDir = it }
                                    }
                                }
                            }
                            items(entries, key = { it.file.absolutePath }) { entry ->
                                EntryRow(
                                    entry = entry,
                                    compact = viewMode == ViewMode.COMPACT,
                                    selected = entry.file.absolutePath in selection,
                                    showPath = !searchQuery.isNullOrBlank(),
                                    onIconClick = {
                                        selection = toggle(selection, entry)
                                    },
                                    onClick = {
                                        if (selection.isNotEmpty()) {
                                            selection = toggle(selection, entry)
                                        } else if (entry.isDirectory) {
                                            navigateTo(entry.file)
                                        } else {
                                            contextEntry = entry
                                        }
                                    },
                                    onLongClick = { contextEntry = entry },
                                    onMenuClick = { contextEntry = entry }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 76.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                            }
                        }
                        }
                    }
                }
            }
        }
    }

    contextEntry?.let { entry ->
        ModalBottomSheet(
            onDismissRequest = { contextEntry = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 4.dp)
                        .size(width = 40.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        )
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                ) {
                    if (entry.isDirectory) {
                        FolderWithEmblem(entry.name, 44.dp)
                    } else {
                        FilePackIcon(entry.name, 44.dp)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            entry.name,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            buildString {
                                append(
                                    when {
                                        entry.isDirectory -> "Folder \u2022 " +
                                            when (entry.childCount) {
                                                null -> ""
                                                0 -> "0 items \u2022 "
                                                1 -> "1 item \u2022 "
                                                else -> "${entry.childCount} items \u2022 "
                                            }
                                        else -> formatSize(entry.size) + " \u2022 "
                                    }
                                )
                                append(formatDate(entry.modified))
                            },
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                @Composable
                fun group(label: String, content: @Composable () -> Unit) {
                    MenuSectionLabel(label)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(vertical = 4.dp)
                    ) { content() }
                }

                @Composable
                fun item(
                    icon: ImageVector,
                    label: String,
                    danger: Boolean = false,
                    action: () -> Unit
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                contextEntry = null
                                action()
                            }
                            .padding(horizontal = 16.dp, vertical = 13.dp)
                    ) {
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = if (danger) {
                                Color(0xFFE57373)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.width(14.dp))
                        Text(
                            label,
                            fontSize = 16.sp,
                            color = if (danger) {
                                Color(0xFFE57373)
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }

                val isApk = !entry.isDirectory &&
                    entry.extension.equals("apk", true)
                val isArch = !entry.isDirectory && isArchive(entry.file)
                if (isApk || isArch || !entry.isDirectory) {
                    group(if (isArch && !isApk) "ARCHIVE" else "OPEN") {
                        if (isApk) {
                            item(PlayVector, "Install") { openFile(entry.file) }
                        }
                        if (!entry.isDirectory && !isArch && !isApk) {
                            item(PlayVector, "Open") { openFile(entry.file) }
                        }
                        if (isArch) {
                            item(EyeVector, "View") {
                                openArchive(
                                    entry.file,
                                    knownPassword(entry.file).ifEmpty { null }
                                )
                            }
                            item(ExtractVector, "Extract here") {
                                dialogEntry = entry
                                extractPassword = knownPassword(entry.file)
                                extractOverwrite = ArchiveEngine.Overwrite.SKIP
                                openDialog("extract")
                            }
                            item(ShieldVector, "Test") {
                                busy = "Testing archive"
                                val testPassword =
                                    knownPassword(entry.file).ifEmpty { null }
                                scope.launch {
                                    val result = try {
                                        withContext(Dispatchers.IO) {
                                            ArchiveEngine.test(
                                                entry.file, testPassword
                                            )
                                        }
                                    } finally {
                                        busy = null
                                    }
                                    testReport = result
                                    testArchiveName = entry.name
                                    openDialog("test-result")
                                }
                            }
                        }
                    }
                }
                group("COMPRESSION") {
                    item(DocumentVector, "Compress to *.zip") {
                        selection = setOf(entry.file.absolutePath)
                        dialogText = entry.name.substringBeforeLast('.')
                            .takeIf { it.any { c -> c != '.' } } ?: entry.name
                        createFormat = "zip"
                        createPassword = ""
                        createSplit = ""
                        createDeleteSources = false
                        openDialog("create-archive")
                    }
                    item(ArchiveVector, "Compress to *.7z") {
                        selection = setOf(entry.file.absolutePath)
                        dialogText = entry.name.substringBeforeLast('.')
                            .takeIf { it.any { c -> c != '.' } } ?: entry.name
                        createFormat = "7z"
                        createPassword = ""
                        createSplit = ""
                        createDeleteSources = false
                        openDialog("create-archive")
                    }
                    item(SortVector, "Compress...") {
                        selection = setOf(entry.file.absolutePath)
                        dialogText = entry.name.substringBeforeLast('.')
                            .takeIf { it.any { c -> c != '.' } } ?: entry.name
                        createPassword = ""
                        createSplit = ""
                        createDeleteSources = false
                        openDialog("create-archive")
                    }
                }
                group("ACTIONS") {
                    item(CopyVector, "Copy") {
                        clipboard = ClipboardState(listOf(entry), move = false)
                    }
                    item(CutVector, "Cut") {
                        clipboard = ClipboardState(listOf(entry), move = true)
                    }
                    item(Icons.Filled.Delete, "Delete", danger = true) {
                        selection = setOf(entry.file.absolutePath)
                        openDialog("delete")
                    }
                    item(PencilVector, "Rename") {
                        dialogEntry = entry
                        dialogText = entry.name
                        openDialog("rename")
                    }
                    if (!entry.isDirectory) {
                        item(ShareVector, "Share") { shareFiles(listOf(entry.file)) }
                    }
                }
                group("MORE") {
                    item(InfoVector, "Information") {
                        dialogEntry = entry
                        openDialog("info")
                    }
                    if (entry.isDirectory) {
                        item(Icons.Filled.Star, "Add to favorites") {
                            if (entry.file.absolutePath !in bookmarks) {
                                bookmarks = bookmarks + entry.file.absolutePath
                                prefs.bookmarks = bookmarks
                            }
                        }
                    }
                }
            }
        }
    }

    when (dialog) {
        "about" -> {
            SpringDialog(
                onDismissRequest = { closeDialog() },
                closing = dialogClosing,
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(28.dp),
                title = null,
                text = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            painter = painterResource(R.drawable.zwrap_logo),
                            contentDescription = null,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(18.dp))
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "ZWrap",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Archive Manager & File Explorer",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "A fast, modern, fully offline archive manager " +
                                "and file browser. Easily create and extract " +
                                "7z, zip, tar, rar, and more.",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(18.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Author",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text("AzeoLXC", fontWeight = FontWeight.SemiBold)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Version",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    com.azeolxc.zwrap.BuildConfig.VERSION_NAME +
                                        " (Build " +
                                        com.azeolxc.zwrap.BuildConfig.VERSION_CODE + ")",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "License",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text("Open Source", fontWeight = FontWeight.SemiBold)
                            }
                            Text(
                                "GPL-3.0",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                    )
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                                .clickable {
                                    runCatching {
                                        context.startActivity(
                                            Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse(
                                                    "https://github.com/AzeoLXC/ZWrap"
                                                )
                                            )
                                        )
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                ExternalVector,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("GitHub", fontSize = 13.sp)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { closeDialog() },
                        shape = CircleShape
                    ) { Text("OK") }
                }
            )
        }
        "settings" -> {
            SpringDialog(
                onDismissRequest = { closeDialog() },
                closing = dialogClosing,
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(24.dp),
                title = { Text("Settings") },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        SettingToggleRow(
                            MoonVector, "Dark theme",
                            "Use the dark color scheme", darkTheme
                        ) { onDarkThemeChange(it) }
                        SettingToggleRow(
                            EyeVector, "Show hidden files",
                            "Show dotfiles in listings", showHidden
                        ) {
                            showHidden = it
                            prefs.showHidden = it
                        }
                        SettingToggleRow(
                            ShieldVector, "Root access",
                            "Browse protected folders with su", rootEnabled
                        ) { toggleRoot() }
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                        MenuActionRow(InfoVector, "About ZWrap") { openDialog("about") }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { closeDialog() }) { Text("Close") }
                }
            )
        }
        "new-folder", "new-file" -> {
            val isFolder = dialog == "new-folder"
            NameDialog(
                title = if (isFolder) "New folder" else "New file",
                value = dialogText,
                onValueChange = { dialogText = it },
                onDismiss = { closeDialog() },
                closing = dialogClosing,
                onConfirm = {
                    val name = dialogText.trim()
                    val dir = currentDir
                    closeDialog()
                    if (name.isNotEmpty()) {
                        runOperation(
                            {
                                if (isFolder) {
                                    FileRepository.createFolder(dir, name)
                                } else {
                                    FileRepository.createFile(dir, name)
                                }
                            },
                            if (isFolder) "Folder created" else "File created"
                        )
                    }
                }
            )
        }
        "rename" -> {
            NameDialog(
                title = "Rename",
                value = dialogText,
                onValueChange = { dialogText = it },
                onDismiss = { closeDialog() },
                closing = dialogClosing,
                onConfirm = {
                    val entry = dialogEntry
                    val name = dialogText.trim()
                    closeDialog()
                    selection = emptySet()
                    if (entry != null && name.isNotEmpty()) {
                        runOperation({ FileRepository.rename(entry, name) }, "Renamed")
                    }
                }
            )
        }
        "delete" -> {
            SpringDialog(
                onDismissRequest = { closeDialog() },
                closing = dialogClosing,
                title = { Text("Delete ${selectedEntries.size} item(s)?") },
                text = { Text("This cannot be undone.") },
                confirmButton = {
                    Button(
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        onClick = {
                        val targets = selectedEntries
                        closeDialog()
                        selection = emptySet()
                        runOperation({ FileRepository.delete(targets) }, "Deleted")
                    }) { Text("Delete") }
                },
                dismissButton = {
                    TextButton(onClick = { closeDialog() }) { Text("Cancel") }
                }
            )
        }
        "info" -> {
            val entry = dialogEntry
            if (entry != null) {
                var rows by remember(entry.file.absolutePath) {
                    mutableStateOf<List<InfoRow>?>(null)
                }
                LaunchedEffect(entry.file.absolutePath) {
                    val job = currentCoroutineContext()[Job]
                    rows = withContext(Dispatchers.IO) {
                        detailedInfo(context, entry) {
                            job?.isActive == false
                        }
                    }
                }
                SpringDialog(
                    onDismissRequest = { closeDialog() },
                    closing = dialogClosing,
                    title = { Text(entry.name) },
                    text = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .padding(16.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            val current = rows
                            if (current == null) {
                                Text(
                                    "Reading details…",
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant
                                )
                            } else {
                                current.forEach { row ->
                                    Row {
                                        Text(
                                            row.label + ": ",
                                            color = MaterialTheme.colorScheme
                                                .onSurfaceVariant
                                        )
                                        if (row.label == "MD5") {
                                            SelectionContainer {
                                                Text(
                                                    row.value,
                                                    fontSize = 12.sp,
                                                    fontFamily = androidx.compose.ui
                                                        .text.font.FontFamily.Monospace,
                                                    maxLines = 1
                                                )
                                            }
                                        } else {
                                            Text(row.value)
                                        }
                                    }
                                }
                                Text(
                                    "Modified: ${formatDate(entry.modified)}",
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant
                                )
                                Text(
                                    entry.file.absolutePath,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant
                                )
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = { closeDialog() },
                            shape = CircleShape
                        ) { Text("Done") }
                    }
                )
            }
        }
        "archive-password" -> {
            SpringDialog(
                onDismissRequest = { closeDialog() },
                closing = dialogClosing,
                title = { Text("Archive password") },
                text = {
                    OutlinedTextField(
                        value = dialogText,
                        onValueChange = { dialogText = it },
                        label = { Text("Password") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(shape = CircleShape, onClick = {
                        val entry = dialogEntry
                        val password = dialogText
                        closeDialog()
                        if (entry != null) openArchive(entry.file, password)
                    }) { Text("Open") }
                },
                dismissButton = {
                    TextButton(onClick = { closeDialog() }) { Text("Cancel") }
                }
            )
        }
        "test-result" -> {
            val report = testReport
            if (report != null) {
                SpringDialog(
                    onDismissRequest = { closeDialog() },
                    closing = dialogClosing,
                    title = {
                        Column {
                            Text("Integrity test")
                            Text(
                                testArchiveName,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    },
                    text = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.verticalScroll(rememberScrollState())
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    if (report.success) "Passed" else "Failed",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (report.success) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    }
                                )
                                report.files?.let { Text("Files: $it") }
                                report.folders?.let { Text("Folders: $it") }
                                report.size?.let {
                                    Text("Extracted size: ${formatSize(it)}")
                                }
                                report.compressed?.let {
                                    Text("Archive size: ${formatSize(it)}")
                                }
                            }
                            if (!report.success && report.detail.isNotBlank()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(
                                            MaterialTheme.colorScheme
                                                .surfaceContainerHigh
                                        )
                                        .padding(16.dp)
                                ) {
                                    Text(
                                        report.detail,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme
                                            .onSurfaceVariant
                                    )
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = { closeDialog() },
                            shape = CircleShape
                        ) { Text("Done") }
                    }
                )
            }
        }
        "extract" -> {
            val entry = dialogEntry
            if (entry != null) {
                SpringDialog(
                    onDismissRequest = { closeDialog() },
                closing = dialogClosing,
                    title = {
                        Column {
                            Text("Extract archive")
                            Text(
                                entry.name,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    },
                    text = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .padding(16.dp)
                        ) {
                            OutlinedTextField(
                                value = extractPassword,
                                onValueChange = { extractPassword = it },
                                label = { Text("Password, if set") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                "Existing files",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ArchiveEngine.Overwrite.entries.forEach { mode ->
                                    FilterChip(
                                        selected = extractOverwrite == mode,
                                        onClick = { extractOverwrite = mode },
                                        label = { Text(mode.name.lowercase(Locale.ROOT).replaceFirstChar {
                                            it.uppercase(Locale.ROOT)
                                        }, maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        shape = CircleShape
                                    )
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                closeDialog()
                                selection = emptySet()
                                busy = "Extracting"
                                scope.launch {
                                    val result = try {
                                        withContext(Dispatchers.IO) {
                                            ArchiveEngine.extract(
                                                entry.file, currentDir,
                                                extractPassword.ifEmpty { null },
                                                extractOverwrite
                                            )
                                        }
                                    } finally {
                                        busy = null
                                    }
                                    loadEntries()
                                    refreshVolumes()
                                    launch {
                                        snackbar.showSnackbar(
                                            if (result.isSuccess) {
                                                "Extracted here"
                                            } else {
                                                result.exceptionOrNull()?.message
                                                    ?: "Extraction failed"
                                            }
                                        )
                                    }
                                }
                            }) { Text("Extract here") }
                            OutlinedButton(
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                closeDialog()
                                selection = emptySet()
                                busy = "Extracting"
                                val destination = File(
                                    currentDir,
                                    entry.name.substringBeforeLast('.')
                                        .takeIf { it.any { c -> c != '.' } } ?: entry.name
                                )
                                scope.launch {
                                    val result = try {
                                        withContext(Dispatchers.IO) {
                                            ArchiveEngine.extract(
                                                entry.file, destination,
                                                extractPassword.ifEmpty { null },
                                                extractOverwrite
                                            )
                                        }
                                    } finally {
                                        busy = null
                                    }
                                    loadEntries()
                                    refreshVolumes()
                                    launch {
                                        snackbar.showSnackbar(
                                            if (result.isSuccess) {
                                                "Extracted to ${destination.name}"
                                            } else {
                                                result.exceptionOrNull()?.message
                                                    ?: "Extraction failed"
                                            }
                                        )
                                    }
                                }
                            }) {
                                Text(
                                    "Extract to folder",
                                    maxLines = 1
                                )
                            }
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { closeDialog() }) { Text("Cancel") }
                    }
                )
            }
        }
        "create-archive" -> {
            SpringDialog(
                onDismissRequest = { closeDialog() },
                closing = dialogClosing,
                title = { Text("New archive") },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            .padding(16.dp)
                    ) {
                        OutlinedTextField(
                            value = dialogText,
                            onValueChange = { dialogText = it },
                            label = { Text("Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            if (selectedEntries.isNotEmpty()) {
                                "${selectedEntries.size} selected item(s) " +
                                    "will be archived"
                            } else {
                                "${entries.size} item(s) in this view " +
                                    "will be archived"
                            },
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (selectedEntries.isEmpty() &&
                            (!searchQuery.isNullOrBlank() ||
                                searchFilter != null || !showHidden)
                        ) {
                            Text(
                                "Hidden or filtered-out items in this " +
                                    "folder are not included",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant
                            )
                        }
                        Text(
                            "Format",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("7z", "zip", "tar", "gzip", "xz", "bzip2", "zstd")
                                .forEach { format ->
                                    FilterChip(
                                        selected = createFormat == format,
                                        onClick = { createFormat = format },
                                        label = { Text(format) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        shape = CircleShape
                                    )
                                }
                        }
                        Text(
                            "Compression level: $createLevel",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(0, 1, 5, 9).forEach { level ->
                                FilterChip(
                                    selected = createLevel == level,
                                    onClick = { createLevel = level },
                                    label = { Text(level.toString()) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    shape = CircleShape
                                )
                            }
                        }
                        if (createFormat == "7z" || createFormat == "zip") {
                        OutlinedTextField(
                            value = createPassword,
                            onValueChange = { createPassword = it },
                            label = { Text("Password (optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        }
                        if (createFormat == "7z") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Encrypt file names",
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = createEncryptHeaders &&
                                        createPassword.isNotEmpty(),
                                    onCheckedChange = { createEncryptHeaders = it },
                                    enabled = createPassword.isNotEmpty()
                                )
                            }
                        }
                        if (createFormat != "zstd") {
                        OutlinedTextField(
                            value = createSplit,
                            onValueChange = {
                                createSplit = it.filter { c -> c.isDigit() }
                            },
                            label = { Text("Split volume MB (optional)") },
                            supportingText = if (createSplit.isNotEmpty() &&
                                (createSplit.toIntOrNull() ?: 0) <= 0
                            ) {
                                { Text("Enter a whole number of MB") }
                            } else {
                                null
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Delete source files",
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = createDeleteSources,
                                onCheckedChange = { createDeleteSources = it }
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        shape = CircleShape,
                        onClick = {
                            val sources = when {
                                selectedEntries.isNotEmpty() ->
                                    selectedEntries.map { it.file }
                                selection.isEmpty() ->
                                    entries.map { it.file }
                                else -> emptyList()
                            }
                            val extension = when (createFormat) {
                                "gzip" -> "gz"
                                "bzip2" -> "bz2"
                                "zstd" -> "zst"
                                else -> createFormat
                            }
                            val output = File(
                                currentDir,
                                dialogText.trim() + "." + extension
                            )
                            closeDialog()
                            selection = emptySet()
                            busy = "Creating archive"
                            scope.launch {
                                val result = try {
                                    withContext(Dispatchers.IO) {
                                        ArchiveEngine.create(
                                            sources = sources,
                                            output = output,
                                            format = createFormat,
                                            level = createLevel,
                                            password = if (createFormat == "7z" ||
                                                createFormat == "zip"
                                            ) {
                                                createPassword.ifEmpty { null }
                                            } else {
                                                null
                                            },
                                            encryptHeaders = createEncryptHeaders,
                                            splitMegabytes = if (createFormat == "zstd") {
                                                null
                                            } else {
                                                createSplit.toIntOrNull()
                                            },
                                            deleteSources = createDeleteSources
                                        )
                                    }
                                } finally {
                                    busy = null
                                }
                                loadEntries()
                                refreshVolumes()
                                launch {
                                    snackbar.showSnackbar(
                                        if (result.isSuccess) {
                                            "Created " +
                                                (result.getOrNull()?.name
                                                    ?: output.name)
                                        } else {
                                            result.exceptionOrNull()?.message
                                                ?: "Archive creation failed"
                                        }
                                    )
                                }
                            }
                        },
                        enabled = dialogText.isNotBlank() &&
                            (createSplit.isEmpty() ||
                                (createSplit.toIntOrNull() ?: 0) > 0) &&
                            !dialogText.contains('/') &&
                            !dialogText.contains('\\') &&
                            (selectedEntries.isNotEmpty() ||
                                (selection.isEmpty() && entries.isNotEmpty()))
                    ) { Text("Create") }
                },
                dismissButton = {
                    TextButton(onClick = { closeDialog() }) { Text("Cancel") }
                }
            )
        }
    }
    if (busy != null) {
        SpringDialog(
            onDismissRequest = {},
            title = { Text(busy!!) },
            text = { Text("Working, please wait") },
            confirmButton = {}
        )
    }
}


private fun lineIcon(name: String, draw: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(
        name = name, defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).apply {
        path(
            stroke = androidx.compose.ui.graphics.SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) { draw() }
    }.build()

private val PhoneVector by lazy { lineIcon("Phone") {
        moveTo(7f, 3f); horizontalLineTo(17f); verticalLineTo(21f); horizontalLineTo(7f); close()
        moveTo(10.5f, 18f); horizontalLineTo(13.5f)
    }
}
private val SdCardVector by lazy { lineIcon("SdCard") {
        moveTo(7f, 3f); horizontalLineTo(14f); lineTo(18f, 7f); verticalLineTo(21f)
        horizontalLineTo(7f); close()
        moveTo(10f, 7f); verticalLineTo(11f); moveTo(13.5f, 7f); verticalLineTo(11f)
    }
}
private val TerminalVector by lazy { lineIcon("Terminal") {
        moveTo(3f, 5f); horizontalLineTo(21f); verticalLineTo(19f); horizontalLineTo(3f); close()
        moveTo(7f, 9.5f); lineTo(10.5f, 12f); lineTo(7f, 14.5f)
        moveTo(13f, 15f); horizontalLineTo(17f)
    }
}
private val DownloadVector by lazy { lineIcon("Download") {
        moveTo(12f, 4f); verticalLineTo(15f)
        moveTo(7f, 10.5f); lineTo(12f, 15.5f); lineTo(17f, 10.5f)
        moveTo(5f, 20f); horizontalLineTo(19f)
    }
}
private val DocumentVector by lazy { lineIcon("Document") {
        moveTo(7f, 3f); horizontalLineTo(14f); lineTo(18f, 7f); verticalLineTo(21f)
        horizontalLineTo(7f); close()
        moveTo(14f, 3f); verticalLineTo(7f); horizontalLineTo(18f)
        moveTo(10f, 12f); horizontalLineTo(15f); moveTo(10f, 16f); horizontalLineTo(15f)
    }
}
private val CameraVector by lazy { lineIcon("Camera") {
        moveTo(3f, 8f); horizontalLineTo(7f); lineTo(9f, 5.5f); horizontalLineTo(15f)
        lineTo(17f, 8f); horizontalLineTo(21f); verticalLineTo(19f); horizontalLineTo(3f); close()
        moveTo(9f, 13.5f); arcTo(3f, 3f, 0f, true, true, 15f, 13.5f)
        arcTo(3f, 3f, 0f, true, true, 9f, 13.5f)
    }
}
private val ImageVectorIcon by lazy { lineIcon("Image") {
        moveTo(3f, 5f); horizontalLineTo(21f); verticalLineTo(19f); horizontalLineTo(3f); close()
        moveTo(4f, 17f); lineTo(10f, 11f); lineTo(14f, 15f); lineTo(17f, 12.5f); lineTo(20f, 15.5f)
        moveTo(8f, 9f); horizontalLineTo(8.1f)
    }
}
private val MusicVector by lazy { lineIcon("Music") {
        moveTo(9f, 18f); verticalLineTo(6f); lineTo(19f, 4f); verticalLineTo(16f)
        moveTo(6.5f, 18f); arcTo(2.5f, 2.5f, 0f, true, true, 11.5f, 18f)
        arcTo(2.5f, 2.5f, 0f, true, true, 6.5f, 18f)
        moveTo(16.5f, 16f); arcTo(2.5f, 2.5f, 0f, true, true, 21.5f, 16f)
        arcTo(2.5f, 2.5f, 0f, true, true, 16.5f, 16f)
    }
}
private val MovieVector by lazy { lineIcon("Movie") {
        moveTo(3f, 5f); horizontalLineTo(21f); verticalLineTo(19f); horizontalLineTo(3f); close()
        moveTo(8f, 5f); verticalLineTo(19f); moveTo(16f, 5f); verticalLineTo(19f)
        moveTo(3f, 10f); horizontalLineTo(8f); moveTo(3f, 14f); horizontalLineTo(8f)
        moveTo(16f, 10f); horizontalLineTo(21f); moveTo(16f, 14f); horizontalLineTo(21f)
    }
}
private val ExternalVector by lazy { lineIcon("External") {
        moveTo(10f, 5f); horizontalLineTo(5f); verticalLineTo(19f); horizontalLineTo(19f)
        verticalLineTo(14f)
        moveTo(14f, 5f); horizontalLineTo(19f); verticalLineTo(10f)
        moveTo(19f, 5f); lineTo(11f, 13f)
    }
}
private val GearVector by lazy { lineIcon("Settings") {
        moveTo(4f, 7f); horizontalLineTo(13f)
        moveTo(17f, 7f); horizontalLineTo(20f)
        moveTo(15f, 4.8f); arcTo(2.2f, 2.2f, 0f, true, true, 15f, 9.2f)
        arcTo(2.2f, 2.2f, 0f, true, true, 15f, 4.8f)
        moveTo(4f, 12f); horizontalLineTo(7f)
        moveTo(11f, 12f); horizontalLineTo(20f)
        moveTo(9f, 9.8f); arcTo(2.2f, 2.2f, 0f, true, true, 9f, 14.2f)
        arcTo(2.2f, 2.2f, 0f, true, true, 9f, 9.8f)
        moveTo(4f, 17f); horizontalLineTo(13f)
        moveTo(17f, 17f); horizontalLineTo(20f)
        moveTo(15f, 14.8f); arcTo(2.2f, 2.2f, 0f, true, true, 15f, 19.2f)
        arcTo(2.2f, 2.2f, 0f, true, true, 15f, 14.8f)
    }
}
private val CopyVector by lazy { lineIcon("Copy") {
        moveTo(9f, 9f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(9f); close()
        moveTo(5f, 15f); horizontalLineTo(4f); verticalLineTo(4f); horizontalLineTo(15f); verticalLineTo(5f)
    }
}
private val CutVector by lazy { lineIcon("Cut") {
        moveTo(6f, 6f); arcTo(2.5f, 2.5f, 0f, true, true, 11f, 6f)
        arcTo(2.5f, 2.5f, 0f, true, true, 6f, 6f)
        moveTo(6f, 18f); arcTo(2.5f, 2.5f, 0f, true, true, 11f, 18f)
        arcTo(2.5f, 2.5f, 0f, true, true, 6f, 18f)
        moveTo(10f, 8f); lineTo(20f, 19f); moveTo(10f, 16f); lineTo(20f, 5f)
    }
}
private val PencilVector by lazy { lineIcon("Pencil") {
        moveTo(5f, 19f); lineTo(6.5f, 14.5f); lineTo(16f, 5f); lineTo(19f, 8f)
        lineTo(9.5f, 17.5f); close()
        moveTo(14.5f, 6.5f); lineTo(17.5f, 9.5f)
    }
}
private val InfoVector by lazy { lineIcon("Info") {
        moveTo(4f, 12f); arcTo(8f, 8f, 0f, true, true, 20f, 12f)
        arcTo(8f, 8f, 0f, true, true, 4f, 12f)
        moveTo(12f, 11f); verticalLineTo(16f); moveTo(12f, 7.5f); horizontalLineTo(12.1f)
    }
}
private val ArchiveVector by lazy { lineIcon("Archive") {
        moveTo(4f, 5f); horizontalLineTo(20f); verticalLineTo(9f); horizontalLineTo(4f); close()
        moveTo(6f, 9f); verticalLineTo(19f); horizontalLineTo(18f); verticalLineTo(9f)
        moveTo(10f, 13f); horizontalLineTo(14f)
    }
}
private val EyeVector by lazy { lineIcon("Eye") {
        moveTo(3f, 12f); curveTo(6f, 6f, 18f, 6f, 21f, 12f)
        curveTo(18f, 18f, 6f, 18f, 3f, 12f)
        moveTo(9.5f, 12f); arcTo(2.5f, 2.5f, 0f, true, true, 14.5f, 12f)
        arcTo(2.5f, 2.5f, 0f, true, true, 9.5f, 12f)
    }
}
private val ExtractVector by lazy { lineIcon("Extract") {
        moveTo(12f, 4f); verticalLineTo(14f)
        moveTo(7.5f, 9.5f); lineTo(12f, 14f); lineTo(16.5f, 9.5f)
        moveTo(4f, 17f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(4f); close()
    }
}
private val ShieldVector by lazy { lineIcon("Shield") {
        moveTo(12f, 3f); lineTo(19f, 5.5f); verticalLineTo(11f)
        curveTo(19f, 16f, 16f, 19.5f, 12f, 21f)
        curveTo(8f, 19.5f, 5f, 16f, 5f, 11f); verticalLineTo(5.5f); close()
        moveTo(9f, 12f); lineTo(11.2f, 14.2f); lineTo(15.5f, 9.8f)
    }
}
private val ShareVector by lazy { lineIcon("Share") {
        moveTo(12f, 15f); verticalLineTo(4f)
        moveTo(7.5f, 8f); lineTo(12f, 3.5f); lineTo(16.5f, 8f)
        moveTo(5f, 12f); horizontalLineTo(5f); verticalLineTo(20f); horizontalLineTo(19f)
        verticalLineTo(12f)
    }
}
private val SelectVector by lazy { lineIcon("Select") {
        moveTo(5f, 5f); horizontalLineTo(19f); verticalLineTo(19f); horizontalLineTo(5f); close()
        moveTo(8.5f, 12.5f); lineTo(11f, 15f); lineTo(15.5f, 9.5f)
    }
}
private val FolderPlusVector by lazy { lineIcon("FolderPlus") {
        moveTo(3f, 6f); horizontalLineTo(9f); lineTo(11f, 8f); horizontalLineTo(21f)
        verticalLineTo(18f); horizontalLineTo(3f); close()
        moveTo(12f, 11f); verticalLineTo(15f); moveTo(10f, 13f); horizontalLineTo(14f)
    }
}
private val FilePlusVector by lazy { lineIcon("FilePlus") {
        moveTo(7f, 3f); horizontalLineTo(14f); lineTo(18f, 7f); verticalLineTo(21f)
        horizontalLineTo(7f); close()
        moveTo(12.5f, 11f); verticalLineTo(16f); moveTo(10f, 13.5f); horizontalLineTo(15f)
    }
}
private val ExitVector by lazy { lineIcon("Exit") {
        moveTo(14f, 5f); horizontalLineTo(6f); verticalLineTo(19f); horizontalLineTo(14f)
        moveTo(11f, 12f); horizontalLineTo(20f)
        moveTo(16.5f, 8f); lineTo(20.5f, 12f); lineTo(16.5f, 16f)
    }
}
private val GridVector by lazy { lineIcon("Grid") {
        moveTo(4f, 4f); horizontalLineTo(10f); verticalLineTo(10f); horizontalLineTo(4f); close()
        moveTo(14f, 4f); horizontalLineTo(20f); verticalLineTo(10f); horizontalLineTo(14f); close()
        moveTo(4f, 14f); horizontalLineTo(10f); verticalLineTo(20f); horizontalLineTo(4f); close()
        moveTo(14f, 14f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(14f); close()
    }
}
private val SortVector by lazy { lineIcon("Sort") {
        moveTo(7f, 4f); verticalLineTo(17f)
        moveTo(4f, 14f); lineTo(7f, 17.5f); lineTo(10f, 14f)
        moveTo(14f, 7f); horizontalLineTo(20f)
        moveTo(14f, 12f); horizontalLineTo(18f)
        moveTo(14f, 17f); horizontalLineTo(16f)
    }
}
private val RefreshVector by lazy { lineIcon("Refresh") {
        moveTo(20.5f, 4.5f); verticalLineTo(9.5f); horizontalLineTo(15.5f)
        moveTo(18.4f, 14.8f)
        arcTo(7.7f, 7.7f, 0f, true, true, 16.7f, 7f)
        lineTo(20.5f, 9.5f)
    }
}
private val CalendarVector by lazy { lineIcon("Calendar") {
        moveTo(4f, 6f); horizontalLineTo(20f); verticalLineTo(20f)
        horizontalLineTo(4f); close()
        moveTo(4f, 10f); horizontalLineTo(20f)
        moveTo(8f, 3f); verticalLineTo(7f); moveTo(16f, 3f); verticalLineTo(7f)
    }
}
private val DetailedVector by lazy { lineIcon("Detailed") {
        moveTo(8f, 6f); horizontalLineTo(20f)
        moveTo(8f, 12f); horizontalLineTo(20f)
        moveTo(8f, 18f); horizontalLineTo(20f)
        moveTo(4f, 6f); horizontalLineTo(4.1f)
        moveTo(4f, 12f); horizontalLineTo(4.1f)
        moveTo(4f, 18f); horizontalLineTo(4.1f)
    }
}
private val CompactVector by lazy { lineIcon("Compact") {
        moveTo(4f, 6f); horizontalLineTo(20f)
        moveTo(4f, 10f); horizontalLineTo(20f)
        moveTo(4f, 14f); horizontalLineTo(20f)
        moveTo(4f, 18f); horizontalLineTo(20f)
    }
}
private val BookmarkVector by lazy { lineIcon("Bookmark") {
        moveTo(7f, 4f); horizontalLineTo(17f); verticalLineTo(20f)
        lineTo(12f, 16f); lineTo(7f, 20f); close()
    }
}
private val MoonVector by lazy { lineIcon("Moon") {
        moveTo(20f, 13.5f)
        arcTo(8f, 8f, 0f, true, true, 10.5f, 4f)
        arcTo(6.5f, 6.5f, 0f, false, false, 20f, 13.5f)
        close()
    }
}
private val StorageVector by lazy { lineIcon("Storage") {
        moveTo(4f, 6f); horizontalLineTo(20f); verticalLineTo(18f); horizontalLineTo(4f); close()
        moveTo(4f, 12f); horizontalLineTo(20f)
        moveTo(7f, 9f); horizontalLineTo(7.1f); moveTo(7f, 15f); horizontalLineTo(7.1f)
    }
}
private val AndroidVector by lazy { lineIcon("Android") {
        moveTo(6f, 10f); horizontalLineTo(18f); verticalLineTo(18f); horizontalLineTo(6f); close()
        moveTo(8f, 10f); curveTo(8f, 6f, 16f, 6f, 16f, 10f)
        moveTo(9.5f, 8f); horizontalLineTo(9.6f); moveTo(14.5f, 8f); horizontalLineTo(14.6f)
        moveTo(4.5f, 11f); verticalLineTo(16f); moveTo(19.5f, 11f); verticalLineTo(16f)
    }
}
private val PlayVector by lazy { lineIcon("Play") {
        moveTo(8f, 5f); lineTo(19f, 12f); lineTo(8f, 19f); close()
    }
}

private val FolderVector: ImageVector by lazy {
    ImageVector.Builder(
        name = "Folder", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).apply {
        path(fill = androidx.compose.ui.graphics.SolidColor(Color.Black)) {
            moveTo(3f, 5f)
            horizontalLineTo(9f)
            lineTo(11f, 7f)
            horizontalLineTo(21f)
            verticalLineTo(19f)
            horizontalLineTo(3f)
            close()
        }
    }.build()
}


private fun toggle(selection: Set<String>, entry: FileEntry): Set<String> {
    val path = entry.file.absolutePath
    return if (path in selection) selection - path else selection + path
}



@Composable
private fun SpringDialog(
    onDismissRequest: () -> Unit,
    closing: Boolean = false,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(28.dp),
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    confirmButton: @Composable () -> Unit = {},
    dismissButton: (@Composable () -> Unit)? = null
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    LaunchedEffect(closing) { shown = !closing }
    Dialog(onDismissRequest = onDismissRequest) {
        AnimatedVisibility(
            visible = shown,
            enter = fadeIn(tween(160)) + scaleIn(
                spring(dampingRatio = 0.75f, stiffness = 360f),
                initialScale = 0.88f
            ) + slideInVertically(
                spring(dampingRatio = 0.75f, stiffness = 360f)
            ) { it / 8 },
            exit = fadeOut(tween(120)) + scaleOut(tween(140), targetScale = 0.94f)
        ) {
            Surface(
                shape = shape,
                color = containerColor,
                shadowElevation = 16.dp,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                ),
                modifier = Modifier.fillMaxWidth().then(
                    if (closing) {
                        Modifier.pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Initial)
                                        .changes.forEach { it.consume() }
                                }
                            }
                        }
                    } else {
                        Modifier
                    }
                )
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    if (title != null) {
                        androidx.compose.runtime.CompositionLocalProvider(
                            androidx.compose.material3.LocalTextStyle provides
                                MaterialTheme.typography.titleLarge
                        ) { title() }
                        Spacer(Modifier.height(12.dp))
                    }
                    if (text != null) {
                        androidx.compose.runtime.CompositionLocalProvider(
                            androidx.compose.material3.LocalTextStyle provides
                                MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant
                                )
                        ) { text() }
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (dismissButton != null) dismissButton()
                        confirmButton()
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuSectionLabel(text: String) {
    Text(
        text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
    )
}

@Composable
private fun SelectionAction(
    icon: ImageVector,
    label: String,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val color = if (danger) {
        Color(0xFFE57373)
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                RoundedCornerShape(20.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 8.dp)
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (danger) color else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(label, fontSize = 11.5.sp, color = color, maxLines = 1)
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    label: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                label,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                subtitle,
                fontSize = 12.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun MenuActionRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .height(42.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(label)
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 24.dp, top = 20.dp, bottom = 8.dp)
    )
}

@Composable
private fun DrawerRow(
    icon: ImageVector,
    label: String,
    sublabel: String? = null,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                } else {
                    Color.Transparent
                }
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 11.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column {
            Text(
                label,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (sublabel != null) {
                Text(
                    sublabel,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}



@Composable
private fun FabPill(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (label == "New Folder") {
                Color(0xFFF5A83D)
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(label, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun FolderWithEmblem(name: String, size: androidx.compose.ui.unit.Dp) {
    Image(
        painter = painterResource(
            ZWrapIconResolver.resolveFolder(name).drawableRes
        ),
        contentDescription = null,
        modifier = Modifier.size(size)
    )
}

@Composable
private fun FilePackIcon(name: String, size: androidx.compose.ui.unit.Dp) {
    Image(
        painter = painterResource(
            ZWrapIconResolver.resolveFile(name).drawableRes
        ),
        contentDescription = null,
        modifier = Modifier.size(size)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EntryRow(
    entry: FileEntry,
    compact: Boolean,
    selected: Boolean,
    showPath: Boolean,
    onIconClick: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMenuClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    Color.Transparent
                }
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 8.dp, vertical = if (compact) 3.dp else 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clickable { onIconClick() },
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary
                )
            } else if (entry.isDirectory) {
                FolderWithEmblem(entry.name, 44.dp)
            } else {
                FilePackIcon(entry.name, 44.dp)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                entry.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 16.sp
            )
            if (!compact) {
                Text(
                    buildString {
                        append(
                            when {
                                showPath -> entry.file.parent ?: ""
                                entry.isDirectory -> when (entry.childCount) {
                                    null -> "Folder"
                                    0 -> "Empty"
                                    1 -> "1 item"
                                    else -> "${entry.childCount} items"
                                }
                                else -> formatSize(entry.size)
                            }
                        )
                        append(" \u2022 ")
                        append(formatDate(entry.modified))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(onClick = onMenuClick) {
            Text(
                "\u2026",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EntryGridCell(
    entry: FileEntry,
    selected: Boolean,
    onIconClick: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    Color.Transparent
                }
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clickable { onIconClick() },
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(Icons.Filled.Check, contentDescription = "Selected")
            } else if (entry.isDirectory) {
                FolderWithEmblem(entry.name, 44.dp)
            } else {
                FilePackIcon(entry.name, 44.dp)
            }
        }
        Text(
            entry.name,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ParentRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(56.dp), contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(R.drawable.ic_folder_default),
                contentDescription = "Up",
                modifier = Modifier.size(48.dp)
            )
            Text(
                "↑",
                color = Color(0xFF2E7D32),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Text("..", fontSize = 17.sp)
    }
}

@Composable
private fun SafRow(name: String, isDirectory: Boolean, size: Long, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isDirectory) {
            FolderWithEmblem(name, 36.dp)
        } else {
            FilePackIcon(name, 36.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!isDirectory) {
                Text(
                    formatSize(size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun NameDialog(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    closing: Boolean = false
) {
    SpringDialog(
        onDismissRequest = onDismiss,
        closing = closing,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = value.isNotBlank(),
                shape = CircleShape
            ) { Text("OK") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

