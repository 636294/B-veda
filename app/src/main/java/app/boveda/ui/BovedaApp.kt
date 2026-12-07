package app.boveda.ui

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Note
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import app.boveda.model.ItemType
import app.boveda.model.VaultItem
import app.boveda.store.VaultStore
import app.boveda.util.PasswordGenerator
import app.boveda.util.Totp
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------------
// Navegacion sencilla basada en estado (sin libreria de navegacion).
// ---------------------------------------------------------------------------

private sealed interface Screen {
    data object List : Screen
    data class Detail(val itemId: String) : Screen
    data class Edit(val itemId: String?) : Screen
    data object Generator : Screen
}

@Composable
fun BovedaApp(store: VaultStore, lockSignal: State<Int>) {
    var sessionActive by remember { mutableStateOf(store.isUnlocked) }

    // Si MainActivity bloquea la boveda al pasar a segundo plano, volvemos
    // a la pantalla de desbloqueo.
    LaunchedEffect(lockSignal.value) {
        if (!store.isUnlocked) sessionActive = false
    }

    if (!sessionActive) {
        if (store.vaultExists()) {
            UnlockScreen(store = store, onUnlocked = { sessionActive = true })
        } else {
            CreateVaultScreen(store = store, onCreated = { sessionActive = true })
        }
    } else {
        VaultHome(
            store = store,
            onLock = {
                store.lock()
                sessionActive = false
            }
        )
    }
}

// ---------------------------------------------------------------------------
// Crear boveda / desbloquear
// ---------------------------------------------------------------------------

@Composable
private fun CreateVaultScreen(store: VaultStore, onCreated: () -> Unit) {
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Filled.Lock,
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(16.dp))
        Text("Bienvenido a Bóveda", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(8.dp))
        Text(
            "Crea tu contraseña maestra. Protege toda la bóveda: " +
                "si la olvidas, no hay forma de recuperar los datos.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
        PasswordField(
            value = password,
            onValueChange = { password = it; error = null },
            label = "Contraseña maestra"
        )
        Spacer(Modifier.height(12.dp))
        PasswordField(
            value = confirm,
            onValueChange = { confirm = it; error = null },
            label = "Repite la contraseña"
        )
        error?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = {
                when {
                    password.length < 8 ->
                        error = "Usa al menos 8 caracteres (recomendado: 14 o más)."
                    password != confirm ->
                        error = "Las contraseñas no coinciden."
                    else -> {
                        busy = true
                        val attempt = password.toCharArray()
                        Thread {
                            store.createVault(attempt)
                            busy = false
                            onCreated()
                        }.start()
                    }
                }
            },
            enabled = password.isNotEmpty() && confirm.isNotEmpty() && !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (busy) "Creando…" else "Crear bóveda")
        }
    }
}

@Composable
private fun UnlockScreen(store: VaultStore, onUnlocked: () -> Unit) {
    var password by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Filled.Lock,
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(16.dp))
        Text("Bóveda bloqueada", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(24.dp))
        PasswordField(
            value = password,
            onValueChange = { password = it; error = null },
            label = "Contraseña maestra"
        )
        error?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = {
                busy = true
                val attempt = password.toCharArray()
                Thread {
                    val ok = store.unlock(attempt)
                    busy = false
                    if (ok) onUnlocked() else error = "Contraseña incorrecta. Inténtalo de nuevo."
                }.start()
            },
            enabled = password.isNotEmpty() && !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (busy) "Comprobando…" else "Desbloquear")
        }
    }
}

@Composable
private fun PasswordField(value: String, onValueChange: (String) -> Unit, label: String) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None
        else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = if (visible) "Ocultar" else "Mostrar"
                )
            }
        },
        modifier = Modifier.fillMaxWidth()
    )
}

// ---------------------------------------------------------------------------
// Zona desbloqueada: lista, detalle, editor y generador
// ---------------------------------------------------------------------------

