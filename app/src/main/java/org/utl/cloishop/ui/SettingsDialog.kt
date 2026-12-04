package org.utl.cloishop.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.utl.cloishop.AppTheme
import org.utl.cloishop.R
import org.utl.cloishop.ShopViewModel

@Composable
fun SettingsDialog(vm: ShopViewModel, cerrar: () -> Unit) {
    val theme by vm.settings.theme.collectAsStateWithLifecycle()
    val language = LocalConfiguration.current.locales[0].language
    AlertDialog(onDismissRequest = cerrar,
        title = { Text(stringResource(R.string.settings)) },
        text = {
            Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.appearance), style = MaterialTheme.typography.titleMedium)
                Column(Modifier.selectableGroup()) {
                    listOf(AppTheme.SYSTEM to R.string.theme_system, AppTheme.LIGHT to R.string.theme_light,
                        AppTheme.DARK to R.string.theme_dark).forEach { (value, label) ->
                        SettingOption(stringResource(label), theme == value) { vm.settings.setTheme(value) }
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Text(stringResource(R.string.language), style = MaterialTheme.typography.titleMedium)
                Column(Modifier.selectableGroup()) {
                    // Autónimos: cada idioma es reconocible aunque no entiendas el actual.
                    listOf("es" to "Español", "en" to "English").forEach { (tag, label) ->
                        SettingOption(label, if (tag == "en") language == "en" else language != "en") {
                            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = cerrar) { Text(stringResource(R.string.done)) } })
}

@Composable
private fun SettingOption(label: String, selected: Boolean, select: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
        .selectable(selected = selected, role = Role.RadioButton, onClick = select)
        .padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = null)
        Text(label, modifier = Modifier.padding(start = 12.dp))
    }
}
