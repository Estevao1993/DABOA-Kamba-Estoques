package com.daboa.kamba.estoques.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CategoryRepositoryInstrumentedTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: CategoryRepository

    @Before
    fun setUp() {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = CategoryRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun createRejectsDuplicateNamesIgnoringCaseAndAccents() = runBlocking {
        assertTrue(repository.create("Bebidas").isSuccess())
        assertEquals(CategoryResult.DuplicateName, repository.create("BÉBIDAS"))
    }

    @Test
    fun renameAndDeactivatePreserveRecordButRemoveItFromActiveList() = runBlocking {
        val created = repository.create("Limpeza", nowUtcMillis = 100L) as CategoryResult.Success
        val renamed = repository.rename(created.category.id, "Produtos de limpeza", nowUtcMillis = 200L)
        assertTrue(renamed is CategoryResult.Success)
        assertEquals("Produtos de limpeza", (renamed as CategoryResult.Success).category.name)

        val deactivated = repository.deactivate(created.category.id, nowUtcMillis = 300L)
        assertTrue(deactivated is CategoryResult.Success)
        assertFalse((deactivated as CategoryResult.Success).category.isActive)
        assertTrue(repository.listActive().isEmpty())
        assertEquals(created.category.id, database.categoryDao().findById(created.category.id)?.id)
    }

    @Test
    fun invalidNameDoesNotCreateCategory() = runBlocking {
        assertTrue(repository.create(" ").isInvalid())
        assertTrue(repository.listActive().isEmpty())
    }

    private fun CategoryResult.isSuccess() = this is CategoryResult.Success
    private fun CategoryResult.isInvalid() = this is CategoryResult.Invalid
}
