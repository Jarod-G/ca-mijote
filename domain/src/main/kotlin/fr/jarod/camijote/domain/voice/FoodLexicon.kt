package fr.jarod.camijote.domain.voice

import fr.jarod.camijote.domain.model.DishCategory
import fr.jarod.camijote.domain.text.normalizedForSearch

private const val MIN_PLURAL_LENGTH = 4
private val NON_LETTER = Regex("[^a-z0-9]+")

private val DESSERTS =
    listOf(
        "flan",
        "tarte",
        "gâteau",
        "mousse",
        "crème",
        "glace",
        "sorbet",
        "yaourt",
        "yogourt",
        "compote",
        "fruit",
        "pomme",
        "banane",
        "poire",
        "orange",
        "fraise",
        "framboise",
        "cerise",
        "abricot",
        "pêche",
        "ananas",
        "kiwi",
        "clémentine",
        "pastèque",
        "clafoutis",
        "tiramisu",
        "panna cotta",
        "fondant",
        "brownie",
        "cookie",
        "crêpe",
        "gaufre",
        "île flottante",
        "riz au lait",
        "semoule au lait",
        "fromage blanc",
        "petit suisse",
        "salade de fruits",
        "éclair",
        "profiterole",
        "macaron",
        "madeleine",
        "crumble",
        "cheesecake",
        "muffin",
        "beignet",
        "sablé",
        "chocolat",
        "mille-feuille",
        "millefeuille",
        "charlotte",
        "moelleux",
        "coulant",
        "crème brûlée",
        "crème caramel",
        "tarte tatin",
        "pain perdu",
        "donut",
        "churros",
        "biscuit",
        "bûche",
        "nougat",
        "chantilly",
        "religieuse",
        "paris-brest",
        "savarin",
        "baba au rhum",
        "tartelette",
        "verrine",
        "smoothie",
        "confiture",
        "miel",
        "pudding",
        "far breton",
        "kouign amann",
    )

/** Starts of names that look like desserts but are not. */
private val NOT_DESSERTS = listOf("pomme de terre", "fruit de mer", "crème fraîche", "tarte salée")

private val CATEGORY_WORDS: List<Pair<DishCategory, List<String>>> =
    listOf(
        DishCategory.PASTA to
            listOf(
                "pâtes",
                "spaghetti",
                "lasagnes",
                "tagliatelles",
                "penne",
                "macaroni",
                "ravioli",
                "gnocchi",
                "nouilles",
                "carbonara",
                "carbo",
                "fusilli",
                "tortellini",
                "cannelloni",
                "coquillettes",
                "linguine",
            ),
        DishCategory.MEAT to
            listOf(
                "poulet",
                "bœuf",
                "steak",
                "porc",
                "veau",
                "agneau",
                "dinde",
                "canard",
                "jambon",
                "saucisse",
                "merguez",
                "burger",
                "haché",
                "escalope",
                "côte",
                "rôti",
                "lapin",
                "gigot",
                "entrecôte",
                "magret",
                "blanquette",
                "bourguignon",
                "nuggets",
                "kebab",
                "poule",
                "chipolata",
                "brochette",
                "cordon",
            ),
        DishCategory.FISH to
            listOf(
                "saumon",
                "thon",
                "poisson",
                "cabillaud",
                "colin",
                "sardine",
                "crevette",
                "moule",
                "truite",
                "merlu",
                "dorade",
                "sole",
                "morue",
                "calamar",
                "hareng",
                "maquereau",
                "lieu",
                "bar",
                "fish",
            ),
        DishCategory.SOUP to listOf("soupe", "velouté", "potage", "bouillon", "gaspacho"),
        DishCategory.SALAD to listOf("salade"),
        DishCategory.PIZZA to listOf("pizza", "calzone", "flammekueche"),
        DishCategory.EGG to listOf("omelette", "œuf", "œufs", "frittata", "brouillés"),
        DishCategory.VEGGIE to
            listOf(
                "légumes",
                "poireau",
                "courgette",
                "carotte",
                "haricot",
                "épinard",
                "brocoli",
                "ratatouille",
                "champignon",
                "gratin",
                "purée",
                "chou",
                "aubergine",
                "lentille",
                "pois",
                "tomate",
                "endive",
                "potiron",
                "courge",
                "tofu",
            ),
    )

/** Food knowledge used to tell desserts from main dishes and to guess a dish category from its name. */
object FoodLexicon {
    private val dessertPhrases = DESSERTS.map(::stems)
    private val notDessertPhrases = NOT_DESSERTS.map(::stems)
    private val categoryByWord: Map<String, DishCategory> =
        CATEGORY_WORDS
            .flatMap { (category, words) -> words.map { stems(it).single() to category } }
            .toMap()

    /** True when [name] starts with a dessert term, such as "flan au chocolat" or "salade de fruits". */
    fun isDessert(name: String): Boolean {
        val words = stems(name)
        return notDessertPhrases.none { words.startsWith(it) } && dessertPhrases.any { words.startsWith(it) }
    }

    /**
     * Category guessed from [name]: the first word that is a known food decides, so "pâtes au poulet" is
     * [DishCategory.PASTA]. Falls back to [DishCategory.DESSERT] for desserts and [DishCategory.OTHER].
     */
    fun categoryOf(name: String): DishCategory {
        val words = stems(name)
        return words.firstNotNullOfOrNull { categoryByWord[it] }
            ?: DishCategory.DESSERT.takeIf { isDessert(name) }
            ?: DishCategory.OTHER
    }
}

/** Words of [text] without accents, case or plural mark, so "Gâteaux" and "gateau" compare equal. */
private fun stems(text: String): List<String> =
    text
        .normalizedForSearch()
        .replace("œ", "oe")
        .split(NON_LETTER)
        .filter { it.isNotEmpty() }
        .map { if (it.length >= MIN_PLURAL_LENGTH && (it.endsWith("s") || it.endsWith("x"))) it.dropLast(1) else it }

private fun List<String>.startsWith(prefix: List<String>): Boolean =
    size >= prefix.size && prefix.indices.all { this[it] == prefix[it] }
