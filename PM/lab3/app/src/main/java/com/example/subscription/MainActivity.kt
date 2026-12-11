package com.example.subscription

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.subscription.model.PaymentTerm
import com.example.subscription.model.SubscriptionConfig
import com.example.subscription.model.TariffPlan
import com.example.subscription.ui.theme.AppTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            var darkTheme by rememberSaveable { mutableStateOf(false) }
            AppTheme(darkTheme = darkTheme) {
                SubscriptionApp(
                    windowSizeClass = windowSizeClass,
                    darkTheme = darkTheme,
                    onToggleTheme = { darkTheme = !darkTheme }
                )
            }
        }
    }
}

private sealed interface UiState {
    data object Loading : UiState
    data object Empty : UiState
    data class Content(val config: SubscriptionConfig, val confirmed: Boolean = false) : UiState
}

@Composable
private fun SubscriptionApp(
    windowSizeClass: WindowSizeClass,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    var uiState: UiState by remember { mutableStateOf(UiState.Loading) }

    LaunchedEffect(Unit) {
        delay(700)
        uiState = UiState.Empty
    }

    SubscriptionScreen(
        widthSizeClass = windowSizeClass.widthSizeClass,
        darkTheme = darkTheme,
        onToggleTheme = onToggleTheme,
        uiState = uiState,
        onStartConfig = { uiState = UiState.Content(SubscriptionConfig()) },
        onConfigChange = { config -> uiState = UiState.Content(config, confirmed = false) },
        onConfirm = {
            val current = uiState
            if (current is UiState.Content) {
                uiState = current.copy(confirmed = true)
            }
        },
        onReset = { uiState = UiState.Empty }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubscriptionScreen(
    widthSizeClass: WindowWidthSizeClass,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    uiState: UiState,
    onStartConfig: () -> Unit,
    onConfigChange: (SubscriptionConfig) -> Unit,
    onConfirm: () -> Unit,
    onReset: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Конфигуратор подписки") },
                actions = {
                    ThemeModeChip(darkTheme = darkTheme, onToggleTheme = onToggleTheme)
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            when (uiState) {
                UiState.Loading -> LoadingState()
                UiState.Empty -> EmptyState(onStartConfig = onStartConfig)
                is UiState.Content -> ContentState(
                    widthSizeClass = widthSizeClass,
                    config = uiState.config,
                    confirmed = uiState.confirmed,
                    onConfigChange = onConfigChange,
                    onConfirm = onConfirm,
                    onReset = onReset
                )
            }
        }
    }
}

@Composable
private fun ThemeModeChip(darkTheme: Boolean, onToggleTheme: () -> Unit) {
    val label = if (darkTheme) "Тёмная" else "Светлая"
    Row(
        modifier = Modifier.padding(end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
        Switch(checked = darkTheme, onCheckedChange = { onToggleTheme() })
    }
}

@Composable
private fun LoadingState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Загружаем варианты подписки...",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyState(onStartConfig: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 520.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = "Подберите подписку под свои задачи",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Выберите тариф, объём хранилища и срок оплаты. Итоговая стоимость обновится сразу.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(onClick = onStartConfig) {
                    Text("Настроить подписку")
                }
            }
        }
    }
}

@Composable
private fun ContentState(
    widthSizeClass: WindowWidthSizeClass,
    config: SubscriptionConfig,
    confirmed: Boolean,
    onConfigChange: (SubscriptionConfig) -> Unit,
    onConfirm: () -> Unit,
    onReset: () -> Unit
) {
    val expanded = widthSizeClass == WindowWidthSizeClass.Expanded
    val scroll = rememberScrollState()

    if (expanded) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1.1f)
                    .verticalScroll(scroll),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ConfigCard(config = config, onConfigChange = onConfigChange)
            }
            Column(
                modifier = Modifier
                    .weight(0.9f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SummaryCard(config = config, confirmed = confirmed, onConfirm = onConfirm, onReset = onReset)
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ConfigCard(config = config, onConfigChange = onConfigChange)
            SummaryCard(config = config, confirmed = confirmed, onConfirm = onConfirm, onReset = onReset)
        }
    }
}

