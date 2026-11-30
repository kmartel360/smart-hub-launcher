package com.smarthub.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.smarthub.launcher.data.DashboardPagesLogic
import com.smarthub.launcher.data.model.DashboardPage
import com.smarthub.launcher.data.model.HubWidgetType
import com.smarthub.launcher.ui.theme.HubVisualStyle

/**
 * Interactive per-page widget customizer:
 * - Rename the current page
 * - Add/remove/reorder any widget on the page
 * - Create a new custom page or delete/reset pages
 */
@Composable
fun PageCustomizerDialog(
    page: DashboardPage,
    totalPages: Int,
    style: HubVisualStyle,
    onSavePage: (DashboardPage) -> Unit,
    onAddNewPage: (String) -> Unit,
    onDeletePage: (String) -> Unit,
    onResetDefaultPages: () -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember(page) { mutableStateOf(page) }
    var newPageName by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = style.cardShape,
            color = style.cardElevated,
            border = BorderStroke(1.dp, style.cardBorderActive),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp),
        ) {
            Column(
                modifier = Modifier
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Customize Page",
                        style = MaterialTheme.typography.titleLarge,
                        color = style.textPrimary,
                    )
                    Surface(
                        onClick = {
                            onSavePage(draft)
                            onDismiss()
                        },
                        shape = style.controlShape,
                        color = style.accent,
                    ) {
                        Text(
                            text = "Save",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.Black,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Page Title
                OutlinedTextField(
                    value = draft.title,
                    onValueChange = { draft = draft.copy(title = it) },
                    label = { Text("Page Name", color = style.textMuted) },
                    singleLine = true,
                    shape = style.controlShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = style.cardBackground,
                        unfocusedContainerColor = style.cardBackground,
                        focusedBorderColor = style.cardBorderActive,
                        unfocusedBorderColor = style.cardBorder,
                        focusedTextColor = style.textPrimary,
                        unfocusedTextColor = style.textPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "WIDGETS ON THIS PAGE (TAP TO ADD / REMOVE)",
                    style = MaterialTheme.typography.labelMedium,
                    color = style.textMuted,
                    letterSpacing = 1.sp,
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Active widgets first (in order, with reorder buttons), then available widgets
                val orderedAll = draft.widgets + HubWidgetType.entries.filterNot { it in draft.widgets }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    orderedAll.forEach { widgetType ->
                        val activeIndex = draft.widgets.indexOf(widgetType)
                        val isActive = activeIndex >= 0

                        Surface(
                            shape = style.controlShape,
                            color = if (isActive) style.accent.copy(alpha = 0.12f) else style.cardBackground,
                            border = BorderStroke(1.dp, if (isActive) style.cardBorderActive else style.cardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { draft = DashboardPagesLogic.toggleWidget(draft, widgetType) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .background(
                                                if (isActive) style.accent else Color.Transparent,
                                                shape = style.controlShape,
                                            )
                                            .border(
                                                1.dp,
                                                if (isActive) style.accent else style.cardBorder,
                                                style.controlShape,
                                            ),
                                    ) {
                                        if (isActive) {
                                            Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = widgetType.displayName,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = style.textPrimary,
                                        )
                                        Text(
                                            text = widgetType.description,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = style.textMuted,
                                        )
                                    }
                                }

                                if (isActive && draft.widgets.size > 1) {
                                    Row {
                                        IconButton(
                                            onClick = { draft = DashboardPagesLogic.moveWidget(draft, widgetType, -1) },
                                            enabled = activeIndex > 0,
                                            modifier = Modifier.size(30.dp),
                                        ) {
                                            Icon(
                                                Icons.Rounded.ArrowUpward,
                                                "Move up",
                                                tint = if (activeIndex > 0) style.textPrimary else style.textMuted.copy(alpha = 0.3f),
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = { draft = DashboardPagesLogic.moveWidget(draft, widgetType, +1) },
                                            enabled = activeIndex < draft.widgets.lastIndex,
                                            modifier = Modifier.size(30.dp),
                                        ) {
                                            Icon(
                                                Icons.Rounded.ArrowDownward,
                                                "Move down",
                                                tint = if (activeIndex < draft.widgets.lastIndex) style.textPrimary else style.textMuted.copy(alpha = 0.3f),
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = style.cardBorder)
                Spacer(modifier = Modifier.height(14.dp))

                // Add New Custom Page
                Text(
                    text = "ADD ANOTHER PAGE",
                    style = MaterialTheme.typography.labelMedium,
                    color = style.textMuted,
                    letterSpacing = 1.sp,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = newPageName,
                        onValueChange = { newPageName = it },
                        placeholder = { Text("e.g., Kitchen, Office...", color = style.textMuted) },
                        singleLine = true,
                        shape = style.controlShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = style.cardBackground,
                            unfocusedContainerColor = style.cardBackground,
                            focusedBorderColor = style.cardBorderActive,
                            unfocusedBorderColor = style.cardBorder,
                            focusedTextColor = style.textPrimary,
                            unfocusedTextColor = style.textPrimary,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        onClick = {
                            onAddNewPage(newPageName.ifBlank { "Custom" })
                            onDismiss()
                        },
                        shape = style.controlShape,
                        color = style.chipBackground,
                        border = BorderStroke(1.dp, style.cardBorderActive),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = style.accent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add", style = MaterialTheme.typography.labelLarge, color = style.accent)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (totalPages > 1) {
                        Surface(
                            onClick = {
                                onDeletePage(page.id)
                                onDismiss()
                            },
                            shape = style.controlShape,
                            color = Color(0x22EF4444),
                            border = BorderStroke(1.dp, Color(0x66EF4444)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.Delete, null, tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                                Text("Delete Page", style = MaterialTheme.typography.labelMedium, color = Color(0xFFEF4444))
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    Surface(
                        onClick = {
                            onResetDefaultPages()
                            onDismiss()
                        },
                        shape = style.controlShape,
                        color = style.chipBackground,
                        border = BorderStroke(1.dp, style.cardBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.RestartAlt, null, tint = style.textSecondary, modifier = Modifier.size(16.dp))
                            Text("Reset 3 Defaults", style = MaterialTheme.typography.labelMedium, color = style.textSecondary)
                        }
                    }
                }
            }
        }
    }
}
