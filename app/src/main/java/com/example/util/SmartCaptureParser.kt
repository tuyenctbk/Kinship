package com.example.util

import com.example.data.FamilyMember
import com.example.data.TaskCategory

data class ParsedGroceryDraft(
    val name: String,
    val category: String
)

data class ParsedTaskDraft(
    val title: String,
    val assignedTo: String,
    val priority: String,
    val categoryId: Long?,
    val categoryName: String,
    val recurrence: String, // "NONE", "DAILY", "WEEKLY"
    val rotateAssignee: Boolean
)

data class SmartCaptureResult(
    val groceries: List<ParsedGroceryDraft> = emptyList(),
    val tasks: List<ParsedTaskDraft> = emptyList()
) {
    val isEmpty: Boolean get() = groceries.isEmpty() && tasks.isEmpty()
    val totalCount: Int get() = groceries.size + tasks.size
}

/**
 * Tier-1 Always-Free On-Device Smart Parser ($0 API cost, 100% private & offline).
 * Splits natural sentences such as:
 *   "Add oat milk and eggs, and remind Maya to walk the dog daily"
 *   "Pay electricity bill for Dad urgent"
 * into structured Grocery items and categorized, prioritized, recurring Household Tasks.
 */
object SmartCaptureParser {

    private val groceryTriggers = listOf("buy ", "add ", "get ", "pick up ", "need ", "grocery ", "groceries ")
    private val taskTriggers = listOf(
        "remind ", "assign ", "tell ", "ask ", "task ", "chore ", "pay ", "clean ",
        "wash ", "walk ", "feed ", "fix ", "repair ", "take out ", "empty ", "fold ",
        "sign ", "schedule ", "call ", "vacuum ", "mow ", "water ", "homework"
    )

    private val groceryWordHints = setOf(
        "milk", "oat milk", "almond milk", "eggs", "bread", "butter", "cheese", "yogurt",
        "apples", "bananas", "tomatoes", "basil", "spinach", "avocados", "broccoli", "carrots",
        "chicken", "tofu", "turkey", "beef", "pasta", "rice", "cereal", "coffee", "tea",
        "olive oil", "soap", "paper towels", "detergent", "flour", "sugar", "salt", "berries"
    )

    fun parse(
        rawInput: String,
        members: List<FamilyMember>,
        categories: List<TaskCategory>
    ): SmartCaptureResult {
        val cleaned = rawInput.trim()
        if (cleaned.isEmpty()) return SmartCaptureResult()

        // Split multi-intent input on punctuation or "and remind/pay/tell/assign/clean/buy"
        val clauseRegex = Regex(
            pattern = """[.;\n]+|,\s*(?:and\s+)?(?=(?:remind|assign|tell|ask|buy|add|get|need|pay|clean|walk|feed|fix|take|empty|fold|sign|pick up)\b)|\s+and\s+(?=(?:remind|assign|tell|ask|buy|add|pay|clean|walk|feed|fix|take|empty|fold|sign)\b)""",
            option = RegexOption.IGNORE_CASE
        )

        val clauses = cleaned.split(clauseRegex).map { it.trim() }.filter { it.isNotBlank() }
        val groceries = mutableListOf<ParsedGroceryDraft>()
        val tasks = mutableListOf<ParsedTaskDraft>()

        for (clause in clauses) {
            val lower = clause.lowercase()
            val explicitTask = taskTriggers.any { lower.startsWith(it) || lower.contains(" $it") }
            val explicitGrocery = groceryTriggers.any { lower.startsWith(it) } && !explicitTask
            val mentionsGroceryFood = groceryWordHints.any { lower.contains(it) } && !explicitTask

            if (explicitGrocery || (mentionsGroceryFood && !explicitTask)) {
                val stripped = stripLeadingTrigger(clause, groceryTriggers)
                val items = stripped
                    .split(Regex("""\s*,\s*|\s+and\s+""", RegexOption.IGNORE_CASE))
                    .map { it.trim().trimEnd(',', '.') }
                    .filter { it.length >= 2 }

                items.forEach { itemName ->
                    val formatted = itemName.replaceFirstChar { it.uppercase() }
                    groceries.add(
                        ParsedGroceryDraft(
                            name = formatted,
                            category = inferGroceryAisle(itemName)
                        )
                    )
                }
            } else {
                tasks.add(parseSingleTask(clause, members, categories))
            }
        }

        return SmartCaptureResult(groceries = groceries, tasks = tasks)
    }

