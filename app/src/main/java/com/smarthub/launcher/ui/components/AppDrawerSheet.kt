package com.smarthub.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.smarthub.launcher.data.LauncherLogic
import com.smarthub.launcher.data.model.InstalledApp
import com.smarthub.launcher.ui.theme.HubVisualStyle

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerSheet(
    apps: List<InstalledApp>,
    totalAppCount: Int,
    pinnedKeys: Set<String>,
    searchQuery: String,
    style: HubVisualStyle,
    onSearchQueryChange: (String) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onLongPressApp: (InstalledApp) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gridState = rememberLazyGridState()
    var headerSwipeDownY by remember { mutableFloatStateOf(0f) }
    var overscrollDownY by remember { mutableFloatStateOf(0f) }

    // Allow natural swipe-down to close the App Drawer when the grid is at the very top
    val dismissNestedScroll = remember(gridState, onClose) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val atTop = gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
                if (source == NestedScrollSource.UserInput && atTop && available.y > 0f) {
                    overscrollDownY += available.y
                    if (overscrollDownY > 110f) {
                        overscrollDownY = 0f
                        onClose()
                    }
                    return Offset(0f, available.y)
                } else if (available.y < 0f) {
                    overscrollDownY = 0f
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                overscrollDownY = 0f
                return Velocity.Zero
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.94f))
            .nestedScroll(dismissNestedScroll)
            .pointerInput(onClose) {
                detectVerticalDragGestures(
                    onDragStart = { headerSwipeDownY = 0f },
                    onDragEnd = {
                        if (headerSwipeDownY > 95f) onClose()
                        headerSwipeDownY = 0f
                    },
                    onDragCancel = { headerSwipeDownY = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount > 0f) {
                            headerSwipeDownY += dragAmount
                        }
                    },
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 32.dp, vertical = 16.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Visual swipe-down grab handle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(48.dp)
                        .height(4.dp)
                        .background(style.textMuted.copy(alpha = 0.5f), shape = style.pillShape),
                )
            }

            // Drawer Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "All Apps",
                        style = MaterialTheme.typography.headlineMedium,
                        color = style.textPrimary,
                    )
                    Surface(
                        shape = style.pillShape,
                        color = style.cardElevated,
                        border = BorderStroke(1.dp, style.cardBorder),
                    ) {
                        Text(
                            text = "${apps.size} of $totalAppCount",
                            style = MaterialTheme.typography.labelMedium,
                            color = style.textSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    Text(
                        text = "Long-press any app to add to your ${LauncherLogic.MAX_QUICK_APPS} Quick Apps",
                        style = MaterialTheme.typography.bodyMedium,
                        color = style.textMuted,
                    )
                }

                Surface(
                    onClick = onClose,
                    shape = style.controlShape,
                    color = style.cardElevated,
                    border = BorderStroke(1.dp, style.cardBorder),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close App Drawer",
                        tint = style.textPrimary,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(22.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = "Search apps...",
                        color = style.textMuted,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = style.accent,
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = style.textSecondary,
                            )
                        }
                    }
                },
                singleLine = true,
                shape = style.controlShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = style.cardElevated,
                    unfocusedContainerColor = style.cardBackground,
                    focusedBorderColor = style.cardBorderActive,
                    unfocusedBorderColor = style.cardBorder,
                    focusedTextColor = style.textPrimary,
                    unfocusedTextColor = style.textPrimary,
                    cursorColor = style.accent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Adaptive Tablet Scrollable App Grid
            if (apps.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (searchQuery.isBlank()) "Loading apps..." else "No apps matching \"$searchQuery\"",
                        style = MaterialTheme.typography.titleMedium,
                        color = style.textSecondary,
                    )
                }
            } else {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = 116.dp),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(
                        items = apps,
                        key = { it.componentKey },
                    ) { app ->
                        val isPinned = app.componentKey in pinnedKeys
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(style.controlShape)
                                .combinedClickable(
                                    onClick = { onLaunchApp(app) },
                                    onLongClick = { onLongPressApp(app) },
                                )
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                AppIconImage(
                                    drawable = app.icon,
                                    label = app.label,
                                    cacheKey = app.componentKey,
                                    size = 60.dp,
                                )
                                if (isPinned) {
                                    Surface(
                                        shape = style.pillShape,
                                        color = style.accent,
                                        modifier = Modifier.size(20.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.PushPin,
                                                contentDescription = "In Quick Apps",
                                                tint = Color.Black,
                                                modifier = Modifier.size(12.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = style.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }
    }
}
