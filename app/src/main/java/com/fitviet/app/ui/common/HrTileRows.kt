package com.fitviet.app.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** How many tiles of at least [minTileWidth] fit across [available] (never fewer than [minColumns]). */
fun tileColumns(available: Dp, minTileWidth: Dp, spacing: Dp, minColumns: Int = 2): Int =
    (((available + spacing) / (minTileWidth + spacing)).toInt()).coerceAtLeast(minColumns)

/**
 * r2-browse-groups — a grid of tiles inside a LazyColumn, one lazy item per row, where every tile of
 * a row is as tall as the tallest one (a lazy grid lets them differ, which looks ragged once a long
 * name wraps or the font is scaled up). [tile] gets the modifier that sizes it: apply it to its root.
 * A short last row keeps the tile width of the others.
 */
fun <T> LazyListScope.tileRows(
    items: List<T>,
    columns: Int,
    key: (T) -> Any,
    horizontalPadding: Dp,
    spacing: Dp = 10.dp,
    contentType: Any? = "tile-row",
    tile: @Composable (item: T, modifier: Modifier) -> Unit,
) {
    val rows = items.chunked(columns.coerceAtLeast(1))
    items(rows, key = { row -> "row-" + row.joinToString("|") { key(it).toString() } }, contentType = { contentType }) { row ->
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(spacing),
        ) {
            row.forEach { item -> tile(item, Modifier.weight(1f).fillMaxHeight()) }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}
