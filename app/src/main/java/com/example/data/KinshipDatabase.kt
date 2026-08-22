package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        GroceryItem::class,
        ChoreItem::class,
        FamilyEvent::class,
        ScribbleNote::class,
        Recipe::class,
        FamilyMember::class
    ],
    version = 4,
    exportSchema = false
)
abstract class KinshipDatabase : RoomDatabase() {
    abstract fun groceryDao(): GroceryDao
    abstract fun choreDao(): ChoreDao
    abstract fun familyEventDao(): FamilyEventDao
    abstract fun scribbleDao(): ScribbleDao
    abstract fun recipeDao(): RecipeDao
    abstract fun familyMemberDao(): FamilyMemberDao

    companion object {
        @Volatile
        private var INSTANCE: KinshipDatabase? = null

        fun getDatabase(context: Context): KinshipDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    KinshipDatabase::class.java,
                    "kinship_database"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
