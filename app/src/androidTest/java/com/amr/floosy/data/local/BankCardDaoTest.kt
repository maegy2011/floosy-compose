package com.amr.floosy.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.amr.floosy.data.local.entity.BankCardEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BankCardDaoTest {

    private lateinit var db: FloosyDatabase
    private lateinit var dao: BankCardDao

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            FloosyDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = db.bankCardDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun insertAndGetAll() = runBlocking {
        val card = BankCardEntity(id = "1", name = "TestCard", balance = 50.0)
        dao.insert(card)
        val all = dao.getAll().first()
        assertEquals(1, all.size)
        assertEquals("TestCard", all[0].name)
    }

    @Test
    fun deleteById() = runBlocking {
        val card = BankCardEntity(id = "2", name = "ToDelete")
        dao.insert(card)
        dao.deleteById("2")
        val all = dao.getAll().first()
        assertEquals(0, all.size)
    }

    @Test
    fun getById() = runBlocking {
        val card = BankCardEntity(id = "3", name = "FindMe")
        dao.insert(card)
        val found = dao.getById("3")
        assertEquals("FindMe", found?.name)
    }
}