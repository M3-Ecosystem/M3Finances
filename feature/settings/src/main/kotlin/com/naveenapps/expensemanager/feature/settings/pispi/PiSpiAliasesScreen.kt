package com.naveenapps.expensemanager.feature.settings.pispi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import java.text.DateFormat
import java.util.Date
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import androidx.core.content.ContextCompat
import com.naveenapps.expensemanager.core.model.PiSpiAlias
import com.naveenapps.expensemanager.feature.settings.R
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

private data class PiSpiInstitution(
    val id: String,
    val name: String,
    val category: String,
)

private val piSpiInstitutions = listOf(
    "AFG Bank", "Afrika Banque", "Afriland First Bank", "Banque Atlantique", "BDU", "BGFI Bank",
    "BHCI", "BICICI", "BMS", "BNI", "BOA", "Bridge Bank", "BSIC", "Coris Bank", "Ecobank",
    "Guaranty Trust Bank", "Mansa Bank", "NSIA Banque", "Orabank", "Orange Bank Africa", "SIB",
    "Société Générale Côte d’Ivoire", "Standard Chartered Bank", "UBA", "Versus Bank Côte d’Ivoire",
).map { PiSpiInstitution(it.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-'), it, "Banque") } +
    listOf(
        "Connekt4", "Djamo", "Julaya", "Moov Money", "MTN Money", "Orange Money",
        "Paymetrust", "Sycapay", "Wave Côte d’Ivoire",
    ).map { PiSpiInstitution(it.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-'), it, "Mobile Money / Fintech") } +
    listOf("Touchpoint Financial Services", "Baobab", "Cofina", "Finelle")
        .map { PiSpiInstitution(it.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-'), it, "Microfinance / Autres") }

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun PiSpiAliasesScreen(
    viewModel: PiSpiAliasesViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val listState = rememberLazyListState()
    val dragScope = rememberCoroutineScope()
    var orderedAliases by remember { mutableStateOf(state.aliases) }
    LaunchedEffect(state.aliases) { orderedAliases = state.aliases }
    val latestAliases by rememberUpdatedState(orderedAliases)
    var draggingAliasId by remember { mutableStateOf<String?>(null) }
    var dragPointerY by remember { mutableStateOf(0f) }
    var dragPointerOffset by remember { mutableStateOf(0f) }
    var dragTranslationY by remember { mutableStateOf(0f) }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var editing by remember { mutableStateOf<PiSpiAlias?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<PiSpiAlias?>(null) }
    var detailsAlias by remember { mutableStateOf<PiSpiAlias?>(null) }
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val cardColor = if (isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFFFF8E8)
    val strongText = if (isDark) MaterialTheme.colorScheme.onSurface else Color(0xFF3D2A1E)
    val softText = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF80664F)
    val shareChooserTitle = stringResource(R.string.pispi_share_chooser)
    var aliasQuery by remember { mutableStateOf("") }
    val filteredAliases = remember(orderedAliases, aliasQuery) {
        val query = aliasQuery.trim()
        if (query.isEmpty()) orderedAliases else orderedAliases.filter { alias ->
            alias.displayName.contains(query, ignoreCase = true) ||
                alias.institutionName.contains(query, ignoreCase = true) ||
                alias.phone.contains(query, ignoreCase = true) ||
                alias.shid.contains(query, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.pi_spi_logo),
                            contentDescription = stringResource(R.string.pispi_logo_desc),
                            modifier = Modifier.size(28.dp),
                        )
                        Text(
                            stringResource(R.string.pi_spi_aliases),
                            color = if (isDark) MaterialTheme.colorScheme.onSurface else Color(0xFF4A3020),
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.close() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.pispi_back))
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showEditor = true },
                containerColor = androidx.compose.ui.graphics.Color(0xFFF4B900),
                contentColor = androidx.compose.ui.graphics.Color(0xFF3D2A1E),
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.pispi_add))
            }
        },
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.aliases.isNotEmpty()) {
                item {
                    OutlinedTextField(
                        value = aliasQuery,
                        onValueChange = { aliasQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(stringResource(R.string.pispi_search_aliases)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                    )
                }
            }
            if (filteredAliases.isEmpty()) {
                item {
                    Text(
                        stringResource(
                            if (state.aliases.isEmpty()) R.string.pispi_empty else R.string.pispi_alias_no_result,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(filteredAliases, key = { it.id }) { alias ->
                val institution = remember(alias.institutionId, alias.institutionName, alias.institutionCategory) {
                    PiSpiInstitution(alias.institutionId, alias.institutionName, alias.institutionCategory)
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationY = if (draggingAliasId == alias.id) dragTranslationY else 0f
                            shadowElevation = if (draggingAliasId == alias.id) 12.dp.toPx() else 0f
                        }
                        .zIndex(if (draggingAliasId == alias.id) 1f else 0f)
                        .pointerInput(alias.id, aliasQuery) {
                            if (aliasQuery.isBlank()) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { offset ->
                                        if (!alias.isPrimary || latestAliases.none { it.isPrimary }) {
                                            val itemInfo = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == alias.id }
                                            if (itemInfo != null) {
                                                draggingAliasId = alias.id
                                                dragPointerOffset = offset.y
                                                dragPointerY = itemInfo.offset + offset.y
                                                dragTranslationY = 0f
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        if (draggingAliasId != null) {
                                            viewModel.setAliasOrder(latestAliases.map { it.id })
                                        }
                                        draggingAliasId = null
                                        dragTranslationY = 0f
                                    },
                                    onDragCancel = {
                                        if (draggingAliasId != null) {
                                            viewModel.setAliasOrder(latestAliases.map { it.id })
                                        }
                                        draggingAliasId = null
                                        dragTranslationY = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        if (draggingAliasId == alias.id) {
                                            change.consume()
                                            dragPointerY += dragAmount.y
                                            val viewport = listState.layoutInfo
                                            val edgeZone = 72f
                                            when {
                                                dragPointerY < viewport.viewportStartOffset + edgeZone ->
                                                    dragScope.launch { listState.scrollBy(-18f) }
                                                dragPointerY > viewport.viewportEndOffset - edgeZone ->
                                                    dragScope.launch { listState.scrollBy(18f) }
                                            }
                                            val visibleItems = listState.layoutInfo.visibleItemsInfo
                                            val target = visibleItems.firstOrNull { info ->
                                                info.key != alias.id &&
                                                    dragPointerY >= info.offset &&
                                                    dragPointerY <= info.offset + info.size &&
                                                    latestAliases.any { it.id == info.key }
                                            }
                                            val fromIndex = latestAliases.indexOfFirst { it.id == alias.id }
                                            val toIndex = target?.let { info ->
                                                latestAliases.indexOfFirst { it.id == info.key }
                                            } ?: -1
                                            val pinnedCount = if (latestAliases.firstOrNull()?.isPrimary == true) 1 else 0
                                            if (fromIndex >= pinnedCount && toIndex >= pinnedCount && fromIndex != toIndex) {
                                                orderedAliases = latestAliases.toMutableList().apply {
                                                    add(toIndex, removeAt(fromIndex))
                                                }
                                            }
                                            val ownInfo = visibleItems.firstOrNull { it.key == alias.id }
                                            if (ownInfo != null) {
                                                dragTranslationY = dragPointerY - (ownInfo.offset + dragPointerOffset)
                                            }
                                        }
                                    },
                                )
                            }
                        }
                        .clickable { if (draggingAliasId == null) detailsAlias = alias },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardColor, contentColor = strongText),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        InstitutionLogo(institution, size = 48.dp)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Row(
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    alias.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = strongText,
                                    maxLines = 1,
                                )
                                IconButton(
                                    onClick = { if (!alias.isPrimary) viewModel.setPrimary(alias.id) },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = if (alias.isPrimary) Icons.Default.Star else Icons.Outlined.StarBorder,
                                        contentDescription = stringResource(R.string.pispi_primary),
                                        tint = if (alias.isPrimary) Color(0xFFD69E00) else softText,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Text(
                                alias.institutionName,
                                style = MaterialTheme.typography.bodySmall,
                                color = softText,
                                maxLines = 1,
                            )
                            if (alias.phone.isNotBlank()) {
                                Text(
                                    "•••• •• " + alias.phone.takeLast(2),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = softText,
                                )
                            }
                        }
                        Icon(
                            Icons.Default.DragHandle,
                            contentDescription = null,
                            tint = softText.copy(alpha = 0.65f),
                        )
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = softText,
                        )
                    }
                }
            }
        }
    }

    detailsAlias?.let { alias ->
        val detailsShareMessage = stringResource(
            R.string.pispi_share_message,
            alias.institutionName,
            alias.phone,
            alias.shid,
        )
        AliasDetailsDialog(
            alias = alias,
            onDismiss = { detailsAlias = null },
            onCopy = { clipboard.setText(AnnotatedString(alias.shid)) },
            onShare = {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, detailsShareMessage)
                }
                context.startActivity(Intent.createChooser(send, shareChooserTitle))
            },
            onEdit = {
                detailsAlias = null
                editing = alias
                showEditor = true
            },
            onDelete = {
                detailsAlias = null
                deleting = alias
            },
        )
    }

    if (showEditor) {
        AliasEditorDialog(
            initial = editing,
            existingShids = state.aliases
                .filter { it.id != editing?.id }
                .map { it.shid.trim().lowercase() }
                .toSet(),
            onDismiss = { showEditor = false },
            onSave = { name, institution, phone, shid ->
                viewModel.save(
                    id = editing?.id,
                    displayName = name,
                    institutionId = institution.id,
                    institutionName = institution.name,
                    institutionCategory = institution.category,
                    phone = phone,
                    shid = shid,
                )
                showEditor = false
            },
        )
    }
    deleting?.let { alias ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.pispi_delete_title)) },
            text = { Text(stringResource(R.string.pispi_delete_text, alias.displayName)) },
            confirmButton = {
                TextButton(onClick = { viewModel.delete(alias.id); deleting = null }) { Text(stringResource(R.string.pispi_delete)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.pispi_cancel)) } },
        )
    }
}

