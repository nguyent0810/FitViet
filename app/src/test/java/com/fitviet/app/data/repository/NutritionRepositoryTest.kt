package com.fitviet.app.data.repository

import com.fitviet.app.data.local.dao.FoodDao
import com.fitviet.app.data.local.dao.MealDao
import com.fitviet.app.data.local.dao.SettingsDao
import com.fitviet.app.data.local.entity.FoodEntity
import com.fitviet.app.data.local.entity.MealEntity
import com.fitviet.app.data.local.entity.SettingsEntity
import com.fitviet.app.domain.FoodPortion
import com.fitviet.app.domain.FoodSource
import com.fitviet.app.domain.MealEntryType
import com.fitviet.app.domain.MealSlot
import com.fitviet.app.domain.NutritionTotals
import com.fitviet.app.domain.UserFoodValues
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** In-memory DAOs mirroring the SQL semantics the repository relies on (soft delete, filters). */
private class FakeMealDao : MealDao {
    val rows = MutableStateFlow<List<MealEntity>>(emptyList())
    private var nextId = 1L

    private fun live(day: Long) = rows.value.filter { it.epochDay == day && it.deletedAt == null }
    override fun observeForDay(epochDay: Long): Flow<List<MealEntity>> = rows.map { live(epochDay) }
    override suspend fun getForDay(epochDay: Long) = live(epochDay)
    override fun observeForRange(fromEpochDay: Long, toEpochDay: Long): Flow<List<MealEntity>> =
        rows.map { list -> list.filter { it.epochDay in fromEpochDay..toEpochDay && it.deletedAt == null } }
    override suspend fun insert(meal: MealEntity): Long {
        check(rows.value.none { it.uuid == meal.uuid }) { "UNIQUE constraint failed: meals.uuid" }
        val id = nextId++
        rows.value = rows.value + meal.copy(id = id)
        return id
    }
    override suspend fun insertAll(meals: List<MealEntity>) = meals.forEach { insert(it) }
    override suspend fun update(meal: MealEntity) {
        rows.value = rows.value.map { if (it.id == meal.id) meal else it }
    }
    override suspend fun softDelete(id: Long, nowMillis: Long) {
        rows.value = rows.value.map { if (it.id == id && it.deletedAt == null) it.copy(deletedAt = nowMillis, updatedAt = nowMillis) else it }
    }
    override suspend fun restore(id: Long, nowMillis: Long) {
        rows.value = rows.value.map { if (it.id == id) it.copy(deletedAt = null, updatedAt = nowMillis) else it }
    }
    override suspend fun deleteAll() {
        rows.value = emptyList()
    }
}

private class FakeFoodDao : FoodDao {
    val rows = MutableStateFlow<List<FoodEntity>>(emptyList())
    private var nextId = 100L
    private val live get() = rows.value.filter { it.deletedAt == null }

    override fun observeAll(): Flow<List<FoodEntity>> = rows.map { l -> l.filter { it.deletedAt == null } }
    override suspend fun getAllOnce() = live
    override suspend fun count() = rows.value.size
    override suspend fun insertAll(foods: List<FoodEntity>) = foods.forEach { insert(it) }
    override fun observeByCategory(category: String): Flow<List<FoodEntity>> = rows.map { l -> l.filter { it.category == category } }
    override suspend fun getByIds(ids: List<Long>) = rows.value.filter { it.id in ids }
    override fun searchByNormalizedName(query: String): Flow<List<FoodEntity>> = rows.map { l -> l.filter { it.normalizedName.contains(query) } }
    override fun observeRecent(limit: Int): Flow<List<FoodEntity>> =
        rows.map { l -> l.filter { it.lastUsedAt != null && it.deletedAt == null }.sortedByDescending { it.lastUsedAt }.take(limit) }
    override fun observeFavorites(): Flow<List<FoodEntity>> = rows.map { l -> l.filter { it.isFavorite && it.deletedAt == null } }
    override fun observeUserFoods(): Flow<List<FoodEntity>> =
        rows.map { l -> l.filter { it.source == FoodSource.USER.name && it.deletedAt == null }.sortedBy { it.nameVi } }
    override suspend fun getById(id: Long) = rows.value.firstOrNull { it.id == id }
    override suspend fun markUsed(id: Long, nowMillis: Long) {
        rows.value = rows.value.map { if (it.id == id) it.copy(lastUsedAt = nowMillis) else it }
    }
    override suspend fun setFavorite(id: Long, favorite: Boolean) {
        rows.value = rows.value.map { if (it.id == id) it.copy(isFavorite = favorite) else it }
    }
    override suspend fun insert(food: FoodEntity): Long {
        val id = if (food.id != 0L) food.id else nextId++
        rows.value = rows.value + food.copy(id = id)
        return id
    }
    override suspend fun update(food: FoodEntity) {
        rows.value = rows.value.map { if (it.id == food.id) food else it }
    }
    override suspend fun updateAll(foods: List<FoodEntity>) = foods.forEach { update(it) }
    override suspend fun softDeleteUserFood(id: Long, nowMillis: Long) {
        rows.value = rows.value.map { if (it.id == id && it.source != "SEED" && it.deletedAt == null) it.copy(deletedAt = nowMillis) else it }
    }
}

