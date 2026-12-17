package com.yappay.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yappay.app.domain.CategoryRef
import com.yappay.app.ui.theme.AtelierTheme
import com.yappay.app.ui.theme.InterFamily
import com.yappay.app.ui.theme.serifStyle

/** Case-insensitive search over category labels. Blank query returns every category. */
internal fun filterCategories(categories: List<CategoryRef>, query: String): List<CategoryRef> {
    val needle = query.trim()
    if (needle.isEmpty()) return categories
    return categories.filter { it.label.contains(needle, ignoreCase = true) }
}

/**
 * Compact replacement for the old horizontal chip row. Shows the currently selected category
 * and opens the full [CategoryPickerSheet] in one tap, so no sideways scrolling is needed.
 */
@Composable
fun CategorySelectorField(
    category: CategoryRef,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = AtelierTheme.colors
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .background(c.card)
            .border(1.dp, c.line, shape)
            .clickable(onClickLabel = "Change category", role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CategoryTile(
            category = category,
            size = 40.dp,
            iconContentDescription = null,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Category",
                color = c.muted,
                fontFamily = InterFamily,
                fontSize = 11.5.sp,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = category.label,
                color = c.ink,
                fontFamily = InterFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            modifier = Modifier
                .height(32.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(c.bg)
                .border(1.dp, c.line, RoundedCornerShape(16.dp))
                .padding(start = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = "Change",
                color = c.gold,
                fontFamily = InterFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                maxLines = 1,
            )
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = c.gold,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * Bottom sheet with every category in a 3-column grid. It scrolls vertically when there are
 * many custom categories, and has search so even a long list stays quick to use.
 */
@Composable
fun CategoryPickerSheet(
    categories: List<CategoryRef>,
    selected: CategoryRef,
    onSelect: (CategoryRef) -> Unit,
    onDismiss: () -> Unit,
    onCreateCategory: (() -> Unit)? = null,
) {
    val c = AtelierTheme.colors
    var query by remember { mutableStateOf("") }
    var searchFocused by remember { mutableStateOf(false) }
    val slide = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        slide.animateTo(0f, tween(durationMillis = 300, easing = FastOutSlowInEasing))
    }

    val builtIns = remember(categories) { categories.filter { !it.isCustom } }
    val customs = remember(categories) { categories.filter { it.isCustom } }
    val visibleBuiltIns = remember(builtIns, query) { filterCategories(builtIns, query) }
    val visibleCustoms = remember(customs, query) { filterCategories(customs, query) }
    val searching = query.isNotBlank()
    val matchCount = visibleBuiltIns.size + visibleCustoms.size
    val gridState = rememberLazyGridState()
    val selectedCustomIndex = if (selected.isCustom) {
        customs.indexOfFirst { it.key == selected.key }.takeIf { it >= 0 }?.let { builtIns.size + it }
    } else {
        null
    }
    LaunchedEffect(selectedCustomIndex) {
        if (selectedCustomIndex != null) gridState.scrollToItem(selectedCustomIndex)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 1f - slide.value * 0.4f }
                    .background(c.scrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.74f)
                    .graphicsLayer { translationY = slide.value * size.height }
                    .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    .background(c.bg)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .imePadding(),
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 9.dp)
                        .align(Alignment.CenterHorizontally)
                        .size(width = 36.dp, height = 5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(c.line2),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(start = 20.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Choose a category",
                            color = c.ink,
                            style = serifStyle(27f, 27f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    CircleAction(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close category picker",
                        onClick = onDismiss,
                        size = 38.dp,
                    )
                }

                CategorySearchField(
                    query = query,
                    onQueryChange = { query = it.take(CategoryRef.MAX_NAME_LENGTH) },
                    focused = searchFocused,
                    onFocusChange = { searchFocused = it },
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                )

                if (matchCount == 0) {
                    SearchEmptyState(
                        query = query.trim(),
                        onCreateCategory = onCreateCategory,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        state = gridState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        if (searching) {
                            items(visibleBuiltIns + visibleCustoms, key = { it.key }) { category ->
                                CategoryGridCell(
                                    category = category,
                                    selected = category.key == selected.key,
                                    onClick = { onSelect(category) },
                                )
                            }
                        } else {
                            items(visibleBuiltIns, key = { it.key }) { category ->
                                CategoryGridCell(
                                    category = category,
                                    selected = category.key == selected.key,
                                    onClick = { onSelect(category) },
                                )
                            }
                            if (visibleCustoms.isNotEmpty()) {
                                item(
                                    key = "your_categories_header",
                                    span = { GridItemSpan(maxLineSpan) },
                                ) {
                                    Eyebrow(
                                        text = "Your categories",
                                        color = c.gold,
                                        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 1.dp),
                                    )
                                }
                                items(visibleCustoms, key = { it.key }) { category ->
                                    CategoryGridCell(
                                        category = category,
                                        selected = category.key == selected.key,
                                        onClick = { onSelect(category) },
                                    )
                                }
                            }
                        }
                        if (onCreateCategory != null) {
                            item(key = "new_category_tile") {
                                NewCategoryTile(onClick = onCreateCategory)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategorySearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    focused: Boolean,
    onFocusChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = AtelierTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(shape)
            .background(c.card)
            .border(1.dp, if (focused) c.gold else c.line, shape)
            .padding(start = 13.dp, end = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = if (focused) c.gold else c.muted,
            modifier = Modifier.size(19.dp),
        )
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (query.isEmpty()) {
                Text(
                    text = "Search categories",
                    color = c.faint,
                    fontFamily = InterFamily,
                    fontSize = 14.sp,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { onFocusChange(it.isFocused) },
                textStyle = TextStyle(
                    color = c.ink,
                    fontFamily = InterFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                ),
                singleLine = true,
                cursorBrush = SolidColor(c.gold),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            )
        }
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(c.bg)
                    .clickable(onClickLabel = "Clear search") { onQueryChange("") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear search",
                    tint = c.muted,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}

@Composable
private fun CategoryGridCell(
    category: CategoryRef,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val c = AtelierTheme.colors
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(86.dp)
            .clip(shape)
            .background(if (selected) c.goldSoft else c.card)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) c.gold else c.line,
                shape = shape,
            )
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 5.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(42.dp),
            contentAlignment = Alignment.Center,
        ) {
            CategoryTile(
                category = category,
                size = 38.dp,
                iconContentDescription = null,
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(c.ink)
                        .border(2.dp, c.goldSoft, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = c.bg,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = category.label,
            color = if (selected) c.goldInk else c.ink,
            fontFamily = InterFamily,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 11.5.sp,
            lineHeight = 13.5.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun NewCategoryTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = AtelierTheme.colors
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(86.dp)
            .clip(shape)
            .drawBehind {
                drawRoundRect(
                    color = c.gold.copy(alpha = 0.65f),
                    style = Stroke(
                        width = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())),
                    ),
                    cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                )
            }
            .clickable(onClickLabel = "Create a new category", role = Role.Button, onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(c.goldSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = c.gold,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "New category",
            color = c.gold,
            fontFamily = InterFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.5.sp,
            lineHeight = 13.5.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun NewCategoryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = AtelierTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .drawBehind {
                drawRoundRect(
                    color = c.gold.copy(alpha = 0.65f),
                    style = Stroke(
                        width = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())),
                    ),
                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                )
            }
            .clickable(onClickLabel = "Create a new category", onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(c.goldSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = c.gold,
                modifier = Modifier.size(17.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = "New category",
            color = c.gold,
            fontFamily = InterFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun SearchEmptyState(
    query: String,
    onCreateCategory: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val c = AtelierTheme.colors
    val hasCreateAction = onCreateCategory != null
    Column(
        modifier = modifier.padding(start = 32.dp, end = 32.dp, top = 4.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(c.goldSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = c.gold,
                modifier = Modifier.size(21.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "No categories found",
            color = c.ink,
            style = serifStyle(22f, 24f),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (hasCreateAction) {
                "Nothing matches “$query”. Try another word, or create a new category."
            } else {
                "Nothing matches “$query”. Try another word."
            },
            color = c.muted,
            fontFamily = InterFamily,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            textAlign = TextAlign.Center,
        )
        if (onCreateCategory != null) {
            NewCategoryButton(
                onClick = onCreateCategory,
                modifier = Modifier
                    .padding(top = 10.dp)
                    .width(210.dp),
            )
        }
    }
}
