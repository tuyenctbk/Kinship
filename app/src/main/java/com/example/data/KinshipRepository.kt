package com.example.data

import kotlinx.coroutines.flow.Flow

class KinshipRepository(private val db: KinshipDatabase) {
    val groceries: Flow<List<GroceryItem>> = db.groceryDao().getAllGroceries()
    val chores: Flow<List<ChoreItem>> = db.choreDao().getAllChores()
    val events: Flow<List<FamilyEvent>> = db.familyEventDao().getAllEvents()
    val notes: Flow<List<ScribbleNote>> = db.scribbleDao().getAllNotes()
    val recipes: Flow<List<Recipe>> = db.recipeDao().getAllRecipes()
    val members: Flow<List<FamilyMember>> = db.familyMemberDao().getAllMembers()

    suspend fun insertGrocery(item: GroceryItem) = db.groceryDao().insertGrocery(item)
    suspend fun updateGrocery(item: GroceryItem) = db.groceryDao().updateGrocery(item)
    suspend fun updateGrocerySection(id: Long, section: String, isCompleted: Boolean) = db.groceryDao().updateGrocerySection(id, section, isCompleted)
    suspend fun deleteGrocery(id: Long) = db.groceryDao().deleteGrocery(id)
    suspend fun clearCompletedGroceries() = db.groceryDao().deleteCompletedGroceries()

    suspend fun insertChore(item: ChoreItem) = db.choreDao().insertChore(item)
    suspend fun updateChore(item: ChoreItem) = db.choreDao().updateChore(item)
    suspend fun updateChoreStage(id: Long, stage: String, isCompleted: Boolean) = db.choreDao().updateChoreStage(id, stage, isCompleted)
    suspend fun deleteChore(id: Long) = db.choreDao().deleteChore(id)

    suspend fun insertNote(note: ScribbleNote) = db.scribbleDao().insertNote(note)
    suspend fun deleteNote(id: Long) = db.scribbleDao().deleteNote(id)

    suspend fun insertRecipe(recipe: Recipe) = db.recipeDao().insertRecipe(recipe)
    suspend fun updateRecipe(recipe: Recipe) = db.recipeDao().updateRecipe(recipe)
    suspend fun deleteRecipe(id: Long) = db.recipeDao().deleteRecipe(id)
    suspend fun updateMember(member: FamilyMember) = db.familyMemberDao().updateMember(member)

