package com.yappay.app.ui.components

import com.yappay.app.data.CategoryEntity
import com.yappay.app.domain.Category
import com.yappay.app.domain.CategoryRef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CategoryPickerTest {

    private val categories: List<CategoryRef> = listOf(
        CategoryRef.of(Category.FOOD),
        CategoryRef.of(Category.GROCERIES),
        CategoryRef.of(Category.BILLS),
        CategoryRef.custom(CategoryEntity(id = 7, name = "Pet care", color = 0xFFB4623A)),
    )

    @Test
    fun blankQueryReturnsEveryCategoryInOrder() {
        assertEquals(categories, filterCategories(categories, ""))
        assertEquals(categories, filterCategories(categories, "   "))
    }

    @Test
    fun searchIsCaseInsensitiveAndTrimsWhitespace() {
        assertEquals(
            listOf(categories[2]),
            filterCategories(categories, "  bill "),
        )
    }

    @Test
    fun searchMatchesInsideLabelsIncludingCustomCategories() {
        assertEquals(
            listOf(categories[0], categories[1]),
            filterCategories(categories, "o"),
        )
        assertEquals(
            listOf(categories[3]),
            filterCategories(categories, "PET"),
        )
        assertEquals(
            listOf(categories[3]),
            filterCategories(categories, "car"),
        )
    }

    @Test
    fun searchWithNoMatchesReturnsEmptyList() {
        assertTrue(filterCategories(categories, "zzz").isEmpty())
    }
}
