package fr.jarod.camijote.ui

import androidx.annotation.StringRes
import fr.jarod.camijote.R
import fr.jarod.camijote.domain.model.DishCategory
import fr.jarod.camijote.domain.model.FunTiming
import fr.jarod.camijote.domain.model.FunTone
import fr.jarod.camijote.domain.model.MealSlot

@StringRes
fun MealSlot.labelRes(): Int =
    when (this) {
        MealSlot.BREAKFAST -> R.string.meal_breakfast
        MealSlot.LUNCH -> R.string.meal_lunch
        MealSlot.SNACK -> R.string.meal_snack
        MealSlot.DINNER -> R.string.meal_dinner
    }

@StringRes
fun FunTone.labelRes(): Int =
    when (this) {
        FunTone.SOBRE -> R.string.tone_sobre
        FunTone.DROLE -> R.string.tone_drole
        FunTone.DRAMATIQUE -> R.string.tone_dramatique
        FunTone.CHEF -> R.string.tone_chef
    }

@StringRes
fun FunTiming.labelRes(): Int =
    when (this) {
        FunTiming.FIVE_MINUTES_BEFORE_MEAL -> R.string.settings_fun_timing_before
        FunTiming.RIGHT_AFTER_MENU -> R.string.settings_fun_timing_after
    }

@StringRes
fun DishCategory.labelRes(): Int =
    when (this) {
        DishCategory.PASTA -> R.string.category_pasta
        DishCategory.MEAT -> R.string.category_meat
        DishCategory.FISH -> R.string.category_fish
        DishCategory.VEGGIE -> R.string.category_veggie
        DishCategory.SOUP -> R.string.category_soup
        DishCategory.SALAD -> R.string.category_salad
        DishCategory.PIZZA -> R.string.category_pizza
        DishCategory.EGG -> R.string.category_egg
        DishCategory.DESSERT -> R.string.category_dessert
        DishCategory.OTHER -> R.string.category_other
    }

@StringRes
fun DishCategory.emojiRes(): Int =
    when (this) {
        DishCategory.PASTA -> R.string.category_emoji_pasta
        DishCategory.MEAT -> R.string.category_emoji_meat
        DishCategory.FISH -> R.string.category_emoji_fish
        DishCategory.VEGGIE -> R.string.category_emoji_veggie
        DishCategory.SOUP -> R.string.category_emoji_soup
        DishCategory.SALAD -> R.string.category_emoji_salad
        DishCategory.PIZZA -> R.string.category_emoji_pizza
        DishCategory.EGG -> R.string.category_emoji_egg
        DishCategory.DESSERT -> R.string.category_emoji_dessert
        DishCategory.OTHER -> R.string.category_emoji_other
    }