@Composable
private fun VaultHome(store: VaultStore, onLock: () -> Unit) {
    var screen by remember { mutableStateOf<Screen>(Screen.List) }
    var items by remember { mutableStateOf(store.items) }

    fun refresh() {
        items = store.items
    }

    when (val current = screen) {
        Screen.List -> VaultListScreen(
            items = items,
            onOpen = { screen = Screen.Detail(it) },
            onAdd = { screen = Screen.Edit(null) },
            onGenerator = { screen = Screen.Generator },
            onLock = onLock
        )

        is Screen.Detail -> {
            val item = items.firstOrNull { it.id == current.itemId }
            if (item == null) {
                LaunchedEffect(Unit) { screen = Screen.List }
            } else {
                ItemDetailScreen(
                    item = item,
                    onBack = { screen = Screen.List },
                    onEdit = { screen = Screen.Edit(item.id) },
                    onDelete = {
                        store.saveItems(items.filter { it.id != item.id })
                        refresh()
                        screen = Screen.List
                    }
                )
            }
        }

        is Screen.Edit -> ItemEditScreen(
            existing = current.itemId?.let { id -> items.firstOrNull { it.id == id } },
            onCancel = {
                screen = if (current.itemId == null) Screen.List
                else Screen.Detail(current.itemId)
            },
            onSave = { saved ->
                val newList = if (items.any { it.id == saved.id }) {
                    items.map { if (it.id == saved.id) saved else it }
                } else {
                    items + saved
                }
                store.saveItems(newList)
                refresh()
                screen = Screen.Detail(saved.id)
            }
        )

        Screen.Generator -> GeneratorScreen(onBack = { screen = Screen.List })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VaultListScreen(
    items: List<VaultItem>,
    onOpen: (String) -> Unit,
    onAdd: () -> Unit,
    onGenerator: () -> Unit,
    onLock: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(items, query) {
        items
            .filter {
                it.name.contains(query, ignoreCase = true) ||
                    it.username.contains(query, ignoreCase = true)
            }
            .sortedBy { it.name.lowercase() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bóveda") },
                actions = {
                    IconButton(onClick = onGenerator) {
                        Icon(Icons.Filled.VpnKey, contentDescription = "Generador de contraseñas")
                    }
                    IconButton(onClick = onLock) {
                        Icon(Icons.Filled.Lock, contentDescription = "Bloquear")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Filled.Add, contentDescription = "Añadir elemento")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Buscar en la bóveda") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
            if (filtered.isEmpty()) {
                Text(
                    text = if (items.isEmpty()) {
                        "Tu bóveda está vacía.\nPulsa + para añadir tu primer elemento."
                    } else {
                        "Sin resultados para «$query»."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn {
                    items(filtered, key = { it.id }) { item ->
                        ItemRow(item = item, onClick = { onOpen(item.id) })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemRow(item: VaultItem, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(iconForType(item.type), contentDescription = null)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(item.name, style = MaterialTheme.typography.titleMedium)
                val subtitle = when (item.type) {
                    ItemType.LOGIN -> item.username
                    ItemType.CARD -> item.number.filter { it.isDigit() }.takeLast(4)
                        .let { if (it.isNotEmpty()) "•••• $it" else "" }
                    ItemType.NOTE -> item.body.lineSequence().firstOrNull() ?: ""
                }
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun iconForType(type: ItemType): ImageVector = when (type) {
    ItemType.LOGIN -> Icons.Filled.Person
    ItemType.CARD -> Icons.Filled.CreditCard
    ItemType.NOTE -> Icons.Filled.Note
}

private fun labelForType(type: ItemType): String = when (type) {
    ItemType.LOGIN -> "Acceso"
    ItemType.CARD -> "Tarjeta"
    ItemType.NOTE -> "Nota segura"
}

// ---------------------------------------------------------------------------
// Detalle
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemDetailScreen(
    item: VaultItem,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(item.name) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Atrás")
                    }
                },
                actions = {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Filled.Edit, contentDescription = "Editar")
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Eliminar")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                labelForType(item.type),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            when (item.type) {
                ItemType.LOGIN -> {
                    if (item.username.isNotBlank()) {
                        FieldRow("Usuario", item.username, context)
                    }
                    if (item.password.isNotBlank()) {
                        FieldRow("Contraseña", item.password, context,
                            sensitive = true, maskable = true)
                    }
                    if (item.url.isNotBlank()) {
                        FieldRow("Sitio web", item.url, context)
                    }
                    if (item.totpSecret.isNotBlank()) {
                        TotpCard(secret = item.totpSecret, context = context)
                    }
                }
                ItemType.CARD -> {
                    if (item.holder.isNotBlank()) {
                        FieldRow("Titular", item.holder, context)
                    }
                    if (item.number.isNotBlank()) {
                        FieldRow("Número", item.number, context,
                            sensitive = true, maskable = true)
                    }
                    if (item.expiry.isNotBlank()) {
                        FieldRow("Caducidad", item.expiry, context)
                    }
                    if (item.cvv.isNotBlank()) {
                        FieldRow("CVV", item.cvv, context,
                            sensitive = true, maskable = true)
                    }
                }
                ItemType.NOTE -> {
                    if (item.body.isNotBlank()) {
                        FieldRow("Contenido", item.body, context, sensitive = true)
                    }
                }
            }
            if (item.notes.isNotBlank()) {
                FieldRow("Notas", item.notes, context)
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Eliminar elemento") },
            text = { Text("¿Seguro que quieres eliminar «${item.name}»? Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    onDelete()
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun FieldRow(
    label: String,
    value: String,
    context: Context,
    sensitive: Boolean = false,
    maskable: Boolean = false
) {
    var visible by remember { mutableStateOf(!maskable) }
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    if (visible) value else "••••••••",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            if (maskable) {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (visible) "Ocultar" else "Mostrar"
                    )
                }
            }
            IconButton(onClick = { copyToClipboard(context, label, value, sensitive) }) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Copiar $label")
            }
        }
    }
}

@Composable
private fun TotpCard(secret: String, context: Context) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(secret) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val code = Totp.generate(secret, now)
    val remaining = Totp.secondsRemaining(now)

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Código de verificación (TOTP)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    code?.let { it.chunked(3).joinToString(" ") } ?: "Secreto no válido",
                    style = MaterialTheme.typography.headlineMedium,
                    fontFamily = FontFamily.Monospace
                )
            }
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { remaining / 30f },
                    modifier = Modifier.size(46.dp)
                )
                Text("$remaining", style = MaterialTheme.typography.labelSmall)
            }
            IconButton(
                onClick = { code?.let { copyToClipboard(context, "TOTP", it, false) } },
                enabled = code != null
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Copiar código")
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Editor
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemEditScreen(
    existing: VaultItem?,
    onCancel: () -> Unit,
    onSave: (VaultItem) -> Unit
) {
    var type by remember { mutableStateOf(existing?.type ?: ItemType.LOGIN) }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var username by remember { mutableStateOf(existing?.username ?: "") }
    var password by remember { mutableStateOf(existing?.password ?: "") }
    var url by remember { mutableStateOf(existing?.url ?: "") }
    var totpSecret by remember { mutableStateOf(existing?.totpSecret ?: "") }
    var holder by remember { mutableStateOf(existing?.holder ?: "") }
    var number by remember { mutableStateOf(existing?.number ?: "") }
    var expiry by remember { mutableStateOf(existing?.expiry ?: "") }
    var cvv by remember { mutableStateOf(existing?.cvv ?: "") }
    var body by remember { mutableStateOf(existing?.body ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var nameError by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "Nuevo elemento" else "Editar elemento") },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Cancelar")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        if (name.isBlank()) {
                            nameError = true
                        } else {
                            val base = existing ?: VaultItem()
                            onSave(
                                base.copy(
                                    type = type,
                                    name = name.trim(),
                                    username = username,
                                    password = password,
                                    url = url,
                                    totpSecret = totpSecret,
                                    holder = holder,
                                    number = number,
                                    expiry = expiry,
                                    cvv = cvv,
                                    body = body,
                                    notes = notes,
                                    updatedAt = System.currentTimeMillis()
                                )
                            )
                        }
                    }) {
                        Icon(Icons.Filled.Check, contentDescription = "Guardar")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val types = listOf(ItemType.LOGIN, ItemType.CARD, ItemType.NOTE)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                types.forEachIndexed { index, t ->
                    SegmentedButton(
                        selected = type == t,
                        onClick = { type = t },
                        shape = SegmentedButtonDefaults.itemShape(index, types.size)
                    ) {
                        Text(labelForType(t))
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; nameError = false },
                label = { Text("Nombre *") },
                isError = nameError,
                supportingText = if (nameError) {
                    { Text("El nombre es obligatorio") }
                } else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            when (type) {
                ItemType.LOGIN -> {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Usuario / correo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    PasswordField(
                        value = password,
                        onValueChange = { password = it },
                        label = "Contraseña"
                    )
                    TextButton(
                        onClick = { password = PasswordGenerator.generate() }
                    ) {
                        Icon(Icons.Filled.VpnKey, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Generar contraseña segura")
                    }
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text("Sitio web") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = totpSecret,
                        onValueChange = { totpSecret = it },
                        label = { Text("Secreto TOTP (Base32, opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                ItemType.CARD -> {
                    OutlinedTextField(
                        value = holder,
                        onValueChange = { holder = it },
                        label = { Text("Titular") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = number,
                        onValueChange = { number = it },
                        label = { Text("Número de tarjeta") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = expiry,
                        onValueChange = { expiry = it },
                        label = { Text("Caducidad (MM/AA)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    PasswordField(
                        value = cvv,
                        onValueChange = { cvv = it },
                        label = "CVV"
                    )
                }
                ItemType.NOTE -> {
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Contenido de la nota") },
                        minLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notas") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Generador de contrasenas independiente
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GeneratorScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var length by remember { mutableIntStateOf(16) }
    var useLower by remember { mutableStateOf(true) }
    var useUpper by remember { mutableStateOf(true) }
    var useDigits by remember { mutableStateOf(true) }
    var useSymbols by remember { mutableStateOf(true) }
    var result by remember {
        mutableStateOf(PasswordGenerator.generate())
    }
    val anySet = useLower || useUpper || useDigits || useSymbols

    fun regenerate() {
        if (anySet) {
            result = PasswordGenerator.generate(
                length = length,
                useLower = useLower,
                useUpper = useUpper,
                useDigits = useDigits,
                useSymbols = useSymbols
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Generador de contraseñas") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Atrás")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    result,
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(16.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { regenerate() }, enabled = anySet) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Generar otra")
                }
                Button(
                    onClick = { copyToClipboard(context, "Contraseña generada", result, true) },
                    enabled = anySet
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Copiar")
                }
            }
            Text("Longitud: $length", style = MaterialTheme.typography.titleMedium)
            Slider(
                value = length.toFloat(),
                onValueChange = { length = it.toInt() },
                onValueChangeFinished = { regenerate() },
                valueRange = 8f..64f,
                steps = 55
            )
            GeneratorToggle("Minúsculas (a-z)", useLower) { useLower = it; }
            GeneratorToggle("Mayúsculas (A-Z)", useUpper) { useUpper = it }
            GeneratorToggle("Dígitos (0-9)", useDigits) { useDigits = it }
            GeneratorToggle("Símbolos (!@#…)", useSymbols) { useSymbols = it }
            if (!anySet) {
                Text(
                    "Activa al menos un conjunto de caracteres.",
                    color = MaterialTheme.colorScheme.error
                )
            }
            LaunchedEffect(length, useLower, useUpper, useDigits, useSymbols) {
                regenerate()
            }
        }
    }
}

@Composable
private fun GeneratorToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

// ---------------------------------------------------------------------------
// Utilidades
// ---------------------------------------------------------------------------

private fun copyToClipboard(context: Context, label: String, text: String, sensitive: Boolean) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(label, text)
    if (sensitive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        // Marca el contenido como sensible para que el sistema no lo muestre
        // en la vista previa del portapapeles (Android 13+).
        clip.description.extras = PersistableBundle().apply {
            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
        }
    }
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, "Copiado al portapapeles", Toast.LENGTH_SHORT).show()
}
