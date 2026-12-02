package com.example.splashcontrollv001.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.example.splashcontrollv001.auth.*

@Composable
internal fun AuthSwimTimeField(value: String, onValueChange: (String) -> Unit, label: String = "Tempo (min:seg.cc)", modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default, keyboardActions: KeyboardActions = KeyboardActions.Default,
    isError: Boolean = false, errorText: String? = null, enabled: Boolean = true, required: Boolean = false) {
    NumericEntryField(value, onValueChange, label, NumericEntryKind.SwimTime, modifier, keyboardOptions, keyboardActions, isError, errorText ?: if (value.isNotBlank() && parseSwimTimeMillis(value) == null) "Tempo inválido. Os segundos vão de 00 a 59." else null, enabled, required)
}

@Composable
internal fun AuthDateField(value: String, onValueChange: (String) -> Unit, label: String = "Data (DD/MM/AAAA)", modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default, keyboardActions: KeyboardActions = KeyboardActions.Default,
    isError: Boolean = false, errorText: String? = null, enabled: Boolean = true, required: Boolean = false, allowYearOnly: Boolean = false) {
    var yearOnly by remember { mutableStateOf(allowYearOnly && value.length == 4 && value.all { it in '0'..'9' }) }
    Column(modifier) {
        key(yearOnly) {
            NumericEntryField(value, onValueChange, if (yearOnly) "Ano de nascimento" else label, if (yearOnly) NumericEntryKind.Year else NumericEntryKind.Date,
                Modifier, keyboardOptions, keyboardActions, isError, errorText ?: if (value.isNotBlank() && value.count { it in '0'..'9' } == (if (yearOnly) 4 else 8) && !isValidCalendarInput(value, yearOnly)) "Data inválida" else null, enabled, required)
        }
        if (allowYearOnly) TextButton(enabled = enabled, onClick = { yearOnly = !yearOnly; onValueChange("") }) {
            Text(if (yearOnly) "Usar data completa" else "Introduzir apenas o ano", fontSize = 11.sp, color = Color(0xFFD72638))
        }
    }
}

@Composable
internal fun AuthClockField(value: String, onValueChange: (String) -> Unit, label: String = "Hora (HH:MM)", modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default, keyboardActions: KeyboardActions = KeyboardActions.Default, errorText: String? = null) {
    NumericEntryField(value, onValueChange, label, NumericEntryKind.Clock, modifier, keyboardOptions, keyboardActions, false, errorText, true, false)
}

@Composable
private fun NumericEntryField(value: String, onValueChange: (String) -> Unit, label: String, kind: NumericEntryKind, modifier: Modifier,
    keyboardOptions: KeyboardOptions, keyboardActions: KeyboardActions, isError: Boolean, errorText: String?, enabled: Boolean, required: Boolean) {
    var raw by remember { mutableStateOf(numericEntryDigits(value, kind).let { TextFieldValue(it, TextRange(it.length)) }) }
    var lastEmitted by remember { mutableStateOf(value) }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(value) {
        if (value != lastEmitted) {
            val digits = numericEntryDigits(value, kind)
            raw = TextFieldValue(digits, TextRange(digits.length))
            lastEmitted = value
        }
    }
    val transformation = remember(kind) { VisualTransformation { input ->
        val display = numericEntryDisplay(input.text, kind)
        TransformedText(AnnotatedString(display.text), object : OffsetMapping {
            override fun originalToTransformed(offset: Int) = display.originalToDisplay(offset)
            override fun transformedToOriginal(offset: Int) = display.displayToOriginal(offset)
        })
    } }
    val hint = when (kind) {
        NumericEntryKind.SwimTime -> "Só números: 12345 → 1:23.45"
        NumericEntryKind.Date -> "Só números: 27102026 → 27/10/2026"
        NumericEntryKind.Clock -> "Só números: 0630 → 06:30"
        NumericEntryKind.Year -> "Ano com 4 algarismos"
    }
    TextField(
        value = raw,
        onValueChange = { edited ->
            val digits = numericEntryDigits(edited.text, kind)
            val hasSeparators = edited.text.any { it !in '0'..'9' }
            fun position(offset: Int) = if (hasSeparators) digits.length else offset.coerceIn(0, digits.length)
            raw = TextFieldValue(digits, TextRange(position(edited.selection.start), position(edited.selection.end)))
            val formatted = numericEntryDisplay(digits, kind).text
            lastEmitted = formatted
            onValueChange(formatted)
        },
        modifier = modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
        label = { Text(label.uppercase() + if (required) " *" else "", fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp) },
        textStyle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2C1A1D)),
        supportingText = if (errorText != null || focused) { { Text(errorText ?: hint, fontSize = 10.sp) } } else null,
        keyboardOptions = keyboardOptions.copy(keyboardType = KeyboardType.Number), keyboardActions = keyboardActions,
        visualTransformation = transformation, singleLine = true, enabled = enabled, isError = isError || errorText != null,
        shape = RoundedCornerShape(6.dp),
        colors = TextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
            errorContainerColor = Color(0xFFFFF0F0), errorIndicatorColor = Color.Transparent, cursorColor = Color(0xFFD72638))
    )
}
