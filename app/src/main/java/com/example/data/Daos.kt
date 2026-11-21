package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskCategoryDao {
    @Query("SELECT * FROM task_categories ORDER BY isDefault DESC, id ASC")
    fun getAllCategories(): Flow<List<TaskCategory>>

    @Query("SELECT * FROM task_categories ORDER BY isDefault DESC, id ASC")
    suspend fun getAllCategoriesOnce(): List<TaskCategory>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: TaskCategory): Long

    @Update
    suspend fun updateCategory(category: TaskCategory)

    @Query("DELETE FROM task_categories WHERE id = :id")
    suspend fun deleteCategory(id: Long)

    @Query("DELETE FROM task_categories")
    suspend fun deleteAllCategories()
}

@Dao
interface GroceryDao {
    @Query("SELECT * FROM groceries ORDER BY displayOrder ASC, isCompleted ASC, id DESC")
    fun getAllGroceries(): Flow<List<GroceryItem>>

    @Query("SELECT * FROM groceries ORDER BY displayOrder ASC, isCompleted ASC, id DESC")
    suspend fun getAllGroceriesOnce(): List<GroceryItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGrocery(item: GroceryItem)

    @Update
    suspend fun updateGrocery(item: GroceryItem)

    @Query("UPDATE groceries SET targetSection = :targetSection, isCompleted = :isCompleted WHERE id = :id")
    suspend fun updateGrocerySection(id: Long, targetSection: String, isCompleted: Boolean)

    @Query("DELETE FROM groceries WHERE id = :id")
    suspend fun deleteGrocery(id: Long)

    @Query("DELETE FROM groceries WHERE isCompleted = 1 OR targetSection = 'PURCHASED'")
    suspend fun deleteCompletedGroceries()

    @Query("DELETE FROM groceries")
    suspend fun deleteAllGroceries()
}

@Dao
interface ChoreDao {
    @Query("SELECT * FROM chores ORDER BY displayOrder ASC, isCompleted ASC, id DESC")
    fun getAllChores(): Flow<List<ChoreItem>>

    @Query("SELECT * FROM chores ORDER BY displayOrder ASC, isCompleted ASC, id DESC")
    suspend fun getAllChoresOnce(): List<ChoreItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChore(item: ChoreItem)

    @Update
    suspend fun updateChore(item: ChoreItem)

    @Query("UPDATE chores SET statusStage = :statusStage, isCompleted = :isCompleted WHERE id = :id")
    suspend fun updateChoreStage(id: Long, statusStage: String, isCompleted: Boolean)

    @Query("UPDATE chores SET categoryId = :categoryId WHERE id = :id")
    suspend fun updateChoreCategory(id: Long, categoryId: Long?)

    @Query("DELETE FROM chores WHERE id = :id")
    suspend fun deleteChore(id: Long)

    @Query("DELETE FROM chores")
    suspend fun deleteAllChores()
}

@Dao
interface FamilyEventDao {
    @Query("SELECT * FROM calendar_events ORDER BY id ASC")
    fun getAllEvents(): Flow<List<FamilyEvent>>

    @Query("SELECT * FROM calendar_events ORDER BY id ASC")
    suspend fun getAllEventsOnce(): List<FamilyEvent>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: FamilyEvent)

    @Query("DELETE FROM calendar_events")
    suspend fun deleteAllEvents()
}

@Dao
interface ScribbleDao {
    @Query("SELECT * FROM scribble_notes ORDER BY timestamp DESC")
    fun getAllNotes(): Flow<List<ScribbleNote>>

    @Query("SELECT * FROM scribble_notes ORDER BY timestamp DESC")
    suspend fun getAllNotesOnce(): List<ScribbleNote>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: ScribbleNote)

    @Query("DELETE FROM scribble_notes WHERE id = :id")
    suspend fun deleteNote(id: Long)

    @Query("DELETE FROM scribble_notes")
    suspend fun deleteAllNotes()
}

@Dao
interface RecipeDao {
    @Query("SELECT * FROM recipes ORDER BY id ASC")
    fun getAllRecipes(): Flow<List<Recipe>>

    @Query("SELECT * FROM recipes ORDER BY id ASC")
    suspend fun getAllRecipesOnce(): List<Recipe>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipe(recipe: Recipe)

    @Update
    suspend fun updateRecipe(recipe: Recipe)

    @Query("DELETE FROM recipes WHERE id = :id")
    suspend fun deleteRecipe(id: Long)

    @Query("DELETE FROM recipes")
    suspend fun deleteAllRecipes()
}

@Dao
interface FamilyMemberDao {
    @Query("SELECT * FROM family_members ORDER BY id ASC")
    fun getAllMembers(): Flow<List<FamilyMember>>

    @Query("SELECT * FROM family_members ORDER BY id ASC")
    suspend fun getAllMembersOnce(): List<FamilyMember>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: FamilyMember)

    @Update
    suspend fun updateMember(member: FamilyMember)

    @Query("DELETE FROM family_members")
    suspend fun deleteAllMembers()
}
