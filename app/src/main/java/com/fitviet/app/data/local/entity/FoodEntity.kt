package com.fitviet.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fitviet.app.data.local.SyncIds
import com.fitviet.app.domain.FoodSource

/** A food reference entry shown on the Handbook's (Gate 25) food section — read-only reference
 * content, not tied to meal logging (see [MealEntity] for that). Also the ingredient catalog for
 * the Nutrition module's real Recipe system (Gate B1+) — [RecipeIngredientEntity] rows reference
 * this table's [id] and scale [kcalPer100g]/[proteinG]/[carbG]/[fatG] by grams used. */
@Entity(
    tableName = "foods",
    indices = [Index("lastUsedAt"), Index(value = ["uuid"], unique = true)],
)
data class FoodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nameVi: String,
    val nameEn: String,
    /** Free-text ingredient-type grouping label (e.g. "Thịt", "Cá & hải sản", "Rau củ" — see the
     * curated list in [com.fitviet.app.data.local.seed.SeedData.foods], Gate E7 recategorized this
     * from an earlier macro-nutrient taxonomy to real ingredient types). Used both by the Handbook's
     * (Gate 25/E7) category-drilldown grouping and, pre-Gate-5b-i, the retired `FoodsScreen`'s
     * filter chips — not purely a static display label. */
    val category: String,
    val descriptionVi: String,
    val kcalPer100g: Int,
    val proteinG: Double,
    val carbG: Double,
    val fatG: Double,
    /** Lowercase, diacritic-stripped [nameVi] (see [com.fitviet.app.util.normalizeVietnamese]) —
     * computed once at insert time, used for accent-insensitive search (Gate B1; consumed by the
     * Nutrition module's own search fields, e.g. `NutritionLibraryScreen`'s as of Gate 5b-i). */
    val normalizedName: String = "",
    /** Null for foods that only make sense "per 100g" (most raw ingredients); set for foods with a
     * natural discrete unit (e.g. "1 quả trứng" ≈ 50g), letting recipe authoring express quantities
     * in that unit rather than always in grams. */
    val servingSizeG: Double? = null,
    val servingUnit: String? = null,
    /** Per 100g, defaults to 0.0 for the pre-Gate-B1 seeded rows that never tracked fiber. */
    val fiberG: Double = 0.0,
    /** Cuisine/dietary/filter tags (e.g. "món Việt", "chay") — reuses [com.fitviet.app.data.local.Converters]'s
     * existing `List<String>` JSON-array converter. */
    val tags: List<String> = emptyList(),
    /** Provenance: a [FoodSource] name — SEED for shipped rows, USER for foods the user adds. */
    val source: String = FoodSource.SEED.name,
    /** P1-5 "recent foods" and favourites. */
    val isFavorite: Boolean = false,
    val lastUsedAt: Long? = null,
    /** Reserved for barcode lookup ([FoodSource.BARCODE]); unused for now. */
    val barcode: String? = null,
    /** P1-12 sync identity: stable across devices, unlike [id]. */
    val uuid: String = SyncIds.newUuid(),
    /** Last local write (epoch millis). A trigger bumps it on every UPDATE, see [com.fitviet.app.data.local.SyncSchema]. */
    val updatedAt: Long = System.currentTimeMillis(),
    /** Soft-delete time. A row with a value is hidden from every read query. */
    val deletedAt: Long? = null,
)
