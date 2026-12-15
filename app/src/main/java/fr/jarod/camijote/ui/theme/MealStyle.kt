package fr.jarod.camijote.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import fr.jarod.camijote.domain.model.DishCategory
import fr.jarod.camijote.domain.model.MealSlot

/** Colors of one meal: a soft [container] for cards and a strong [badge] behind its icon. */
@Immutable
data class MealColors(
    val container: Color,
    val onContainer: Color,
    val badge: Color,
    val onBadge: Color,
)

@Immutable
class MealPalette(
    private val breakfast: MealColors,
    private val lunch: MealColors,
    private val snack: MealColors,
    private val dinner: MealColors,
) {
    operator fun get(slot: MealSlot): MealColors =
        when (slot) {
            MealSlot.BREAKFAST -> breakfast
            MealSlot.LUNCH -> lunch
            MealSlot.SNACK -> snack
            MealSlot.DINNER -> dinner
        }
}

internal val LightMealPalette =
    MealPalette(
        breakfast = MealColors(Color(0xFFFFE9A8), Color(0xFF4D3800), Color(0xFFF2B705), Color(0xFF3A2A00)),
        lunch = MealColors(Color(0xFFFFD9B8), Color(0xFF512300), Color(0xFFF08A24), Color(0xFF3B1A00)),
        snack = MealColors(Color(0xFFFFD8E6), Color(0xFF5C1137), Color(0xFFEC6C9F), Color(0xFF4A0B28)),
        dinner = MealColors(Color(0xFFDCDDFB), Color(0xFF1F1F5C), Color(0xFF5A5BD0), Color(0xFFFFFFFF)),
    )

internal val DarkMealPalette =
    MealPalette(
        breakfast = MealColors(Color(0xFF4A3A0B), Color(0xFFFFE08A), Color(0xFFF2B705), Color(0xFF3A2A00)),
        lunch = MealColors(Color(0xFF5A2C0C), Color(0xFFFFD0AD), Color(0xFFF08A24), Color(0xFF3B1A00)),
        snack = MealColors(Color(0xFF5A2038), Color(0xFFFFD0E2), Color(0xFFEC6C9F), Color(0xFF4A0B28)),
        dinner = MealColors(Color(0xFF2A2B5E), Color(0xFFD3D5FF), Color(0xFF5A5BD0), Color(0xFFFFFFFF)),
    )

internal val LocalMealPalette = staticCompositionLocalOf { LightMealPalette }

val MaterialTheme.mealPalette: MealPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalMealPalette.current

fun MealSlot.icon(): ImageVector =
    when (this) {
        MealSlot.BREAKFAST -> Icons.Filled.WbSunny
        MealSlot.LUNCH -> Icons.Filled.Restaurant
        MealSlot.SNACK -> Icons.Filled.Cookie
        MealSlot.DINNER -> Icons.Filled.NightsStay
    }

/** Color pair for a dish category, cycled over the four meal tints so every category has its own accent. */
@Composable
@ReadOnlyComposable
fun MaterialTheme.categoryColors(category: DishCategory): MealColors =
    mealPalette[
        MealSlot.entries[
            category.ordinal %
                MealSlot.entries.size,
        ],
    ]