private class FakeSettingsDao(initial: SettingsEntity? = null) : SettingsDao {
    val state = MutableStateFlow(initial)
    override fun observe(): Flow<SettingsEntity?> = state
    override suspend fun get() = state.value
    override suspend fun upsert(settings: SettingsEntity) {
        state.value = settings
    }
}

class NutritionRepositoryTest {
    private val meals = FakeMealDao()
    private val foods = FakeFoodDao()
    private val settings = FakeSettingsDao()
    private var now = 1_000L
    private val repo = NutritionRepository(meals, settings, foods, clock = { now })

    private val pho = FoodEntity(
        id = 1, nameVi = "Phở bò", nameEn = "Beef pho", category = "Món Việt", descriptionVi = "",
        kcalPer100g = 100, proteinG = 6.0, carbG = 12.0, fatG = 3.0, normalizedName = "pho bo",
        servingSizeG = 450.0, servingUnit = "tô",
    )

    @Test
    fun `logging a food stores a FOOD entry and marks the food used`() = runTest {
        foods.insert(pho)
        val id = repo.logFood(pho, FoodPortion.Servings(1.0), MealSlot.BREAKFAST, epochDay = 20)

        val entry = meals.getForDay(20).single()
        assertEquals(id, entry.id)
        assertEquals(MealEntryType.FOOD.name, entry.entryType)
        assertEquals(450, entry.kcal)
        assertEquals("Bữa sáng", entry.slot)
        assertEquals(now, foods.getById(1)!!.lastUsedAt)
        assertEquals(listOf(1L), repo.observeRecentFoods().first().map { it.id })
    }

    @Test
    fun `manual entry and recipe log store their entry types`() = runTest {
        repo.logManual("Bánh cuốn", NutritionTotals(350, 10, 50, 8), MealSlot.LUNCH, 20)
        repo.addMeal("Cơm ức gà", NutritionTotals(600, 45, 70, 12), "Bữa trưa", recipeId = 9, servings = 2.0, epochDay = 20)
        val (manual, recipe) = meals.getForDay(20)
        assertEquals(MealEntryType.MANUAL.name, manual.entryType)
        assertNull(manual.foodId)
        assertEquals(MealEntryType.RECIPE.name, recipe.entryType)
        assertEquals(9L, recipe.recipeId)
        assertEquals(2.0, recipe.servings!!, 0.0)
    }

    @Test
    fun `delete is soft and restore brings the entry back`() = runTest {
        val id = repo.logManual("X", NutritionTotals(100), MealSlot.SNACK, 20)
        val entry = meals.getForDay(20).single()

        now = 2_000L
        repo.removeMeal(entry)
        assertTrue(meals.getForDay(20).isEmpty())
        assertEquals(2_000L, meals.rows.value.single { it.id == id }.deletedAt)
        assertEquals(0, repo.observeDay(20).first().totals.kcal)

        repo.restoreMeal(entry)
        assertEquals(listOf(id), meals.getForDay(20).map { it.id })
        assertEquals(100, repo.observeDay(20).first().totals.kcal)
    }

    @Test
    fun `editing a portion updates the snapshot in place`() = runTest {
        foods.insert(pho)
        repo.logFood(pho, FoodPortion.Servings(1.0), MealSlot.LUNCH, 20)
        val entry = meals.getForDay(20).single()
        repo.updateMeal(com.fitviet.app.domain.FoodPortions.reportion(entry, pho, FoodPortion.Servings(2.0)))
        val updated = meals.getForDay(20).single()
        assertEquals(entry.id, updated.id)
        assertEquals(900, updated.kcal)
    }

    @Test
    fun `repeat previous day copies only that slot, with undo`() = runTest {
        foods.insert(pho)
        repo.logFood(pho, FoodPortion.Servings(1.0), MealSlot.BREAKFAST, epochDay = 19)
        repo.logManual("Trà sữa", NutritionTotals(300), MealSlot.BREAKFAST, 19)
        repo.logManual("Cơm tấm", NutritionTotals(600), MealSlot.LUNCH, 19)
        repo.logManual("Đã xoá", NutritionTotals(50), MealSlot.BREAKFAST, 19)
        repo.removeMeal(meals.getForDay(19).last())

        now = 5_000L
        val ids = repo.repeatPreviousDay(MealSlot.BREAKFAST, epochDay = 20)

        val today = meals.getForDay(20)
        assertEquals(listOf("Phở bò", "Trà sữa"), today.map { it.nameVi })
        assertEquals(ids, today.map { it.id })
        assertEquals(750, repo.observeDay(20).first().totals.kcal)
        today.zip(meals.getForDay(19).take(2)).forEach { (copy, original) -> assertNotEquals(original.uuid, copy.uuid) }
        assertEquals(5_000L, foods.getById(1)!!.lastUsedAt)

        repo.removeMeals(ids)
        assertTrue(meals.getForDay(20).isEmpty())
        assertEquals(3, meals.getForDay(19).size)
    }

