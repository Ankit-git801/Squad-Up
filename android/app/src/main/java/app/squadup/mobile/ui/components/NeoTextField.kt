package app.squadup.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import app.squadup.mobile.ui.theme.Neo

@Composable
fun NeoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    isPassword: Boolean = false,
    error: String? = null,
    helper: String? = null,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val shape = RoundedCornerShape(10.dp)
    var revealed by rememberSaveable { mutableStateOf(false) }
    val borderColor = if (error != null) MaterialTheme.colorScheme.error else Neo.colors.border

    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .background(Neo.colors.surface, shape)
                .border(2.dp, borderColor, shape),
            label = label?.let { { Text(it) } },
            placeholder = placeholder?.let { { Text(it, color = Neo.colors.muted) } },
            leadingIcon = leadingIcon?.let { { Icon(it, contentDescription = null, tint = Neo.colors.muted) } },
            trailingIcon = when {
                isPassword -> {
                    {
                        IconButton(onClick = { revealed = !revealed }) {
                            Icon(
                                if (revealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (revealed) "Hide password" else "Show password",
                                tint = Neo.colors.muted,
                            )
                        }
                    }
                }
                trailing != null -> trailing
                else -> null
            },
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            enabled = enabled,
            isError = error != null,
            keyboardOptions = if (isPassword) keyboardOptions.copy(keyboardType = KeyboardType.Password) else keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = when {
                isPassword && !revealed -> PasswordVisualTransformation()
                else -> visualTransformation
            },
            shape = shape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                errorBorderColor = Color.Transparent,
                disabledBorderColor = Color.Transparent,
                focusedContainerColor = Neo.colors.surface,
                unfocusedContainerColor = Neo.colors.surface,
                errorContainerColor = Neo.colors.surface,
                focusedLabelColor = Neo.colors.ink,
                unfocusedLabelColor = Neo.colors.muted,
                cursorColor = Neo.colors.ink,
                focusedTextColor = Neo.colors.ink,
                unfocusedTextColor = Neo.colors.ink,
            )
        )
        val note = error ?: helper
        if (note != null) {
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = if (error != null) MaterialTheme.colorScheme.error else Neo.colors.muted,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )
        }
    }
}
