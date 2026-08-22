package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface GroceryDao {
    @Query("SELECT * FROM groceries ORDER BY displayOrder ASC, isCompleted ASC, id DESC")
    fun getAllGroceries(): Flow<List<GroceryItem>>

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
}

@Dao
interface ChoreDao {
    @Query("SELECT * FROM chores ORDER BY displayOrder ASC, isCompleted ASC, id DESC")
    fun getAllChores(): Flow<List<ChoreItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChore(item: ChoreItem)

    @Update
    suspend fun updateChore(item: ChoreItem)

    @Query("UPDATE chores SET statusStage = :statusStage, isCompleted = :isCompleted WHERE id = :id")
    suspend fun updateChoreStage(id: Long, statusStage: String, isCompleted: Boolean)

    @Query("DELETE FROM chores WHERE id = :id")
    suspend fun deleteChore(id: Long)
}

@Dao
interface FamilyEventDao {
    @Query("SELECT * FROM calendar_events ORDER BY id ASC")
    fun getAllEvents(): Flow<List<FamilyEvent>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: FamilyEvent)
}

@Dao
interface ScribbleDao {
    @Query("SELECT * FROM scribble_notes ORDER BY timestamp DESC")
    fun getAllNotes(): Flow<List<ScribbleNote>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: ScribbleNote)

    @Query("DELETE FROM scribble_notes WHERE id = :id")
    suspend fun deleteNote(id: Long)
}

@Dao
interface RecipeDao {
    @Query("SELECT * FROM recipes ORDER BY id ASC")
    fun getAllRecipes(): Flow<List<Recipe>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipe(recipe: Recipe)

    @Update
    suspend fun updateRecipe(recipe: Recipe)

    @Query("DELETE FROM recipes WHERE id = :id")
    suspend fun deleteRecipe(id: Long)
}

@Dao
interface FamilyMemberDao {
    @Query("SELECT * FROM family_members ORDER BY id ASC")
    fun getAllMembers(): Flow<List<FamilyMember>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: FamilyMember)

    @Update
    suspend fun updateMember(member: FamilyMember)
}