    private fun parseSingleTask(
        clause: String,
        members: List<FamilyMember>,
        categories: List<TaskCategory>
    ): ParsedTaskDraft {
        val lower = clause.lowercase()

        // 1. Detect recurrence & rotation
        val recurrence = when {
            lower.contains("every day") || lower.contains("daily") -> "DAILY"
            lower.contains("every week") || lower.contains("weekly") -> "WEEKLY"
            else -> "NONE"
        }
        val rotateAssignee = lower.contains("rotate") || lower.contains("alternate") || lower.contains("take turns")

        // 2. Detect priority
        val priority = when {
            lower.contains("urgent") || lower.contains("asap") || lower.contains("important") ||
                lower.contains("tonight") || lower.contains("high priority") || lower.contains("bill") -> "High"
            lower.contains("whenever") || lower.contains("low priority") || lower.contains("later") -> "Low"
            else -> "Medium"
        }

        // 3. Match family member assignee
        val matchedMember = members.firstOrNull { member ->
            Regex("""\b${Regex.escape(member.name)}\b""", RegexOption.IGNORE_CASE).containsMatchIn(clause)
        }?.name ?: members.firstOrNull()?.name ?: "Maya"

        // 4. Clean title nicely
        var title = clause
            .replace(Regex("""^(?:remind|tell|ask|assign)\s+""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""^${Regex.escape(matchedMember)}\s+(?:to\s+)?""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+(?:for|to)\s+${Regex.escape(matchedMember)}\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\b(?:urgent|asap|high priority|low priority|every day|daily|every week|weekly|rotate|alternate|take turns)\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
            .trimEnd(',', '.', '!')

        if (title.isBlank()) title = clause.trim()
        title = title.replaceFirstChar { it.uppercase() }

        // 5. Auto-tag TaskCategory from keywords or category names
        val matchedCategory = inferTaskCategory(lower, categories)

        return ParsedTaskDraft(
            title = title,
            assignedTo = matchedMember,
            priority = priority,
            categoryId = matchedCategory?.id,
            categoryName = matchedCategory?.name ?: "Chores",
            recurrence = recurrence,
            rotateAssignee = rotateAssignee
        )
    }

    private fun inferTaskCategory(lower: String, categories: List<TaskCategory>): TaskCategory? {
        // Direct category name match first
        categories.firstOrNull { cat ->
            lower.contains(cat.name.lowercase())
        }?.let { return it }

        val targetName = when {
            listOf("bill", "rent", "mortgage", "tax", "utility", "electric", "water bill", "internet", "invoice", "pay ").any { lower.contains(it) } -> "Bills"
            listOf("dog", "cat", "pet", "milo", "vet", "walk the", "feed ", "litter").any { lower.contains(it) } -> "Pets"
            listOf("school", "homework", "permission", "teacher", "piano", "soccer", "recital", "tuition", "class").any { lower.contains(it) } -> "School"
            listOf("grocery", "market", "store", "buy ", "pick up", "produce", "supermarket").any { lower.contains(it) } -> "Grocery"
            listOf("fix", "repair", "bulb", "leak", "garage", "paint", "battery", "filter", "garden", "mow").any { lower.contains(it) } -> "Home Fix"
            else -> "Chores"
        }

        return categories.firstOrNull { it.name.equals(targetName, ignoreCase = true) }
            ?: categories.firstOrNull()
    }

    private fun inferGroceryAisle(itemName: String): String {
        val lower = itemName.lowercase()
        return when {
            listOf("milk", "cheese", "butter", "yogurt", "cream", "egg").any { lower.contains(it) } -> "Dairy/Alt"
            listOf("apple", "banana", "tomato", "basil", "spinach", "avocado", "broccoli", "carrot", "berry", "lettuce", "onion", "garlic", "lemon").any { lower.contains(it) } -> "Produce"
            listOf("bread", "bagel", "muffin", "croissant", "tortilla").any { lower.contains(it) } -> "Bakery"
            listOf("chicken", "beef", "turkey", "tofu", "fish", "salmon", "pork").any { lower.contains(it) } -> "Protein"
            else -> "Pantry"
        }
    }

    private fun stripLeadingTrigger(text: String, triggers: List<String>): String {
        val lower = text.lowercase()
        for (trigger in triggers) {
            if (lower.startsWith(trigger)) {
                return text.substring(trigger.length).trim()
            }
        }
        return text
    }
}