@Composable
private fun AliasDetailsDialog(
    alias: PiSpiAlias,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val logoBitmap = remember {
        ContextCompat.getDrawable(context, R.drawable.pi_spi_logo)?.let { drawable ->
            val width = drawable.intrinsicWidth.coerceAtLeast(1)
            val height = drawable.intrinsicHeight.coerceAtLeast(1)
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bitmap ->
                val canvas = Canvas(bitmap)
                drawable.setBounds(0, 0, width, height)
                drawable.draw(canvas)
            }
        }
    }
    val qrBitmap = remember(alias.id, alias.shid, logoBitmap) {
        runCatching { PiSpiQrCode.createBitmap(alias.shid, logo = logoBitmap) }.getOrNull()
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 20.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.pispi_back))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.pispi_details_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text(alias.displayName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (alias.isPrimary) {
                        Icon(Icons.Default.Star, contentDescription = stringResource(R.string.pispi_primary), tint = Color(0xFFD69E00))
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(R.string.pispi_details_institution), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(alias.institutionName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                            Text(alias.institutionCategory, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(R.string.pispi_details_phone), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(alias.phone.ifBlank { "—" }, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(R.string.pispi_details_shid), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(alias.shid, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(R.string.pispi_details_created), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(alias.createdAt)), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(stringResource(R.string.pispi_details_qr), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                            if (qrBitmap != null) {
                                Image(bitmap = qrBitmap.asImageBitmap(), contentDescription = stringResource(R.string.pispi_qr_cd), modifier = Modifier.size(220.dp))
                            } else {
                                Text(stringResource(R.string.pispi_qr_error), color = MaterialTheme.colorScheme.error)
                            }
                            Text(stringResource(R.string.pispi_qr_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onCopy, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null)
                            Text(stringResource(R.string.pispi_copy))
                        }
                        TextButton(onClick = onShare, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.IosShare, contentDescription = null)
                            Text(stringResource(R.string.pispi_share))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Edit, contentDescription = null)
                            Text(stringResource(R.string.pispi_edit))
                        }
                        TextButton(onClick = onDelete, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Delete, contentDescription = null)
                            Text(stringResource(R.string.pispi_delete))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AliasEditorDialog(
    initial: PiSpiAlias?,
    existingShids: Set<String>,
    onDismiss: () -> Unit,
    onSave: (String, PiSpiInstitution, String, String) -> Unit,
) {
    var displayName by remember(initial) { mutableStateOf(initial?.displayName.orEmpty()) }
    var selected by remember(initial) {
        mutableStateOf(piSpiInstitutions.firstOrNull { it.id == initial?.institutionId })
    }
    var phone by remember(initial) { mutableStateOf(initial?.phone.orEmpty()) }
    var shid by remember(initial) { mutableStateOf(initial?.shid.orEmpty()) }
    var showInstitutionPicker by remember(initial) { mutableStateOf(false) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val shidDuplicate = shid.trim().lowercase() in existingShids

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (initial == null) R.string.pispi_new_title else R.string.pispi_edit_title))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(displayName, { displayName = it }, label = { Text(stringResource(R.string.pispi_field_name)) }, singleLine = true)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            keyboardController?.hide()
                            showInstitutionPicker = true
                        },
                ) {
                    OutlinedTextField(
                        value = selected?.name.orEmpty(),
                        onValueChange = {},
                        enabled = false,
                        label = { Text(stringResource(R.string.pispi_field_institution)) },
                        trailingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = stringResource(R.string.pispi_choose_institution),
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledBorderColor = MaterialTheme.colorScheme.outline,
                            disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledContainerColor = Color.Transparent,
                        ),
                    )
                }
                OutlinedTextField(phone, { phone = it }, label = { Text(stringResource(R.string.pispi_field_phone)) }, singleLine = true)
                OutlinedTextField(
                    shid,
                    { shid = it },
                    label = { Text(stringResource(R.string.pispi_field_shid)) },
                    supportingText = {
                        Text(
                            stringResource(
                                if (shidDuplicate) R.string.pispi_shid_duplicate else R.string.pispi_shid_hint,
                            ),
                        )
                    },
                    isError = shid.isNotBlank() && (!PiSpiQrCode.isValidShid(shid.trim()) || shidDuplicate),
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = displayName.isNotBlank() && selected != null && phone.isNotBlank() && PiSpiQrCode.isValidShid(shid.trim()) && !shidDuplicate,
                onClick = { selected?.let { onSave(displayName, it, phone, shid) } },
            ) { Text(stringResource(R.string.pispi_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.pispi_cancel)) } },
    )

    if (showInstitutionPicker) {
        InstitutionPickerDialog(
            onDismiss = { showInstitutionPicker = false },
            onSelect = { institution ->
                selected = institution
                keyboardController?.hide()
                showInstitutionPicker = false
            },
        )
    }
}