    suspend fun seedInitialDataIfEmpty() {
        // Prepopulate if empty
        val memberDao = db.familyMemberDao()
        val recipeDao = db.recipeDao()
        val groceryDao = db.groceryDao()
        val choreDao = db.choreDao()
        val eventDao = db.familyEventDao()
        val scribbleDao = db.scribbleDao()

        // We check members as proxy
        // Seed default family members
        memberDao.insertMember(FamilyMember(id = 1, name = "Dad", role = "Parent", statusEmoji = "📍", locationLabel = "At Grocery Store", colorHex = "#3F51B5"))
        memberDao.insertMember(FamilyMember(id = 2, name = "Mom", role = "Parent", statusEmoji = "🏠", locationLabel = "At Home (Kitchen)", colorHex = "#E91E63"))
        memberDao.insertMember(FamilyMember(id = 3, name = "Maya", role = "Daughter (12)", statusEmoji = "🏃", locationLabel = "Walking Home from School", colorHex = "#009688"))
        memberDao.insertMember(FamilyMember(id = 4, name = "Leo", role = "Son (8)", statusEmoji = "🏫", locationLabel = "At Soccer Practice", colorHex = "#FF9800"))

        // Seed default groceries
        groceryDao.insertGrocery(GroceryItem(id = 1, name = "Organic Oat Milk (2x)", category = "Dairy/Alt", assignedTo = "Dad", isCompleted = false, addedBy = "Mom"))
        groceryDao.insertGrocery(GroceryItem(id = 2, name = "Fresh Basil & Tomatoes", category = "Produce", assignedTo = "Dad", isCompleted = false, addedBy = "Mom"))
        groceryDao.insertGrocery(GroceryItem(id = 3, name = "Whole Wheat Bread", category = "Bakery", assignedTo = "Anyone", isCompleted = true, addedBy = "Maya"))
        groceryDao.insertGrocery(GroceryItem(id = 4, name = "Ground Turkey / Tofu", category = "Protein", assignedTo = "Mom", isCompleted = false, addedBy = "Dad"))

        // Seed default chores
        choreDao.insertChore(ChoreItem(id = 1, title = "Empty Kitchen Dishwasher", assignedTo = "Maya", dayOfWeek = "Today", isCompleted = false, points = 15, priority = "High"))
        choreDao.insertChore(ChoreItem(id = 2, title = "Feed & Water Milo (Dog)", assignedTo = "Leo", dayOfWeek = "Today", isCompleted = true, points = 10, priority = "High"))
        choreDao.insertChore(ChoreItem(id = 3, title = "Take Out Recycling Bins", assignedTo = "Leo", dayOfWeek = "Today", isCompleted = false, points = 20, priority = "Medium"))
        choreDao.insertChore(ChoreItem(id = 4, title = "Fold Laundry Baskets", assignedTo = "Maya", dayOfWeek = "Tomorrow", isCompleted = false, points = 25, priority = "Low"))

        // Seed calendar events (Heatmap simulation)
        eventDao.insertEvent(FamilyEvent(id = 1, title = "Dr. Smith Checkup", timeLabel = "04:00 PM", memberName = "Leo", dayOfWeek = "Thu", intensity = 2))
        eventDao.insertEvent(FamilyEvent(id = 2, title = "Soccer Tournament Game", timeLabel = "05:30 PM", memberName = "Leo", dayOfWeek = "Fri", intensity = 3))
        eventDao.insertEvent(FamilyEvent(id = 3, title = "Piano Recital Rehearsal", timeLabel = "06:00 PM", memberName = "Maya", dayOfWeek = "Wed", intensity = 2))
        eventDao.insertEvent(FamilyEvent(id = 4, title = "Family Movie Night & Pizza", timeLabel = "07:00 PM", memberName = "Everyone", dayOfWeek = "Fri", intensity = 3))
        eventDao.insertEvent(FamilyEvent(id = 5, title = "Neighborhood Garden Swap", timeLabel = "10:00 AM", memberName = "Mom", dayOfWeek = "Sat", intensity = 1))

        // Seed scribble notes
        scribbleDao.insertNote(ScribbleNote(id = 1, author = "Maya", textNote = "I love you Mom & Dad! Good luck with the meeting!", isEmergency = false))
        scribbleDao.insertNote(ScribbleNote(id = 2, author = "Dad", textNote = "Emergency Vet # (Milo): (555) 019-2831", isEmergency = true))

        // Seed recipes
        recipeDao.insertRecipe(Recipe(id = 1, title = "Creamy Tuscan Sun-Dried Tomato Pasta", prepTime = "25 mins", mealType = "Dinner", ingredientsCSV = "Penne Pasta, Sun-dried tomatoes, Heavy Cream, Garlic, Spinach, Parmesan Cheese", instructions = "1. Boil penne in salted water until al dente.\n2. Saute garlic & sun-dried tomatoes in olive oil.\n3. Stir in cream, parmesan, and fresh spinach.\n4. Toss with cooked pasta and serve warm.", isAddedToWeek = true))
        recipeDao.insertRecipe(Recipe(id = 2, title = "Crispy Honey Garlic Glazed Tofu Bowls", prepTime = "20 mins", mealType = "Dinner", ingredientsCSV = "Extra-Firm Tofu, Jasmine Rice, Steamed Broccoli, Soy Sauce, Honey, Sesame Oil", instructions = "1. Press and cube tofu; toss in cornstarch.\n2. Pan fry until golden crispy.\n3. Whisk soy sauce, honey, and garlic; simmer to thicken glaze.\n4. Serve over warm jasmine rice with broccoli.", isAddedToWeek = false))
        recipeDao.insertRecipe(Recipe(id = 3, title = "Sheet Pan Lemon Herb Roasted Chicken", prepTime = "35 mins", mealType = "Dinner", ingredientsCSV = "Chicken Thighs, Baby Potatoes, Carrots, Fresh Lemon, Rosemary, Olive Oil", instructions = "1. Preheat oven to 400°F (200°C).\n2. Toss potatoes and carrots with olive oil, salt, and rosemary on a sheet pan.\n3. Nestled chicken thighs on top and drizzle with fresh lemon juice.\n4. Roast for 35 minutes until golden.", isAddedToWeek = false))
    }
}
