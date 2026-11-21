package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "task_categories")
data class TaskCategory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: String,
    val iconName: String = "check_circle",
    val isDefault: Boolean = false
)

@Entity(tableName = "groceries")
data class GroceryItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String = "General",
    val assignedTo: String = "Anyone",
    val isCompleted: Boolean = false,
    val addedBy: String = "Mom",
    val isDragging: Boolean = false,
    val targetSection: String = "NEEDED", // "NEEDED", "IN_CART", "PURCHASED"
    val displayOrder: Int = 0
)

@Entity(
    tableName = "chores",
    foreignKeys = [
        ForeignKey(
            entity = TaskCategory::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["categoryId"])]
)
data class ChoreItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val assignedTo: String = "Maya",
    val dayOfWeek: String = "Today",
    val isCompleted: Boolean = false,
    val points: Int = 10,
    val priority: String = "Medium", // "High", "Medium", "Low"
    val isDragging: Boolean = false,
    val statusStage: String = "TODO", // "TODO", "IN_PROGRESS", "REVIEW", "DONE"
    val displayOrder: Int = 0,
    val categoryId: Long? = null,
    val recurrence: String = "NONE", // "NONE", "DAILY", "WEEKLY"
    val rotateAssignee: Boolean = false,
    val streakCount: Int = 0,
    val lastCompletedAt: Long = 0L
)

@Entity(tableName = "calendar_events")
data class FamilyEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val timeLabel: String,
    val memberName: String,
    val dayOfWeek: String, // Mon, Tue, Wed...
    val intensity: Int = 1 // 1: Low, 2: Med, 3: High
)

@Entity(tableName = "scribble_notes")
data class ScribbleNote(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val author: String,
    val textNote: String,
    val drawingPathsJson: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val isEmergency: Boolean = false
)

@Entity(tableName = "recipes")
data class Recipe(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val prepTime: String,
    val mealType: String,
    val ingredientsCSV: String,
    val instructions: String = "",
    val isAddedToWeek: Boolean = false,
    val iconName: String = "restaurant"
)

@Entity(tableName = "family_members")
data class FamilyMember(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val role: String,
    val statusEmoji: String,
    val locationLabel: String,
    val colorHex: String,
    val isSyncActive: Boolean = true
)
