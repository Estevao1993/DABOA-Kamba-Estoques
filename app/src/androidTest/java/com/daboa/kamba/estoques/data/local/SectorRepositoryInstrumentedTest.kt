package com.daboa.kamba.estoques.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SectorRepositoryInstrumentedTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: SectorRepository

    @Before fun setUp() {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        repository = SectorRepository(database)
    }

    @After fun tearDown() { database.close() }

    @Test fun createRejectsDuplicatesIgnoringCaseAndAccents() = runBlocking {
        assertTrue(repository.create("Armazém") is SectorResult.Success)
        assertEquals(SectorResult.DuplicateName, repository.create("ARMAZEM"))
    }

    @Test fun renameAndDeactivateKeepHistoricalRecord() = runBlocking {
        val created = repository.create("Cozinha", 100L) as SectorResult.Success
        val renamed = repository.rename(created.sector.id, "Cozinha principal", 200L) as SectorResult.Success
        assertEquals("Cozinha principal", renamed.sector.name)
        val deactivated = repository.deactivate(created.sector.id, 300L) as SectorResult.Success
        assertFalse(deactivated.sector.isActive)
        assertTrue(repository.listActive().isEmpty())
        assertEquals("Cozinha principal", database.sectorDao().findById(created.sector.id)?.name)
    }

    @Test fun invalidNameDoesNotCreateRecord() = runBlocking {
        assertTrue(repository.create(" ").let { it is SectorResult.Invalid })
        assertTrue(repository.listActive().isEmpty())
    }

    @Test fun searchFindsActiveSectorByNormalizedText() = runBlocking {
        repository.create("Depósito central")
        assertEquals(1, repository.search("DEPOSITO").size)
    }
}
