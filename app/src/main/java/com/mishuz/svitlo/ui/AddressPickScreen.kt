package com.mishuz.svitlo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mishuz.svitlo.R
import com.mishuz.svitlo.data.Region
import com.mishuz.svitlo.ui.theme.SvitloTheme

// A menu lays out all its items at once; typing narrows down longer lists.
private const val MAX_OPTIONS = 100

@Composable
fun AddressPickScreen(
    state: AddressPickUiState,
    onRegion: (Region) -> Unit,
    onCity: (String) -> Unit,
    onStreet: (String) -> Unit,
    onHouse: (String) -> Unit,
    onRetry: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.new_address), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
        SecondaryText(stringResource(R.string.fill_in_order))

        PickerField(
            label = stringResource(R.string.region),
            options = state.regions,
            selected = state.region,
            title = { it.name },
            onSelect = onRegion,
        )
        PickerField(
            label = stringResource(R.string.city),
            options = state.cities,
            selected = state.city,
            title = { it },
            onSelect = onCity,
        )
        PickerField(
            label = stringResource(R.string.street),
            options = state.streets,
            selected = state.street,
            title = { it },
            onSelect = onStreet,
        )
        PickerField(
            label = stringResource(R.string.house),
            options = state.houses,
            selected = state.house,
            title = { it },
            onSelect = onHouse,
        )

        if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (state.failed) {
            Text(stringResource(R.string.load_failed), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
        }

        Button(
            onClick = onSave,
            enabled = state.address != null,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            Text(stringResource(R.string.save_address))
        }
    }
}

/** A drop-down whose options are filtered by the typed text. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> PickerField(
    label: String,
    options: List<T>,
    selected: T?,
    title: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedTitle = selected?.let(title).orEmpty()
    var expanded by remember { mutableStateOf(false) }
    // Null while the user is not typing, so the field shows the selection.
    var query by remember(selectedTitle, options) { mutableStateOf<String?>(null) }
    val enabled = options.isNotEmpty()

    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = {
            expanded = it
            if (!it) query = null
        },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = query ?: selectedTitle,
            onValueChange = {
                query = it
                expanded = true
            },
            enabled = enabled,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded && enabled) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable, enabled),
        )
        ExposedDropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = {
                expanded = false
                query = null
            },
        ) {
            options.asSequence()
                .filter { title(it).contains(query.orEmpty().trim(), ignoreCase = true) }
                .take(MAX_OPTIONS)
                .forEach { option ->
                    DropdownMenuItem(
                        text = { Text(title(option)) },
                        onClick = {
                            expanded = false
                            query = null
                            onSelect(option)
                        },
                    )
                }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AddressPickScreenPreview() {
    SvitloTheme {
        AddressPickScreen(AddressPickUiState(), {}, {}, {}, {}, {}, {})
    }
}
