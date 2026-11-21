package com.example.util

import com.example.data.GroceryItem
import com.example.data.Recipe

data class RecipeMatchResult(
    val recipe: Recipe,
    val matchedIngredients: List<String>,
    val missingIngredients: List<String>,
    val matchPercent: Int
)

/**
 * Local Pantry-to-Recipe Matcher ("What Can We Cook?" — 100% offline, $0 API cost).
 * Compares each recipe's ingredients against household items already on hand
 * (completed/purchased groceries) and calculates match percentage + missing items.
 */
object RecipeMatcher {

    private val stopWords = setOf(
        "fresh", "organic", "extra", "firm", "steamed", "baby", "whole", "wheat",
        "heavy", "ground", "dried", "sun", "x", "2x", "3x", "and", "of", "the", "a"
    )

    fun rankRecipes(
        recipes: List<Recipe>,
        groceries: List<GroceryItem>
    ): List<RecipeMatchResult> {
        val pantryItems = groceries.filter { it.isCompleted || it.targetSection == "PURCHASED" }
        val pantryTokens = pantryItems.flatMap { tokenize(it.name) }.toSet()

        return recipes.map { recipe ->
            val ingredients = recipe.ingredientsCSV
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            val matched = mutableListOf<String>()
            val missing = mutableListOf<String>()

            for (ingredient in ingredients) {
                val ingTokens = tokenize(ingredient)
                val isOnHand = ingTokens.isNotEmpty() && ingTokens.any { token ->
                    pantryTokens.any { p ->
                        p == token ||
                            (p.length >= 4 && token.length >= 4 && (p.contains(token) || token.contains(p)))
                    }
                }
                if (isOnHand) matched.add(ingredient) else missing.add(ingredient)
            }

            val percent = if (ingredients.isEmpty()) 0 else ((matched.size * 100) / ingredients.size)
            RecipeMatchResult(
                recipe = recipe,
                matchedIngredients = matched,
                missingIngredients = missing,
                matchPercent = percent
            )
        }.sortedWith(
            compareByDescending<RecipeMatchResult> { it.matchPercent }
                .thenBy { it.missingIngredients.size }
                .thenByDescending { it.recipe.isAddedToWeek }
        )
    }

    private fun tokenize(text: String): List<String> {
        return text
            .lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .map { it.trim() }
            .filter { it.length >= 3 && it !in stopWords }
            .map { token ->
                // Basic singularization (tomatoes -> tomato, carrots -> carrot)
                when {
                    token.endsWith("oes") && token.length > 4 -> token.dropLast(2)
                    token.endsWith("ies") && token.length > 4 -> token.dropLast(3) + "y"
                    token.endsWith("s") && !token.endsWith("ss") && token.length > 4 -> token.dropLast(1)
                    else -> token
                }
            }
    }
}