@Composable
private fun ConfigCard(config: SubscriptionConfig, onConfigChange: (SubscriptionConfig) -> Unit) {
    SectionCard(title = "Параметры подписки") {
        Text(
            text = "Тариф",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        PlanSelector(
            selected = config.plan,
            onSelect = {
                onConfigChange(
                    config.copy(
                        plan = it,
                        familyProfiles = if (it == TariffPlan.FAMILY) config.familyProfiles.coerceAtLeast(2) else 1
                    )
                )
            }
        )

        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Срок оплаты",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        TermSelector(selected = config.term, onSelect = { onConfigChange(config.copy(term = it)) })

        Spacer(modifier = Modifier.height(20.dp))
        StorageSelector(
            storageGb = config.storageGb,
            onChange = { onConfigChange(config.copy(storageGb = it)) }
        )

        AnimatedVisibility(visible = config.plan == TariffPlan.FAMILY) {
            Column {
                Spacer(modifier = Modifier.height(20.dp))
                FamilyProfilesSelector(
                    profiles = config.familyProfiles,
                    onChange = { onConfigChange(config.copy(familyProfiles = it)) }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        PromoRow(
            enabled = config.promoEnabled,
            onToggle = { onConfigChange(config.copy(promoEnabled = it)) }
        )
    }
}

@Composable
private fun PlanSelector(selected: TariffPlan, onSelect: (TariffPlan) -> Unit) {
    Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TariffPlan.entries.forEach { plan ->
            val isSelected = plan == selected
            val container by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                label = "planContainer"
            )
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = isSelected,
                        onClick = { onSelect(plan) },
                        role = Role.RadioButton
                    ),
                colors = CardDefaults.cardColors(containerColor = container),
                border = CardDefaults.outlinedCardBorder(enabled = true)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = isSelected, onClick = null)
                    Spacer(modifier = Modifier.padding(horizontal = 6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${plan.label} · ${plan.monthlyBaseRub} ₽/мес",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = plan.shortDescription,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TermSelector(selected: PaymentTerm, onSelect: (PaymentTerm) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PaymentTerm.entries.forEach { term ->
            FilterChip(
                selected = term == selected,
                onClick = { onSelect(term) },
                label = {
                    val suffix = if (term.discountPercent > 0) " (-${term.discountPercent}%)" else ""
                    Text(term.label + suffix)
                }
            )
        }
    }
}

@Composable
private fun StorageSelector(storageGb: Int, onChange: (Int) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Облачное хранилище",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Дополнительно к включённому объёму тарифа",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "$storageGb ГБ",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Slider(
            value = storageGb.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = 50f..500f,
            steps = 8
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                "50 ГБ",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "500 ГБ",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FamilyProfilesSelector(profiles: Int, onChange: (Int) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Профили семьи",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Первый профиль включён, доп. профиль — 79 ₽/мес",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "$profiles",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Slider(
            value = profiles.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = 1f..6f,
            steps = 4
        )
    }
}

@Composable
private fun PromoRow(enabled: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Промокод на первый период",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Дополнительная скидка 10% к выбранному сроку",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = enabled, onCheckedChange = onToggle)
    }
}

@Composable
private fun SummaryCard(
    config: SubscriptionConfig,
    confirmed: Boolean,
    onConfirm: () -> Unit,
    onReset: () -> Unit
) {
    SectionCard(title = "Итог") {
        Text(
            text = config.summaryLine(),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        PriceRow("Тариф", config.basePriceRub())
        PriceRow("Хранилище", config.storagePriceRub())
        if (config.plan == TariffPlan.FAMILY) {
            PriceRow("Доп. профили", config.familyPriceRub())
        }
        PriceRow("Скидка", -config.discountRub(), emphasize = config.discountRub() > 0)
        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "К оплате",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${config.totalRub()} ₽",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "За ${config.term.months} мес., без скрытых платежей",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        AnimatedVisibility(visible = confirmed) {
            StatusBanner(
                text = "Подписка оформлена. Подтверждение отправлено на email."
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onConfirm, modifier = Modifier.fillMaxWidth()) {
            Text("Оформить подписку")
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = onReset, modifier = Modifier.fillMaxWidth()) {
            Text("Сбросить выбор")
        }
    }
}

@Composable
private fun PriceRow(label: String, valueRub: Int, emphasize: Boolean = false) {
    val valueText = when {
        valueRub > 0 -> "$valueRub ₽"
        valueRub < 0 -> "−${-valueRub} ₽"
        else -> "0 ₽"
    }
    val valueColor = when {
        valueRub < 0 -> MaterialTheme.colorScheme.primary
        emphasize -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valueText,
            style = MaterialTheme.typography.bodyLarge,
            color = valueColor,
            fontWeight = if (emphasize) FontWeight.Medium else FontWeight.Normal
        )
    }
}

@Composable
private fun StatusBanner(text: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(16.dp))
            content()
        }
    }
}

@Preview(name = "Светлая", showBackground = true)
@Composable
private fun PreviewLight() {
    AppTheme(darkTheme = false) {
        SubscriptionScreen(
            widthSizeClass = WindowWidthSizeClass.Compact,
            darkTheme = false,
            onToggleTheme = {},
            uiState = UiState.Content(
                SubscriptionConfig(
                    plan = TariffPlan.PRO,
                    storageGb = 150,
                    term = PaymentTerm.YEAR,
                    promoEnabled = true
                )
            ),
            onStartConfig = {},
            onConfigChange = {},
            onConfirm = {},
            onReset = {}
        )
    }
}

@Preview(name = "Тёмная", showBackground = true, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun PreviewDark() {
    AppTheme(darkTheme = true) {
        SubscriptionScreen(
            widthSizeClass = WindowWidthSizeClass.Compact,
            darkTheme = true,
            onToggleTheme = {},
            uiState = UiState.Content(
                SubscriptionConfig(
                    plan = TariffPlan.FAMILY,
                    storageGb = 200,
                    term = PaymentTerm.QUARTER,
                    familyProfiles = 4
                )
            ),
            onStartConfig = {},
            onConfigChange = {},
            onConfirm = {},
            onReset = {}
        )
    }
}

@Preview(name = "Пустое состояние", showBackground = true)
@Composable
private fun PreviewEmpty() {
    AppTheme {
        SubscriptionScreen(
            widthSizeClass = WindowWidthSizeClass.Compact,
            darkTheme = false,
            onToggleTheme = {},
            uiState = UiState.Empty,
            onStartConfig = {},
            onConfigChange = {},
            onConfirm = {},
            onReset = {}
        )
    }
}

@Preview(name = "Планшет", showBackground = true, widthDp = 1000)
@Composable
private fun PreviewTablet() {
    AppTheme {
        SubscriptionScreen(
            widthSizeClass = WindowWidthSizeClass.Expanded,
            darkTheme = false,
            onToggleTheme = {},
            uiState = UiState.Content(
                SubscriptionConfig(
                    plan = TariffPlan.PRO,
                    storageGb = 250,
                    term = PaymentTerm.YEAR,
                    promoEnabled = true
                ), confirmed = true
            ),
            onStartConfig = {},
            onConfigChange = {},
            onConfirm = {},
            onReset = {}
        )
    }
}
