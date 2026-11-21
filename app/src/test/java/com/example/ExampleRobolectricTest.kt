package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ChoreItem
import com.example.data.FamilyMember
import com.example.data.GroceryItem
import com.example.data.KinshipDatabase
import com.example.data.KinshipRepository
import com.example.data.Recipe
import com.example.data.TaskCategory
import com.example.kid.KidSafeModeManager
import com.example.util.BackupEncryptionManager
import com.example.util.HouseholdBackupManager
import com.example.util.RecipeMatcher
import com.example.util.SmartCaptureParser
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Kinship`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Kinship", appName)
    }

    @Test
    fun `room task categories, foreign key relations, and backup round-trip succeed`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KinshipDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val repository = KinshipRepository(db)

            val billsId = repository.insertTaskCategory(
                TaskCategory(name = "Bills", colorHex = "#DC2626", iconName = "receipt_long", isDefault = true)
            )
            val customGardenId = repository.insertTaskCategory(
                TaskCategory(name = "Garden", colorHex = "#15803D", iconName = "build", isDefault = false)
            )

            val task = ChoreItem(
                title = "Pay Monthly Utility Bill",
                assignedTo = "Dad",
                points = 20,
                priority = "High",
                statusStage = "TODO",
                categoryId = billsId,
                recurrence = "WEEKLY",
                rotateAssignee = true,
                streakCount = 3
            )
            repository.insertChore(task)
            repository.insertGrocery(
                GroceryItem(name = "Oat Milk", category = "Dairy", assignedTo = "Alex")
            )

            val storedChores = repository.chores.first()
            assertEquals(1, storedChores.size)
            assertEquals("Pay Monthly Utility Bill", storedChores.first().title)
            assertEquals(billsId, storedChores.first().categoryId)

            repository.updateChoreCategory(storedChores.first().id, customGardenId)
            assertEquals(customGardenId, repository.chores.first().first().categoryId)

            // Export snapshot -> JSON -> Deserialize -> Restore
            val snapshot = repository.exportBackupSnapshot()
            assertEquals(2, snapshot.taskCategories.size)
            val json = HouseholdBackupManager.serialize(snapshot)
            val parsed = HouseholdBackupManager.deserialize(json)

            repository.deleteChore(storedChores.first().id)
            assertTrue(repository.chores.first().isEmpty())

            repository.restoreBackupSnapshot(parsed)
            val restoredChores = repository.chores.first()
            assertEquals(1, restoredChores.size)
            assertEquals(customGardenId, restoredChores.first().categoryId)
            assertEquals("WEEKLY", restoredChores.first().recurrence)
            assertTrue(restoredChores.first().rotateAssignee)
            assertEquals(3, restoredChores.first().streakCount)
            assertEquals(2, repository.taskCategories.first().size)
            assertEquals(1, repository.groceries.first().size)

            repository.deleteTaskCategory(customGardenId)
            assertNull(repository.chores.first().first().categoryId)
        } finally {
            db.close()
        }
    }

    @Test
    fun `aes256 encrypted backup round-trip succeeds and rejects wrong pin`() {
        val sampleJson = """{"app":"Kinship","version":2,"chores":[{"title":"Walk Milo"}]}"""
        assertFalse(BackupEncryptionManager.isEncryptedBackup(sampleJson))

        val encrypted = BackupEncryptionManager.encryptJson(sampleJson, "4829")
        assertTrue(BackupEncryptionManager.isEncryptedBackup(encrypted))
        assertFalse(encrypted.contains("Walk Milo"))

        val decrypted = BackupEncryptionManager.decryptJson(encrypted, "4829")
        assertEquals(sampleJson, decrypted)

        try {
            BackupEncryptionManager.decryptJson(encrypted, "0000")
            fail("Expected incorrect PIN to fail AES-GCM authentication")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("Incorrect Household PIN") == true)
        }
    }

    @Test
    fun `smart capture parser splits groceries and categorized recurring tasks`() {
        val members = listOf(
            FamilyMember(id = 1, name = "Alex", role = "Parent", statusEmoji = "🏡", locationLabel = "Home", colorHex = "#3F51B5"),
            FamilyMember(id = 2, name = "Maya", role = "Kid", statusEmoji = "🏫", locationLabel = "School", colorHex = "#009688")
        )
        val categories = listOf(
            TaskCategory(id = 1, name = "Chores", colorHex = "#C2410C", iconName = "cleaning_services"),
            TaskCategory(id = 2, name = "Pets", colorHex = "#0D9488", iconName = "pets"),
            TaskCategory(id = 3, name = "Bills", colorHex = "#DC2626", iconName = "receipt_long")
        )

        val result = SmartCaptureParser.parse(
            rawInput = "Buy oat milk and eggs, and remind Maya to walk Milo daily rotate; Pay electricity bill for Alex urgent",
            members = members,
            categories = categories
        )

        assertEquals(2, result.groceries.size)
        assertEquals("Oat milk", result.groceries[0].name)
        assertEquals("Dairy/Alt", result.groceries[0].category)
        assertEquals("Eggs", result.groceries[1].name)

        assertEquals(2, result.tasks.size)
        val petTask = result.tasks[0]
        assertEquals("Maya", petTask.assignedTo)
        assertEquals("Pets", petTask.categoryName)
        assertEquals("DAILY", petTask.recurrence)
        assertTrue(petTask.rotateAssignee)

        val billTask = result.tasks[1]
        assertEquals("Alex", billTask.assignedTo)
        assertEquals("Bills", billTask.categoryName)
        assertEquals("High", billTask.priority)
    }

    @Test
    fun `recipe matcher ranks meals by on-hand pantry items and isolates missing ingredients`() {
        val groceries = listOf(
            GroceryItem(id = 1, name = "Fresh Tomatoes", category = "Produce", isCompleted = true),
            GroceryItem(id = 2, name = "Fresh Basil", category = "Produce", isCompleted = true),
            GroceryItem(id = 3, name = "Pasta", category = "Pantry", isCompleted = false)
        )
        val recipes = listOf(
            Recipe(id = 1, title = "Stir Fry", prepTime = "20m", mealType = "Dinner", ingredientsCSV = "Tofu, Broccoli, Soy Sauce"),
            Recipe(id = 2, title = "Caprese Pasta", prepTime = "15m", mealType = "Dinner", ingredientsCSV = "Tomatoes, Basil, Mozzarella, Pasta")
        )

        val ranked = RecipeMatcher.rankRecipes(recipes, groceries)
        assertEquals("Caprese Pasta", ranked.first().recipe.title)
        assertEquals(50, ranked.first().matchPercent)
        assertEquals(listOf("Tomatoes", "Basil"), ranked.first().matchedIngredients)
        assertEquals(listOf("Mozzarella", "Pasta"), ranked.first().missingIngredients)
    }

    @Test
    fun `recurring task reset rotates assignee to next household member`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, KinshipDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val repository = KinshipRepository(db)
            db.familyMemberDao().insertMember(FamilyMember(name = "Maya", role = "Kid", statusEmoji = "🏫", locationLabel = "School", colorHex = "#009688"))
            db.familyMemberDao().insertMember(FamilyMember(name = "Leo", role = "Kid", statusEmoji = "🏡", locationLabel = "Home", colorHex = "#F59E0B"))

            repository.insertChore(
                ChoreItem(
                    title = "Empty Dishwasher",
                    assignedTo = "Maya",
                    isCompleted = true,
                    recurrence = "DAILY",
                    rotateAssignee = true,
                    streakCount = 2,
                    lastCompletedAt = 1000L
                )
            )

            val updatedCount = repository.processRecurringTaskResets(forceAllRecurring = false, nowMillis = 200_000_000L)
            assertEquals(1, updatedCount)

            val refreshed = repository.chores.first().first()
            assertFalse(refreshed.isCompleted)
            assertEquals("Leo", refreshed.assignedTo)
            assertEquals("TODO", refreshed.statusStage)
        } finally {
            db.close()
        }
    }

    @Test
    fun `kid safe role detection recognizes daughter, son, child, and kid roles`() {
        val manager = KidSafeModeManager()
        assertTrue(manager.isKidRole("Daughter (12)"))
        assertTrue(manager.isKidRole("Son (8)"))
        assertTrue(manager.isKidRole("Kid"))
        assertTrue(manager.isKidRole("Child"))
        assertTrue(manager.isKidRole("Teen"))
        assertFalse(manager.isKidRole("Parent"))
        assertFalse(manager.isKidRole("Admin"))
    }

    @Test
    fun `backup decryption rejects invalid pbkdf2 iteration counts`() {
        val sampleJson = """{"app":"Kinship","chores":[]}"""
        val encrypted = BackupEncryptionManager.encryptJson(sampleJson, "4829")
        val tamperedLow = encrypted.replace("100000", "10")
        val tamperedHigh = encrypted.replace("100000", "50000000")

        try {
            BackupEncryptionManager.decryptJson(tamperedLow, "4829")
            fail("Expected low iteration count to be rejected")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("iteration count") == true)
        }

        try {
            BackupEncryptionManager.decryptJson(tamperedHigh, "4829")
            fail("Expected extreme iteration count to be rejected")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("iteration count") == true)
        }
    }
}
