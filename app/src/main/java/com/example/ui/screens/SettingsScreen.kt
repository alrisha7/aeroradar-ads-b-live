package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AdsbProvider
import com.example.data.model.TagDisplayMode
import com.example.data.model.UnitSystem
import com.example.ui.viewmodel.RadarUiState

@Composable
fun SettingsScreen(
    uiState: RadarUiState,
    onUnitSystemChange: (UnitSystem) -> Unit,
    onProviderChange: (AdsbProvider) -> Unit,
    onTagModeChange: (TagDisplayMode) -> Unit,
    onShowVectorsChange: (Boolean) -> Unit,
    onRefreshIntervalChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp)) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Unit System
        item {
            SettingsCard(
                title = stringResource(R.string.settings_units_section),
                modifier = Modifier.widthIn(max = 640.dp)
            ) {
                RadioSettingRow(
                    label = stringResource(R.string.settings_units_metric),
                    selected = uiState.unitSystem == UnitSystem.METRIC,
                    onClick = { onUnitSystemChange(UnitSystem.METRIC) },
                    testTag = "unit_metric_option"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                RadioSettingRow(
                    label = stringResource(R.string.settings_units_aviation),
                    selected = uiState.unitSystem == UnitSystem.AVIATION,
                    onClick = { onUnitSystemChange(UnitSystem.AVIATION) },
                    testTag = "unit_aviation_option"
                )
            }
        }

        // ADS-B Data Source
        item {
            SettingsCard(
                title = stringResource(R.string.settings_provider_section),
                modifier = Modifier.widthIn(max = 640.dp)
            ) {
                val providers = listOf(
                    AdsbProvider.AUTO to stringResource(R.string.settings_provider_auto),
                    AdsbProvider.ADSB_FI to stringResource(R.string.settings_provider_adsbfi),
                    AdsbProvider.ADSB_LOL to stringResource(R.string.settings_provider_adsblol),
                    AdsbProvider.OPENSKY to stringResource(R.string.settings_provider_opensky)
                )
                providers.forEachIndexed { idx, (provider, label) ->
                    RadioSettingRow(
                        label = label,
                        selected = uiState.preferredProvider == provider,
                        onClick = { onProviderChange(provider) },
                        testTag = "provider_${provider.id}_option"
                    )
                    if (idx < providers.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }

        // Radar Display & Refresh Options
        item {
            SettingsCard(
                title = stringResource(R.string.settings_display_section),
                modifier = Modifier.widthIn(max = 640.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.settings_show_vectors),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = uiState.showVectors,
                        onCheckedChange = onShowVectorsChange,
                        modifier = Modifier.testTag("show_vectors_switch")
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = stringResource(R.string.settings_tag_mode),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)
                )

                val tagOptions = listOf(
                    TagDisplayMode.SMART to stringResource(R.string.settings_tag_smart),
                    TagDisplayMode.ALL to stringResource(R.string.settings_tag_all),
                    TagDisplayMode.SELECTED_ONLY to stringResource(R.string.settings_tag_selected)
                )
                tagOptions.forEachIndexed { idx, (mode, label) ->
                    RadioSettingRow(
                        label = label,
                        selected = uiState.tagMode == mode,
                        onClick = { onTagModeChange(mode) },
                        testTag = "tag_mode_${mode.id}_option"
                    )
                    if (idx < tagOptions.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = stringResource(R.string.settings_refresh_interval),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp)
                )

                val intervals = listOf(5 to "5 秒（高频）", 8 to "8 秒（推荐）", 15 to "15 秒（省流）", 0 to "仅手动刷新")
                intervals.forEachIndexed { idx, (sec, label) ->
                    RadioSettingRow(
                        label = label,
                        selected = uiState.refreshIntervalSec == sec,
                        onClick = { onRefreshIntervalChange(sec) },
                        testTag = "refresh_interval_${sec}_option"
                    )
                    if (idx < intervals.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }

        // Open ADS-B Data Disclaimer
        item {
            SettingsCard(
                title = stringResource(R.string.settings_about_section),
                modifier = Modifier.widthIn(max = 640.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_about_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun RadioSettingRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
