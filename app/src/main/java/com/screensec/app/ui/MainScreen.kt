package com.screensec.app.ui

import android.Manifest
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon as ComposeIcon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.screensec.app.R
import com.screensec.app.core.EffectiveStatus
import com.screensec.app.core.ProtectionCoordinator
import com.screensec.app.core.ProtectionState
import com.screensec.app.data.InstalledApp
import com.screensec.app.data.InstalledAppsLoader
import com.screensec.app.service.ScreenGuardTileService
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {
    val context = LocalContext.current
    val state by ProtectionCoordinator.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var notificationGranted by remember {
        mutableStateOf(isNotificationPermissionGranted(context))
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationGranted = granted
        if (!granted) {
            scope.launch {
                snackbarHostState.showSnackbar("Powiadomienia pomagają utrzymać ochronę w tle.")
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (selectedTab == 0) {
                            stringResource(R.string.app_name)
                        } else {
                            "Wyjątki aplikacji"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {
                        ComposeIcon(
                            painter = painterResource(R.drawable.ic_tile_shield),
                            contentDescription = "Ochrona",
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    label = { Text("Ochrona") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (state.excludedPackages.isNotEmpty()) {
                                    Badge {
                                        Text(state.excludedPackages.size.toString())
                                    }
                                }
                            }
                        ) {
                            ComposeIcon(
                                painter = painterResource(R.drawable.ic_nav_apps),
                                contentDescription = "Wyjątki",
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    },
                    label = { Text("Wyjątki") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (selectedTab == 0) {
                ProtectionTab(
                    state = state,
                    notificationGranted = notificationGranted,
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onShowMessage = { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                )
            } else {
                ExclusionsTab(
                    state = state,
                    onShowMessage = { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    }
                )
            }
        }
    }
}

@Composable
private fun ProtectionTab(
    state: ProtectionState,
    notificationGranted: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatusHeroCard(
            state = state,
            onToggle = { enabled ->
                if (enabled && !state.hasOverlayPermission) {
                    openOverlaySettings(context)
                    onShowMessage("Najpierw nadaj uprawnienie nakładki na ekran.")
                } else {
                    ProtectionCoordinator.setProtectionEnabled(enabled)
                }
            }
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Uprawnienia i kafelek",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                PermissionRow(
                    title = "Nakładka na ekran",
                    subtitle = "Wymagana do wyświetlania niewidocznej warstwy FLAG_SECURE.",
                    statusLabel = if (state.hasOverlayPermission) "Nadane" else "Wymagane",
                    isOk = state.hasOverlayPermission,
                    buttonText = if (state.hasOverlayPermission) "Otwórz" else "Nadaj",
                    onClick = { openOverlaySettings(context) }
                )

                HorizontalDivider()

                PermissionRow(
                    title = "Śledzenie aplikacji (Ułatwienia dostępu)",
                    subtitle = "Odczytuje tylko nazwę aktywnej aplikacji — brak dostępu do treści ekranu.",
                    statusLabel = if (state.isAccessibilityEnabled) "Aktywna" else "Wyłączona",
                    isOk = state.isAccessibilityEnabled,
                    buttonText = "Ustawienia",
                    onClick = { openAccessibilitySettings(context) }
                )

                HorizontalDivider()

                QuickTileSection(
                    onRequestAddTile = {
                        requestAddQuickTile(context, onShowMessage)
                    }
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationGranted) {
                    HorizontalDivider()
                    PermissionRow(
                        title = "Powiadomienia",
                        subtitle = "Pozwalają zobaczyć status usługi działającej w tle i szybko ją wyłączyć.",
                        statusLabel = "Wyłączone",
                        isOk = false,
                        buttonText = "Zezwól",
                        onClick = onRequestNotificationPermission
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { ProtectionCoordinator.setStartOnBoot(!state.startOnBoot) }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Wznów ochronę po restarcie",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Automatycznie uruchamia nakładkę po ponownym włączeniu telefonu, jeśli była aktywna.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = state.startOnBoot,
                    onCheckedChange = { ProtectionCoordinator.setStartOnBoot(it) }
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Jak to działa?",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Niewidoczna nakładka z flagą FLAG_SECURE powoduje, że zrzuty ekranu, nagrywanie ekranu oraz przechwytywanie przez ADB (screencap / screenrecord) pokazują czarny obraz. Na systemowych ekranach Ustawień Android domyślnie ukrywa nakładki, chyba że w Opcjach programistycznych włączysz „Zezwalaj na nakładki ekranowe w Ustawieniach”.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StatusHeroCard(
    state: ProtectionState,
    onToggle: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val (containerColor, contentColor, accentColor) = when (state.effectiveStatus) {
        EffectiveStatus.ACTIVE -> Triple(
            Color(0xFF065F46),
            Color.White,
            Color(0xFF34D399)
        )
        EffectiveStatus.PAUSED_FOR_EXCLUDED_APP -> Triple(
            Color(0xFF92400E),
            Color.White,
            Color(0xFFFBBF24)
        )
        EffectiveStatus.MISSING_PERMISSION -> Triple(
            Color(0xFF7F1D1D),
            Color.White,
            Color(0xFFF87171)
        )
        EffectiveStatus.DISABLED -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.outline
        )
    }

    val title = when (state.effectiveStatus) {
        EffectiveStatus.ACTIVE -> "Ochrona aktywna"
        EffectiveStatus.PAUSED_FOR_EXCLUDED_APP -> "Wstrzymana (wyjątek)"
        EffectiveStatus.MISSING_PERMISSION -> "Brak uprawnień nakładki"
        EffectiveStatus.DISABLED -> "Ochrona wyłączona"
    }

    val description = when (state.effectiveStatus) {
        EffectiveStatus.ACTIVE -> "Zrzuty, nagrywanie ekranu i przechwytywanie ADB są blokowane."
        EffectiveStatus.PAUSED_FOR_EXCLUDED_APP -> {
            val pkg = state.currentForegroundPackage
            val label = if (pkg != null) InstalledAppsLoader.resolveAppLabel(context, pkg) else "aplikacji"
            "Nakładka jest chwilowo wyłączona dla: $label"
        }
        EffectiveStatus.MISSING_PERMISSION -> "Nadaj uprawnienie wyświetlania nad innymi aplikacjami, aby włączyć ochronę."
        EffectiveStatus.DISABLED -> "Włącz przełącznik poniżej lub użyj kafelka w Szybkich ustawieniach."
    }

    val iconRes = if (state.effectiveStatus == EffectiveStatus.ACTIVE) {
        R.drawable.ic_shield_active
    } else {
        R.drawable.ic_shield_off
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                ComposeIcon(
                    painter = painterResource(iconRes),
                    contentDescription = title,
                    tint = contentColor,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.9f)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
                checked = state.userEnabled && state.hasOverlayPermission,
                onCheckedChange = onToggle
            )
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    statusLabel: String,
    isOk: Boolean,
    buttonText: String,
    onClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            StatusChip(label = statusLabel, isOk = isOk)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(12.dp))
            OutlinedButton(onClick = onClick) {
                Text(buttonText)
            }
        }
    }
}

@Composable
private fun StatusChip(label: String, isOk: Boolean) {
    val bgColor = if (isOk) Color(0xFF10B981).copy(alpha = 0.18f) else Color(0xFFF59E0B).copy(alpha = 0.18f)
    val textColor = if (isOk) Color(0xFF059669) else Color(0xFFD97706)
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bgColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun QuickTileSection(onRequestAddTile: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Kafelek Szybkich ustawień",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Dodaj kafelek „Blokada ekranu” do panelu powiadomień, aby szybko włączać i wyłączać nakładkę.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Button(onClick = onRequestAddTile) {
                    Text("Dodaj")
                }
            }
        } else {
            Text(
                text = "Wysuń panel powiadomień, kliknij ikonę edycji i przeciągnij kafelek „Blokada ekranu” do aktywnych skrótów.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ExclusionsTab(
    state: ProtectionState,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var allApps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showOnlyExcluded by rememberSaveable { mutableStateOf(false) }
    var showSystemApps by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        allApps = InstalledAppsLoader.loadInstalledApps(context)
        isLoading = false
    }

    val filteredApps = remember(
        allApps,
        state.excludedPackages,
        searchQuery,
        showOnlyExcluded,
        showSystemApps
    ) {
        val query = searchQuery.trim().lowercase()
        allApps
            .asSequence()
            .filter { app ->
                val isExcluded = app.packageName in state.excludedPackages
                if (showOnlyExcluded) {
                    isExcluded
                } else {
                    showSystemApps || !app.isSystemApp || app.hasLauncherActivity || isExcluded
                }
            }
            .filter { app ->
                if (query.isEmpty()) true
                else app.label.lowercase().contains(query) ||
                    app.packageName.lowercase().contains(query)
            }
            .sortedWith(
                compareByDescending<InstalledApp> { it.packageName in state.excludedPackages }
                    .thenBy { it.label.lowercase() }
            )
            .toList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        if (state.excludedPackages.isNotEmpty() && !state.isAccessibilityEnabled) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 8.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFF59E0B).copy(alpha = 0.16f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Włącz usługę Ułatwień dostępu, aby wyjątki automatycznie wstrzymywały nakładkę.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = { openAccessibilitySettings(context) }) {
                        Text("Włącz")
                    }
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            placeholder = { Text("Szukaj aplikacji lub pakietu") },
            leadingIcon = {
                ComposeIcon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = "Szukaj",
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        ComposeIcon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = "Wyczyść",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        )

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                FilterChip(
                    selected = showOnlyExcluded,
                    onClick = { showOnlyExcluded = !showOnlyExcluded },
                    label = { Text("Tylko wykluczone (${state.excludedPackages.size})") }
                )
            }
            item {
                FilterChip(
                    selected = showSystemApps,
                    onClick = { showSystemApps = !showSystemApps },
                    label = { Text("Systemowe") }
                )
            }
            if (state.excludedPackages.isNotEmpty()) {
                item {
                    TextButton(
                        onClick = {
                            ProtectionCoordinator.clearExcludedPackages()
                            onShowMessage("Wyczyszczono listę wyjątków.")
                        }
                    ) {
                        Text("Wyczyść")
                    }
                }
            }
        }

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (filteredApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (showOnlyExcluded) {
                        "Brak wykluczonych aplikacji."
                    } else {
                        "Nie znaleziono pasujących aplikacji."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(
                    items = filteredApps,
                    key = { it.packageName }
                ) { app ->
                    val isExcluded = app.packageName in state.excludedPackages
                    AppExclusionRow(
                        app = app,
                        isExcluded = isExcluded,
                        onToggle = { checked ->
                            ProtectionCoordinator.setPackageExcluded(app.packageName, checked)
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@Composable
private fun AppExclusionRow(
    app: InstalledApp,
    isExcluded: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = app.packageName) {
        value = InstalledAppsLoader.loadAppIconBitmap(context, app.packageName)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle(!isExcluded) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap!!,
                contentDescription = app.label,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isExcluded) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Switch(
            checked = isExcluded,
            onCheckedChange = onToggle
        )
    }
}

private fun openOverlaySettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}")
    ).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        )
    }
}

private fun openAccessibilitySettings(context: Context) {
    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        // Ignore if settings activity cannot be opened.
    }
}

private fun isNotificationPermissionGranted(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
}

private fun requestAddQuickTile(context: Context, onShowMessage: (String) -> Unit) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        onShowMessage("Dodaj kafelek ręcznie w panelu Szybkich ustawień.")
        return
    }
    val statusBarManager = context.getSystemService(StatusBarManager::class.java)
    if (statusBarManager == null) {
        onShowMessage("Nie udało się otworzyć żądania dodania kafelka.")
        return
    }
    val componentName = ComponentName(context, ScreenGuardTileService::class.java)
    statusBarManager.requestAddTileService(
        componentName,
        context.getString(R.string.tile_label),
        Icon.createWithResource(context, R.drawable.ic_tile_shield),
        ContextCompat.getMainExecutor(context)
    ) { resultCode ->
        val message = when (resultCode) {
            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                "Dodano kafelek „Blokada ekranu”."
            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                "Kafelek jest już w Szybkich ustawieniach."
            else ->
                "Nie dodano kafelka."
        }
        onShowMessage(message)
    }
}
