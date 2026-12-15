package fr.jarod.camijote.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.jarod.camijote.domain.model.MealSlot
import fr.jarod.camijote.ui.labelRes
import fr.jarod.camijote.ui.theme.icon
import fr.jarod.camijote.ui.theme.mealPalette

/** Round colored badge holding the icon of a meal. */
@Composable
fun MealBadge(
    slot: MealSlot,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val colors = MaterialTheme.mealPalette[slot]
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.badge),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            slot.icon(),
            contentDescription = stringResource(slot.labelRes()),
            tint = colors.onBadge,
            modifier = Modifier.size(size * 0.55f),
        )
    }
}

/** Friendly empty state: a big emoji, a title and a short explanation. */
@Composable
fun EmptyState(
    emoji: String,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(emoji, style = MaterialTheme.typography.displayLarge)
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** Section title used in settings and onboarding. */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    emoji: String? = null,
) {
    Text(
        text = if (emoji == null) title else "$emoji  $title",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(top = 12.dp, bottom = 4.dp),
    )
}