@Composable
private fun InstitutionPickerDialog(
    onDismiss: () -> Unit,
    onSelect: (PiSpiInstitution) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val categories = listOf("Banque", "Mobile Money / Fintech", "Microfinance / Autres")
    val matches = remember(query) {
        piSpiInstitutions.filter {
            it.name.contains(query.trim(), ignoreCase = true) ||
                it.category.contains(query.trim(), ignoreCase = true)
        }
    }
    val groupedMatches = remember(matches) {
        categories.mapNotNull { category ->
            matches.filter { it.category == category }
                .takeIf { it.isNotEmpty() }
                ?.let { category to it }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp)) {
                Text(
                    stringResource(R.string.pispi_dir_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    if (matches.size == 1) {
                        stringResource(R.string.pispi_count_one)
                    } else {
                        stringResource(R.string.pispi_count_many, matches.size)
                    },
                    modifier = Modifier.padding(top = 10.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    placeholder = {
                        Text(
                            stringResource(R.string.pispi_search),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                )
                if (groupedMatches.isEmpty()) {
                    Text(
                        stringResource(R.string.pispi_no_result),
                        modifier = Modifier.padding(vertical = 28.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    val lastId = groupedMatches.last().second.last().id
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        groupedMatches.forEach { (category, institutions) ->
                            item(key = "header-$category") {
                                Text(
                                    when (category) {
                                        "Banque" -> stringResource(R.string.pispi_section_banks)
                                        "Mobile Money / Fintech" -> stringResource(R.string.pispi_section_mobile)
                                        else -> stringResource(R.string.pispi_section_micro)
                                    },
                                    modifier = Modifier.padding(top = 20.dp, bottom = 6.dp),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                            items(institutions, key = { it.id }) { institution ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelect(institution) }
                                        .padding(vertical = 14.dp),
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    InstitutionLogo(institution)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            institution.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        Text(
                                            when (institution.category) {
                                                "Banque" -> stringResource(R.string.pispi_kind_bank)
                                                "Mobile Money / Fintech" -> stringResource(R.string.pispi_kind_mobile)
                                                else -> stringResource(R.string.pispi_kind_micro)
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (institution.id != lastId) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Applications installées dont on réutilise l'icône officielle (hors-ligne, pleine résolution).
private val installedAppPackages = mapOf(
    "Wave Côte d’Ivoire" to listOf("com.wave.personal"),
    "Djamo" to listOf("com.djamo.app"),
    "Moov Money" to listOf("ci.moovmoney.mmpayapi", "com.mobiblanc.moov.mymoov_ci"),
    "MTN Money" to listOf("mtnft.momo.consumer"),
    "Orange Money" to listOf("com.orange.myorange.oci"),
)

private fun loadInstalledAppIcon(
    context: android.content.Context,
    institution: PiSpiInstitution,
): androidx.compose.ui.graphics.ImageBitmap? {
    val packages = installedAppPackages[institution.name] ?: return null
    for (pkg in packages) {
        val drawable = runCatching { context.packageManager.getApplicationIcon(pkg) }.getOrNull() ?: continue
        val size = 192
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(Canvas(bitmap))
        return bitmap.asImageBitmap()
    }
    return null
}

@Composable
private fun InstitutionLogo(institution: PiSpiInstitution, size: androidx.compose.ui.unit.Dp = 44.dp) {
    val context = LocalContext.current
    val icon = remember(institution.id) { loadInstalledAppIcon(context, institution) }
    if (icon == null) {
        InstitutionLogoFallback(institution, size)
        return
    }
    Image(
        bitmap = icon,
        contentDescription = institution.name,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
    )
}

@Composable
private fun InstitutionLogoFallback(institution: PiSpiInstitution, size: androidx.compose.ui.unit.Dp = 44.dp) {
    val background = when (institution.category) {
        "Banque" -> Color(0xFFE8EEF8)
        "Mobile Money / Fintech" -> Color(0xFFE5F3EC)
        else -> Color(0xFFFFF0DA)
    }
    val foreground = when (institution.category) {
        "Banque" -> Color(0xFF315A91)
        "Mobile Money / Fintech" -> Color(0xFF24734B)
        else -> Color(0xFF98611F)
    }
    val initials = institution.name
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .take(2)

    Surface(
        modifier = Modifier.size(size),
        shape = RoundedCornerShape(14.dp),
        color = background,
    ) {
        Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
            Text(
                initials,
                color = foreground,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
            )
        }
    }
}
