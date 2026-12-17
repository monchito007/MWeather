package com.monchito007.mweather.ui.weather.components

import com.monchito007.mweather.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.monchito007.mweather.ui.weather.AppLanguage
import com.monchito007.mweather.ui.weather.ThemeMode
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape

@Composable
fun SettingsMenuButton(
    currentLanguage: AppLanguage,
    currentThemeMode: ThemeMode,
    isHappyMode: Boolean = false,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleHappyMode: () -> Unit = {},
    rainAlertsEnabled: Boolean = false,
    onToggleRainAlerts: () -> Unit = {},
    modifier: Modifier = Modifier,
    buttonColor: Color = Color.Transparent,
    iconColor: Color = MaterialTheme.colorScheme.onSurface
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier
                .size(48.dp)
                .background(buttonColor, CircleShape)
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.cd_settings),
                tint = iconColor
            )
        }

        SettingsDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            currentLanguage = currentLanguage,
            currentThemeMode = currentThemeMode,
            isHappyMode = isHappyMode,
            onSelectLanguage = { lang ->
                onSelectLanguage(lang)
                expanded = false
            },
            onSelectThemeMode = { mode ->
                onSelectThemeMode(mode)
                expanded = false
            },
            onToggleHappyMode = {
                onToggleHappyMode()
                expanded = false
            },
            rainAlertsEnabled = rainAlertsEnabled,
            onToggleRainAlerts = {
                onToggleRainAlerts()
                expanded = false
            }
        )
    }
}

@Composable
fun SettingsDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    currentLanguage: AppLanguage,
    currentThemeMode: ThemeMode,
    isHappyMode: Boolean = false,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleHappyMode: () -> Unit = {},
    rainAlertsEnabled: Boolean = false,
    onToggleRainAlerts: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier
    ) {
        // --- Sección de Idioma / Language Section ---
        Text(
            text = stringResource(R.string.language),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )

        // Option 1: Español
        DropdownMenuItem(
            text = {
                Text(text = "🇪🇸  Español")
            },
            onClick = { onSelectLanguage(AppLanguage.SPANISH) },
            trailingIcon = if (currentLanguage == AppLanguage.SPANISH) {
                {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            } else null
        )

        // Option 2: English
        DropdownMenuItem(
            text = {
                Text(text = "🇬🇧  English")
            },
            onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
            trailingIcon = if (currentLanguage == AppLanguage.ENGLISH) {
                {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            } else null
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        // --- Sección de Tema / Theme Section ---
        Text(
            text = stringResource(R.string.theme_mode),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )

        // Option 1: Modo Claro / Light Mode
        DropdownMenuItem(
            text = {
                Text(text = stringResource(R.string.light_mode))
            },
            onClick = { onSelectThemeMode(ThemeMode.LIGHT) },
            trailingIcon = if (currentThemeMode == ThemeMode.LIGHT) {
                {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            } else null
        )

        // Option 2: Modo Oscuro / Dark Mode
        DropdownMenuItem(
            text = {
                Text(text = stringResource(R.string.dark_mode))
            },
            onClick = { onSelectThemeMode(ThemeMode.DARK) },
            trailingIcon = if (currentThemeMode == ThemeMode.DARK) {
                {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            } else null
        )

        // Option 3: Modo Sistema / System Default
        DropdownMenuItem(
            text = {
                Text(text = stringResource(R.string.system_default))
            },
            onClick = { onSelectThemeMode(ThemeMode.SYSTEM) },
            trailingIcon = if (currentThemeMode == ThemeMode.SYSTEM) {
                {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            } else null
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        // --- Sección Modo Divertido / Happy Mode Section ---
        Text(
            text = stringResource(R.string.visual_style),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )

        DropdownMenuItem(
            text = {
                Text(text = stringResource(R.string.happy_mode_faces))
            },
            onClick = { onToggleHappyMode() },
            trailingIcon = if (isHappyMode) {
                {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            } else null
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        // --- Sección de Avisos / Alerts Section ---
        Text(
            text = stringResource(R.string.alerts),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )

        DropdownMenuItem(
            text = {
                Text(text = stringResource(R.string.rain_alerts))
            },
            onClick = { onToggleRainAlerts() },
            trailingIcon = if (rainAlertsEnabled) {
                {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            } else null
        )
    }
}
