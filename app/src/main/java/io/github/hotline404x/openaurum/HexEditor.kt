package io.github.hotline404x.openaurum

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp

@Composable
internal fun HexEditor(initial: Int, dismiss: () -> Unit, choose: (Int) -> Unit) {
    var input by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        val code = hexColor(initial)
        mutableStateOf(TextFieldValue(code, selection = TextRange(0, code.length)))
    }
    val color = parseHexColor(input.text)
    val focus = remember { FocusRequester() }
    fun accept() { if (color != null) choose(color) }

    AlertDialog(
        onDismissRequest = dismiss,
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    singleLine = true,
                    label = { Text(stringResource(R.string.hex_label)) },
                    placeholder = { Text("#FF8938DF") },
                    isError = color == null && input.text.isNotEmpty(),
                    leadingIcon = {
                        Box(Modifier.size(26.dp).background(rgb(color ?: initial), RoundedCornerShape(6.dp)))
                    },
                    supportingText = {
                        Text(when {
                            color == null -> stringResource(R.string.hex_help)
                            input.text.trim().removePrefix("#").length == 8 ->
                                stringResource(R.string.hex_alpha, hexColor(color))
                            else -> stringResource(R.string.hex_formats)
                        })
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { accept() })
                )
                LaunchedEffect(focus) { focus.requestFocus() }
            }
        },
        confirmButton = {
            Button(onClick = ::accept, enabled = color != null) { Text(stringResource(R.string.hex_choose)) }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text(stringResource(R.string.cancel)) } }
    )
}
