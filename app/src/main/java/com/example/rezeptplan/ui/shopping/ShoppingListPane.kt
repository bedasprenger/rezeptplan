package com.example.rezeptplan.ui.shopping

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.rezeptplan.domain.model.ShoppingCategory
import com.example.rezeptplan.domain.model.ShoppingItem
import com.example.rezeptplan.domain.model.WeeklyPlan
import com.example.rezeptplan.ui.format.Formatters

/**
 * Interaktive Wochen-Einkaufsliste: nach Supermarkt-Kategorien gruppiert, Abhaken wird
 * sofort in Room gespeichert. Abgehakte Artikel rutschen innerhalb ihrer Kategorie nach unten.
 */
@Composable
fun ShoppingListPane(
    plan: WeeklyPlan,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onItemCheckedChange: (ShoppingItem, Boolean) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var hideChecked by rememberSaveable { mutableStateOf(false) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val printer = remember { ShoppingListPrinter() }

    val allItems = plan.shoppingList.flatMap { it.items }
    val checkedCount = allItems.count { it.isChecked }
    val categories = plan.shoppingList
        .map { category ->
            category.copy(
                items = category.items
                    .filter { !hideChecked || !it.isChecked }
                    .sortedBy { it.isChecked },
            )
        }
        .filter { it.items.isNotEmpty() }

    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(minSize = 340.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalItemSpacing = 16.dp,
    ) {
        item(key = "header", span = StaggeredGridItemSpan.FullLine) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (showBackButton) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Einkaufsliste · ${plan.title}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text("Wochen-Einkauf für 2 Personen", style = MaterialTheme.typography.headlineMedium)
                    }
                    IconButton(onClick = { printer.print(context, plan, includeChecked = !hideChecked) }) {
                        Icon(Icons.Outlined.Print, contentDescription = "Einkaufsliste drucken")
                    }
                    IconButton(onClick = { context.startActivity(shareIntent(plan)) }) {
                        Icon(Icons.Outlined.Share, contentDescription = "Einkaufsliste teilen")
                    }
                    IconButton(onClick = { confirmReset = true }, enabled = checkedCount > 0) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = "Alle Häkchen entfernen")
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "$checkedCount von ${allItems.size} Artikeln erledigt",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        LinearProgressIndicator(
                            progress = { if (allItems.isEmpty()) 0f else checkedCount.toFloat() / allItems.size },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    FilterChip(
                        selected = hideChecked,
                        onClick = { hideChecked = !hideChecked },
                        label = { Text("Erledigte ausblenden") },
                        leadingIcon = if (hideChecked) {
                            { Icon(Icons.Outlined.Check, contentDescription = null) }
                        } else {
                            null
                        },
                    )
                }
            }
        }

        if (categories.isEmpty()) {
            item(key = "empty", span = StaggeredGridItemSpan.FullLine) {
                Text(
                    text = if (allItems.isEmpty()) "Die Einkaufsliste ist leer." else "Alles eingekauft. En Guete!",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                )
            }
        }

        items(categories, key = { it.type.name }) { category ->
            CategoryCard(category = category, onItemCheckedChange = onItemCheckedChange)
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Häkchen zurücksetzen?") },
            text = { Text("Alle $checkedCount abgehakten Artikel werden wieder als offen markiert.") },
            confirmButton = {
                TextButton(onClick = { confirmReset = false; onReset() }) { Text("Zurücksetzen") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Abbrechen") }
            },
        )
    }
}

@Composable
private fun CategoryCard(
    category: ShoppingCategory,
    onItemCheckedChange: (ShoppingItem, Boolean) -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 12.dp)) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = category.type.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${category.items.count { !it.isChecked }} offen",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            category.items.forEach { item ->
                ShoppingItemRow(item = item, onCheckedChange = { onItemCheckedChange(item, it) })
            }
        }
    }
}

@Composable
private fun ShoppingItemRow(item: ShoppingItem, onCheckedChange: (Boolean) -> Unit) {
    val decoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!item.isChecked) }
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .alpha(if (item.isChecked) 0.55f else 1f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = item.isChecked, onCheckedChange = onCheckedChange)
        Text(
            text = item.name,
            style = MaterialTheme.typography.bodyLarge.copy(textDecoration = decoration),
            modifier = Modifier.weight(1f),
        )
        Text(
            text = Formatters.amount(item.totalAmount, item.unit),
            style = MaterialTheme.typography.bodyLarge.copy(textDecoration = decoration),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp),
        )
    }
}

/** Offene Artikel als Text, z. B. zum Senden an die Partnerin/den Partner. */
private fun shareIntent(plan: WeeklyPlan): Intent {
    val text = buildString {
        appendLine("Einkaufsliste: ${plan.title}")
        plan.shoppingList.forEach { category ->
            val open = category.items.filter { !it.isChecked }
            if (open.isNotEmpty()) {
                appendLine()
                appendLine(category.type.displayName)
                open.forEach { appendLine("☐ ${Formatters.amount(it.totalAmount, it.unit)} ${it.name}") }
            }
        }
    }.trim()
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Einkaufsliste ${plan.title}")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    return Intent.createChooser(send, "Einkaufsliste teilen")
}
