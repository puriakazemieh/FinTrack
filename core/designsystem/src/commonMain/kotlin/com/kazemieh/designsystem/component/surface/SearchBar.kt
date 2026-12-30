package com.kazemieh.designsystem.component.surface

import com.kazemieh.designsystem.DesignIcons
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import com.kazemieh.designsystem.component.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazemieh.designsystem.LocalFintrackColors
import fintrack.core.designsystem.generated.resources.Res
import fintrack.core.designsystem.generated.resources.search_placeholder
import fintrack.core.designsystem.generated.resources.action_clear
import org.jetbrains.compose.resources.stringResource

/**
 * 2.8 SearchBar — inline cardSurface search input
 */
@Composable
fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = stringResource(Res.string.search_placeholder)
) {
    val surfaceColors = LocalFintrackColors.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val sentQueries = remember { ArrayDeque<String>() }

    var textFieldValue by remember {
        mutableStateOf(TextFieldValue(text = query, selection = TextRange(query.length)))
    }

    LaunchedEffect(query) {
        if (textFieldValue.text == query) {
            sentQueries.clear()
            return@LaunchedEffect
        }
        val matchingIndex = sentQueries.indexOfLast { it == query }
        if (matchingIndex >= 0) {
            repeat(matchingIndex + 1) { sentQueries.removeFirst() }
            return@LaunchedEffect
        }
        sentQueries.clear()
        textFieldValue = TextFieldValue(text = query, selection = TextRange(query.length))
    }

    FintrackCard(
        modifier = modifier.fillMaxWidth(),
        padding = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(start = 14.dp, end = if (textFieldValue.text.isEmpty()) 14.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = DesignIcons.Search,
                contentDescription = null,
                tint = surfaceColors.text3,
                modifier = Modifier.size(20.dp)
            )

            Box(modifier = Modifier.weight(1f)) {
                if (textFieldValue.text.isEmpty()) {
                    FintrackBodyMediumText(
                        text = placeholder,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp
                    )
                }

                BasicTextField(
                    value = textFieldValue,
                    onValueChange = { newValue ->
                        val previousText = textFieldValue.text
                        textFieldValue = newValue
                        if (newValue.text != previousText) {
                            if (sentQueries.size >= 32) sentQueries.removeFirst()
                            sentQueries.addLast(newValue.text)
                            onQueryChange(newValue.text)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        }
                    )
                )
            }
            if (textFieldValue.text.isNotEmpty()) {
                IconButton(onClick = {
                    sentQueries.clear()
                    textFieldValue = TextFieldValue()
                    onQueryChange("")
                }) {
                    Icon(DesignIcons.X, stringResource(Res.string.action_clear), Modifier.size(20.dp),
                        tint = surfaceColors.accent)
                }
            }
        }
    }
}
