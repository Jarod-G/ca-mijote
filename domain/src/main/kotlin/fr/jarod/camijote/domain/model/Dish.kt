package fr.jarod.camijote.domain.model

/** Identifier of a [Dish]; [UNSAVED] marks a dish not stored yet. */
@JvmInline
value class DishId(
    val value: Long,
) {
    companion object {
        val UNSAVED = DishId(0)
    }
}

enum class DishCategory {
    PASTA,
    MEAT,
    FISH,
    VEGGIE,
    SOUP,
    SALAD,
    PIZZA,
    EGG,
    DESSERT,
    OTHER,
}

/** A dish of the personal library. */
data class Dish(
    val id: DishId,
    val name: String,
    val category: DishCategory,
) {
    fun toRef(): DishRef = DishRef(id, name)
}

/** Reference to a dish with its name copied, so a planned meal stays readable if the dish is deleted. */
data class DishRef(
    val id: DishId,
    val name: String,
)
