package com.mishuz.svitlo.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mishuz.svitlo.R
import com.mishuz.svitlo.data.Address
import com.mishuz.svitlo.data.AddressBook
import com.mishuz.svitlo.ui.theme.SvitloTheme

@Composable
fun AddressListScreen(
    book: AddressBook,
    onSelect: (Address) -> Unit,
    onDelete: (Address) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var toDelete by remember { mutableStateOf<Address?>(null) }

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.my_addresses), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
        SecondaryText(stringResource(R.string.widgets_show_active))

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            book.addresses.forEach { saved ->
                val address = saved.address
                val selected = address == book.active
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        2.dp,
                        if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    ),
                ) {
                    Row(Modifier.padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .selectable(selected, role = Role.RadioButton) { onSelect(address) }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Column {
                                Text(
                                    "${address.street}, ${address.house}",
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                SecondaryText(address.city)
                            }
                        }
                        TextButton(onClick = { toDelete = address }) {
                            Text(stringResource(R.string.delete))
                        }
                    }
                }
            }
        }

        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(stringResource(R.string.add_address))
        }
    }

    toDelete?.let { address ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text(stringResource(R.string.delete_address_question)) },
            text = { Text(addressTitle(address)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(address)
                        toDelete = null
                    },
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AddressListScreenPreview() {
    val book = AddressBook()
        .add(Address(5, "с. Приклад", "Тестова", "12"))
        .add(Address(5, "м. Зразкове", "Прикладна", "3"))
    SvitloTheme { AddressListScreen(book, {}, {}, {}) }
}
