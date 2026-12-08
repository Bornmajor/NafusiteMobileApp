package com.majasociet.nafusitemobileapp.features.products.domain.search

import com.majasociet.nafusitemobileapp.features.products.domain.models.Category
import com.majasociet.nafusitemobileapp.features.products.domain.models.Product
import org.junit.Assert.assertEquals
import org.junit.Test

class ProductSearchTest {

    private val categories = listOf(Category("rings", "Rings"), Category("necklaces", "Necklaces"))
    private val goldRing = Product(id = "1", name = "Gold Band", description = "Plain polished", category = "rings")
    private val silverNecklace = Product(id = "2", name = "Silver Chain", description = "Thin and light", category = "necklaces")
    private val products = listOf(goldRing, silverNecklace)

    @Test
    fun `blank query matches nothing`() {
        assertEquals(emptyList<Product>(), searchProducts(products, categories, "   "))
    }

    @Test
    fun `matches the product name ignoring case`() {
        assertEquals(listOf(goldRing), searchProducts(products, categories, "gOLD"))
    }

    @Test
    fun `matches the description`() {
        assertEquals(listOf(silverNecklace), searchProducts(products, categories, "thin"))
    }

    @Test
    fun `matches the category title`() {
        assertEquals(listOf(goldRing), searchProducts(products, categories, "rings"))
    }

    @Test
    fun `every word must match somewhere`() {
        assertEquals(listOf(silverNecklace), searchProducts(products, categories, "silver necklaces"))
        assertEquals(emptyList<Product>(), searchProducts(products, categories, "gold necklaces"))
    }

    @Test
    fun `returns nothing when no product matches`() {
        assertEquals(emptyList<Product>(), searchProducts(products, categories, "diamond"))
    }

    @Test
    fun `still matches name and description when categories are unknown`() {
        assertEquals(listOf(goldRing), searchProducts(products, emptyList(), "polished"))
    }
}
