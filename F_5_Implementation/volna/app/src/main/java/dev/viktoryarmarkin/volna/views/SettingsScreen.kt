package dev.viktoryarmarkin.volna.views

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.viktoryarmarkin.volna.R
import dev.viktoryarmarkin.volna.controllers.AppController
import dev.viktoryarmarkin.volna.models.LibraryState

@Composable
fun SettingsScreen(state: LibraryState, controller: AppController) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Text(stringResource(R.string.appearance), style = MaterialTheme.typography.titleMedium)
        Choice(stringResource(R.string.dark), !state.light) { controller.light(false) }
        Choice(stringResource(R.string.mist_blue), state.light) { controller.light(true) }
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.language), style = MaterialTheme.typography.titleMedium)
        Choice("English", state.language == "en") { controller.language("en") }
        Choice("Русский", state.language == "ru") { controller.language("ru") }
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.version_label), style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.contact_heading), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        SelectionContainer {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.contact_email, "victor.app360@gmail.com"))
                Text(stringResource(R.string.contact_telegram, "@victor_app360"))
                Text(stringResource(R.string.contact_whatsapp, "@victor_app360"))
            }
        }
    }
}
@Composable
private fun Choice(label: String, selected: Boolean, choose: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = choose).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = choose)
        Text(label, Modifier.padding(start = 12.dp))
    }
}

