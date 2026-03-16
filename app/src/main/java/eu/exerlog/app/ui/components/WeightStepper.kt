package eu.exerlog.app.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun WeightStepper(
    value: Double?,
    onValueChange: (Double) -> Unit,
    step: Double = 2.5,
    modifier: Modifier = Modifier
) {
    // Stable state — never recreated, so onClick lambdas always see the current value
    var textValue by remember { mutableStateOf(if (value != null) formatDouble(value) else "") }

    // Fill the field when a suggestion arrives for a blank set.
    // Never override user input (non-empty field).
    LaunchedEffect(value) {
        if (textValue.isEmpty() && value != null) {
            textValue = formatDouble(value)
        }
    }

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = {
                val current = textValue.toDoubleOrNull() ?: 0.0
                val next = (current - step).coerceAtLeast(0.0)
                textValue = formatDouble(next)
                onValueChange(next)
            },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(Icons.Default.Remove, contentDescription = "Decrease weight", modifier = Modifier.size(18.dp))
        }

        OutlinedTextField(
            value = textValue,
            onValueChange = { raw ->
                textValue = raw
                raw.toDoubleOrNull()?.let { onValueChange(it) }
            },
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodySmall.copy(textAlign = TextAlign.Center),
            colors = OutlinedTextFieldDefaults.colors()
        )

        IconButton(
            onClick = {
                val current = textValue.toDoubleOrNull() ?: 0.0
                val next = current + step
                textValue = formatDouble(next)
                onValueChange(next)
            },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Increase weight", modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun RepsStepper(
    value: Int?,
    onValueChange: (Int) -> Unit,
    step: Int = 1,
    modifier: Modifier = Modifier
) {
    var textValue by remember { mutableStateOf(value?.toString() ?: "") }

    LaunchedEffect(value) {
        if (textValue.isEmpty() && value != null) {
            textValue = value.toString()
        }
    }

    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = {
                val current = textValue.toIntOrNull() ?: 0
                val next = (current - step).coerceAtLeast(0)
                textValue = next.toString()
                onValueChange(next)
            },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(Icons.Default.Remove, contentDescription = "Decrease reps", modifier = Modifier.size(18.dp))
        }

        OutlinedTextField(
            value = textValue,
            onValueChange = { raw ->
                textValue = raw
                raw.toIntOrNull()?.let { onValueChange(it) }
            },
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodySmall.copy(textAlign = TextAlign.Center),
            colors = OutlinedTextFieldDefaults.colors()
        )

        IconButton(
            onClick = {
                val current = textValue.toIntOrNull() ?: 0
                val next = current + step
                textValue = next.toString()
                onValueChange(next)
            },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Increase reps", modifier = Modifier.size(18.dp))
        }
    }
}

private fun formatDouble(value: Double): String {
    return if (value == value.toLong().toDouble()) {
        value.toLong().toString()
    } else {
        "%.1f".format(value)
    }
}
