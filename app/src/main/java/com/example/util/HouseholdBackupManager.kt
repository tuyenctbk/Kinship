package com.example.util

import android.content.Context
import android.net.Uri
import com.example.data.ChoreItem
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.GroceryItem
import com.example.data.Recipe
import com.example.data.ScribbleNote
import com.example.data.TaskCategory
import org.json.JSONArray
import org.json.JSONObject

data class HouseholdBackupData(
    val taskCategories: List<TaskCategory> = emptyList(),
    val groceries: List<GroceryItem>,
    val chores: List<ChoreItem>,
    val events: List<FamilyEvent>,
    val notes: List<ScribbleNote>,
    val recipes: List<Recipe>,
    val members: List<FamilyMember>
)

object HouseholdBackupManager {
    private const val BACKUP_FORMAT_VERSION = 2

    fun serialize(data: HouseholdBackupData): String {
        val root = JSONObject().apply {
            put("app", "Kinship")
            put("formatVersion", BACKUP_FORMAT_VERSION)
            put("exportedAt", System.currentTimeMillis())

            put("taskCategories", JSONArray().apply {
                data.taskCategories.forEach { cat ->
                    put(JSONObject().apply {
                        put("id", cat.id)
                        put("name", cat.name)
                        put("colorHex", cat.colorHex)
                        put("iconName", cat.iconName)
                        put("isDefault", cat.isDefault)
                    })
                }
            })

            put("groceries", JSONArray().apply {
                data.groceries.forEach { item ->
                    put(JSONObject().apply {
                        put("id", item.id)
                        put("name", item.name)
                        put("category", item.category)
                        put("assignedTo", item.assignedTo)
                        put("isCompleted", item.isCompleted)
                        put("addedBy", item.addedBy)
                        put("targetSection", item.targetSection)
                        put("displayOrder", item.displayOrder)
                    })
                }
            })

            put("chores", JSONArray().apply {
                data.chores.forEach { item ->
                    put(JSONObject().apply {
                        put("id", item.id)
                        put("title", item.title)
                        put("assignedTo", item.assignedTo)
                        put("dayOfWeek", item.dayOfWeek)
                        put("isCompleted", item.isCompleted)
                        put("points", item.points)
                        put("priority", item.priority)
                        put("statusStage", item.statusStage)
                        put("displayOrder", item.displayOrder)
                        if (item.categoryId != null) {
                            put("categoryId", item.categoryId)
                        }
                        put("recurrence", item.recurrence)
                        put("rotateAssignee", item.rotateAssignee)
                        put("streakCount", item.streakCount)
                        put("lastCompletedAt", item.lastCompletedAt)
                    })
                }
            })

            put("events", JSONArray().apply {
                data.events.forEach { item ->
                    put(JSONObject().apply {
                        put("id", item.id)
                        put("title", item.title)
                        put("timeLabel", item.timeLabel)
                        put("memberName", item.memberName)
                        put("dayOfWeek", item.dayOfWeek)
                        put("intensity", item.intensity)
                    })
                }
            })

            put("notes", JSONArray().apply {
                data.notes.forEach { item ->
                    put(JSONObject().apply {
                        put("id", item.id)
                        put("author", item.author)
                        put("textNote", item.textNote)
                        put("drawingPathsJson", item.drawingPathsJson)
                        put("timestamp", item.timestamp)
                        put("isEmergency", item.isEmergency)
                    })
                }
            })

            put("recipes", JSONArray().apply {
                data.recipes.forEach { item ->
                    put(JSONObject().apply {
                        put("id", item.id)
                        put("title", item.title)
                        put("prepTime", item.prepTime)
                        put("mealType", item.mealType)
                        put("ingredientsCSV", item.ingredientsCSV)
                        put("instructions", item.instructions)
                        put("isAddedToWeek", item.isAddedToWeek)
                        put("iconName", item.iconName)
                    })
                }
            })

            put("members", JSONArray().apply {
                data.members.forEach { item ->
                    put(JSONObject().apply {
                        put("id", item.id)
                        put("name", item.name)
                        put("role", item.role)
                        put("statusEmoji", item.statusEmoji)
                        put("locationLabel", item.locationLabel)
                        put("colorHex", item.colorHex)
                        put("isSyncActive", item.isSyncActive)
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun deserialize(jsonString: String): HouseholdBackupData {
        val root = JSONObject(jsonString)
        require(root.optString("app") == "Kinship") {
            "Not a valid Kinship backup file."
        }

        val taskCategories = buildList {
            val array = root.optJSONArray("taskCategories") ?: JSONArray()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    TaskCategory(
                        id = obj.optLong("id", 0),
                        name = obj.getString("name"),
                        colorHex = obj.optString("colorHex", "#B45309"),
                        iconName = obj.optString("iconName", "check_circle"),
                        isDefault = obj.optBoolean("isDefault", false)
                    )
                )
            }
        }

        val groceries = buildList {
            val array = root.optJSONArray("groceries") ?: JSONArray()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    GroceryItem(
                        id = obj.optLong("id", 0),
                        name = obj.getString("name"),
                        category = obj.optString("category", "General"),
                        assignedTo = obj.optString("assignedTo", "Anyone"),
                        isCompleted = obj.optBoolean("isCompleted", false),
                        addedBy = obj.optString("addedBy", "Mom"),
                        targetSection = obj.optString("targetSection", "NEEDED"),
                        displayOrder = obj.optInt("displayOrder", 0)
                    )
                )
            }
        }

        val chores = buildList {
            val array = root.optJSONArray("chores") ?: JSONArray()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val catId = if (obj.has("categoryId") && !obj.isNull("categoryId")) {
                    obj.optLong("categoryId", -1L).takeIf { it > 0L }
                } else null
                add(
                    ChoreItem(
                        id = obj.optLong("id", 0),
                        title = obj.getString("title"),
                        assignedTo = obj.optString("assignedTo", "Maya"),
                        dayOfWeek = obj.optString("dayOfWeek", "Today"),
                        isCompleted = obj.optBoolean("isCompleted", false),
                        points = obj.optInt("points", 10),
                        priority = obj.optString("priority", "Medium"),
                        statusStage = obj.optString("statusStage", "TODO"),
                        displayOrder = obj.optInt("displayOrder", 0),
                        categoryId = catId,
                        recurrence = obj.optString("recurrence", "NONE"),
                        rotateAssignee = obj.optBoolean("rotateAssignee", false),
                        streakCount = obj.optInt("streakCount", 0),
                        lastCompletedAt = obj.optLong("lastCompletedAt", 0L)
                    )
                )
            }
        }

        val events = buildList {
            val array = root.optJSONArray("events") ?: JSONArray()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    FamilyEvent(
                        id = obj.optLong("id", 0),
                        title = obj.getString("title"),
                        timeLabel = obj.optString("timeLabel", ""),
                        memberName = obj.optString("memberName", "Everyone"),
                        dayOfWeek = obj.optString("dayOfWeek", "Today"),
                        intensity = obj.optInt("intensity", 1)
                    )
                )
            }
        }

        val notes = buildList {
            val array = root.optJSONArray("notes") ?: JSONArray()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    ScribbleNote(
                        id = obj.optLong("id", 0),
                        author = obj.optString("author", "Family"),
                        textNote = obj.optString("textNote", ""),
                        drawingPathsJson = obj.optString("drawingPathsJson", ""),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                        isEmergency = obj.optBoolean("isEmergency", false)
                    )
                )
            }
        }

        val recipes = buildList {
            val array = root.optJSONArray("recipes") ?: JSONArray()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    Recipe(
                        id = obj.optLong("id", 0),
                        title = obj.getString("title"),
                        prepTime = obj.optString("prepTime", "20 mins"),
                        mealType = obj.optString("mealType", "Dinner"),
                        ingredientsCSV = obj.optString("ingredientsCSV", ""),
                        instructions = obj.optString("instructions", ""),
                        isAddedToWeek = obj.optBoolean("isAddedToWeek", false),
                        iconName = obj.optString("iconName", "restaurant")
                    )
                )
            }
        }

        val members = buildList {
            val array = root.optJSONArray("members") ?: JSONArray()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    FamilyMember(
                        id = obj.optLong("id", 0),
                        name = obj.getString("name"),
                        role = obj.optString("role", "Member"),
                        statusEmoji = obj.optString("statusEmoji", "🏠"),
                        locationLabel = obj.optString("locationLabel", "At Home"),
                        colorHex = obj.optString("colorHex", "#3F51B5"),
                        isSyncActive = obj.optBoolean("isSyncActive", true)
                    )
                )
            }
        }

        return HouseholdBackupData(
            taskCategories = taskCategories,
            groceries = groceries,
            chores = chores,
            events = events,
            notes = notes,
            recipes = recipes,
            members = members
        )
    }

    fun writeJsonToUri(context: Context, uri: Uri, jsonContent: String) {
        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
            outputStream.write(jsonContent.toByteArray(Charsets.UTF_8))
        } ?: error("Unable to open destination file for backup.")
    }

    fun readJsonFromUri(context: Context, uri: Uri): String {
        return context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
            it.readText()
        } ?: error("Unable to open selected backup file.")
    }
}