    @Test
    fun `copy day copies every slot to the target day, with undo`() = runTest {
        foods.insert(pho)
        repo.logFood(pho, FoodPortion.Servings(0.75), MealSlot.BREAKFAST, epochDay = 18)
        repo.logManual("Cơm tấm", NutritionTotals(600), MealSlot.LUNCH, 18)
        repo.logManual("Đã xoá", NutritionTotals(50), MealSlot.DINNER, 18)
        repo.removeMeal(meals.getForDay(18).last())
        repo.logManual("Đã có", NutritionTotals(100), MealSlot.SNACK, 20)

        now = 7_000L
        val ids = repo.copyDay(fromDay = 18, toDay = 20)

        val target = meals.getForDay(20)
        assertEquals(listOf("Đã có", "Phở bò", "Cơm tấm"), target.map { it.nameVi })
        assertEquals(listOf("Bữa sáng", "Bữa trưa"), target.drop(1).map { it.slot })
        assertEquals(0.75, target[1].servings!!, 0.0)
        assertEquals(2, ids.size)
        assertEquals(7_000L, foods.getById(1)!!.lastUsedAt)
        assertEquals(2, meals.getForDay(18).size)

        repo.removeMeals(ids)
        assertEquals(listOf("Đã có"), meals.getForDay(20).map { it.nameVi })
    }

    @Test
    fun `copy day onto itself or from an empty day does nothing`() = runTest {
        repo.logManual("X", NutritionTotals(100), MealSlot.SNACK, 20)
        assertTrue(repo.copyDay(20, 20).isEmpty())
        assertTrue(repo.copyDay(15, 20).isEmpty())
        assertEquals(1, meals.rows.value.size)
    }

    @Test
    fun `observeRange returns live entries of the week`() = runTest {
        repo.logManual("A", NutritionTotals(100), MealSlot.SNACK, 14)
        repo.logManual("B", NutritionTotals(200), MealSlot.SNACK, 16)
        repo.logManual("C", NutritionTotals(300), MealSlot.SNACK, 21)
        assertEquals(listOf("A", "B"), repo.observeRange(14, 20).first().map { it.nameVi })
    }

    @Test
    fun `repeat with nothing yesterday is a no-op`() = runTest {
        assertTrue(repo.repeatPreviousDay(MealSlot.DINNER, 20).isEmpty())
        assertTrue(meals.rows.value.isEmpty())
    }

    @Test
    fun `user foods can be created, edited and soft deleted, seed foods cannot`() = runTest {
        foods.insert(pho)
        val created = repo.createUserFood(UserFoodValues("Canh chua mẹ nấu", 50, 4.0, 5.0, 1.5, 400.0, "tô"))
        assertEquals(FoodSource.USER.name, created.source)
        assertEquals("canh chua me nau", created.normalizedName)
        assertEquals(listOf(created.id), repo.observeUserFoods().first().map { it.id })

        val edited = repo.updateUserFood(created, UserFoodValues("Canh chua cá", 60, 5.0, 5.0, 2.0, 400.0, "tô"))!!
        assertEquals("canh chua ca", foods.getById(created.id)!!.normalizedName)
        assertEquals(60, edited.kcalPer100g)
        assertNull(repo.updateUserFood(pho, UserFoodValues("Hack", 1, 0.0, 0.0, 0.0, null, null)))

        repo.deleteUserFood(edited)
        repo.deleteUserFood(pho)
        assertTrue(repo.observeUserFoods().first().isEmpty())
        assertEquals(listOf(1L), repo.observeFoods().first().map { it.id })
        assertTrue(foods.getById(created.id)!!.deletedAt != null)
    }

    @Test
    fun `day totals are compared against personal targets`() = runTest {
        settings.state.value = SettingsEntity(targetKcal = 1800, targetProteinG = 120, targetCarbG = 180, targetFatG = 60)
        repo.logManual("A", NutritionTotals(900, 60, 90, 30), MealSlot.LUNCH, 20)
        val data = repo.observeDay(20).first()
        assertEquals(1800, data.targets.kcal)
        assertTrue(data.hasBodyProfile)
        assertEquals(50, data.totals.kcalPercent(data.targets))
        assertEquals(50, data.totals.proteinPercent(data.targets))
    }

    @Test
    fun `favourites toggle`() = runTest {
        foods.insert(pho)
        repo.setFavorite(pho, true)
        assertEquals(listOf(1L), repo.observeFavoriteFoods().first().map { it.id })
        repo.setFavorite(pho.copy(isFavorite = true), false)
        assertTrue(repo.observeFavoriteFoods().first().isEmpty())
    }
}
