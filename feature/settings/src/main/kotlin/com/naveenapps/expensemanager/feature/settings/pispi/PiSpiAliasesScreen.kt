package com.naveenapps.expensemanager.feature.settings.pispi

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var editing by remember { mutableStateOf<PiSpiAlias?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<PiSpiAlias?>(null) }
    var qrAlias by remember { mutableStateOf<PiSpiAlias?>(null) }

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
                            contentDescription = "Logo PI-SPI",
                            modifier = Modifier.size(28.dp),
                        )
                        Text("Mes alias PI-SPI", color = androidx.compose.ui.graphics.Color(0xFF4A3020))
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { viewModel.close() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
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
                Icon(Icons.Default.Add, contentDescription = "Ajouter un alias")
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.aliases.isEmpty()) {
                item {
                    Text(
                        "Aucun alias enregistré. Ajoute tes coordonnées PI-SPI pour les retrouver et les partager facilement.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(state.aliases, key = { it.id }) { alias ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color(0xFFFFF8E8)),
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(alias.displayName, style = MaterialTheme.typography.titleMedium, color = androidx.compose.ui.graphics.Color(0xFF3D2A1E))
                                Text(alias.institutionName, style = MaterialTheme.typography.bodySmall, color = androidx.compose.ui.graphics.Color(0xFF80664F))
                            }
                            Row {
                                IconButton(onClick = { editing = alias; showEditor = true }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Modifier")
                                }
                                IconButton(onClick = { deleting = alias }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Supprimer")
                                }
                            }
                        }
                        Text("Téléphone : ${alias.phone}", style = MaterialTheme.typography.bodyMedium)
                        Text("Alias PI-SPI : ${alias.shid}", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { clipboard.setText(AnnotatedString(alias.shid)) }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Copier l’alias")
                            }
                            TextButton(onClick = {
                                val message = "Coordonnées PI-SPI\nOpérateur : ${alias.institutionName}\nTéléphone : ${alias.phone}\nAlias : ${alias.shid}"
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, message)
                                }
                                context.startActivity(Intent.createChooser(send, "Partager les coordonnées PI-SPI"))
                            }) {
                                Icon(Icons.Default.IosShare, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Partager")
                            }
                            TextButton(enabled = PiSpiQrCode.isValidShid(alias.shid), onClick = { qrAlias = alias }) {
                                Text("▦", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text("QR")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        AliasEditorDialog(
            initial = editing,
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
    qrAlias?.let { alias ->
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
        AlertDialog(
            onDismissRequest = { qrAlias = null },
            title = { Text("QR PI-SPI") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "QR Code PI-SPI contenant uniquement le SHID",
                            modifier = Modifier.size(240.dp),
                        )
                    } else {
                        Text("Impossible de générer le QR : vérifie le format du SHID.")
                    }
                    Text(alias.shid, style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Ce QR contient uniquement l’adresse SHID, jamais le numéro de téléphone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = { TextButton(onClick = { qrAlias = null }) { Text("Fermer") } },
        )
    }
    deleting?.let { alias ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Supprimer cet alias ?") },
            text = { Text("« ${alias.displayName} » sera supprimé de tes alias PI-SPI.") },
            confirmButton = {
                TextButton(onClick = { viewModel.delete(alias.id); deleting = null }) { Text("Supprimer") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Annuler") } },
        )
    }
}

@Composable
private fun AliasEditorDialog(
    initial: PiSpiAlias?,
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nouvel alias PI-SPI" else "Modifier l’alias") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(displayName, { displayName = it }, label = { Text("Nom personnalisé") }, singleLine = true)
                OutlinedTextField(
                    value = selected?.name.orEmpty(),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Établissement / opérateur") },
                    trailingIcon = { Icon(Icons.Default.Search, contentDescription = "Choisir un établissement") },
                    modifier = Modifier.fillMaxWidth().clickable {
                        keyboardController?.hide()
                        showInstitutionPicker = true
                    },
                    singleLine = true,
                )
                OutlinedTextField(phone, { phone = it }, label = { Text("Téléphone associé") }, singleLine = true)
                OutlinedTextField(
                    shid,
                    { shid = it },
                    label = { Text("Alias PI-SPI (SHID)") },
                    supportingText = { Text("Format UUID v4 · 36 caractères") },
                    isError = shid.isNotBlank() && !PiSpiQrCode.isValidShid(shid.trim()),
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = displayName.isNotBlank() && selected != null && phone.isNotBlank() && PiSpiQrCode.isValidShid(shid.trim()),
                onClick = { selected?.let { onSave(displayName, it, phone, shid) } },
            ) { Text("Enregistrer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Choisir un établissement")
                Text(
                    "${matches.size} établissement(s) disponible(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Rechercher un établissement") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                )
                if (groupedMatches.isEmpty()) {
                    Text(
                        "Aucun établissement trouvé.",
                        modifier = Modifier.padding(vertical = 20.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 390.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        groupedMatches.forEach { (category, institutions) ->
                            item(key = "header-$category") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp, bottom = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                ) {
                                    Text(
                                        when (category) {
                                            "Banque" -> "BANQUES"
                                            "Mobile Money / Fintech" -> "MOBILE MONEY & FINTECH"
                                            else -> "MICROFINANCE & AUTRES"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        institutions.size.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            items(institutions, key = { it.id }) { institution ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelect(institution) }
                                        .padding(vertical = 7.dp, horizontal = 3.dp),
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    InstitutionLogoFallback(institution)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            institution.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        Text(
                                            institution.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.outline,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fermer") } },
    )
}

@Composable
private fun InstitutionLogoFallback(institution: PiSpiInstitution) {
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
        modifier = Modifier.size(42.dp),
        shape = CircleShape,
        color = background,
    ) {
        Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
            Text(
                initials,
                color = foreground,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
            )
        }
    }
}
