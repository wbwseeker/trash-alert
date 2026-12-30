package app.trashalert.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

private const val TEST_COLOR = 0xFFE53935.toInt()
private const val TEST_COLOR_2 = 0xFF1E88E5.toInt()

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PickupDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var typeDao: PickupTypeDao
    private lateinit var dateDao: PickupDateDao

    @Before
    fun createDb() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        typeDao = db.pickupTypeDao()
        dateDao = db.pickupDateDao()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun `upcoming excludes past dates and orders by date`() = runTest {
        val restmuell = "type-restmuell"
        typeDao.insert(PickupType(id = restmuell, name = "Restmüll", requiresPutOut = true, color = TEST_COLOR))
        val today = LocalDate.of(2026, 6, 15)

        dateDao.insert(PickupDate(typeId = restmuell, date = today.minusDays(1)))
        dateDao.insert(PickupDate(typeId = restmuell, date = today.plusDays(10)))
        dateDao.insert(PickupDate(typeId = restmuell, date = today))
        dateDao.insert(PickupDate(typeId = restmuell, date = today.plusDays(3)))

        val upcoming = dateDao.getUpcoming(today.toEpochDay())

        assertEquals(listOf(today, today.plusDays(3), today.plusDays(10)), upcoming.map { it.date })
    }

    @Test
    fun `upcoming joins the correct type fields`() = runTest {
        val papierFirmaA = "type-papier-a"
        val papierFirmaB = "type-papier-b"
        typeDao.insert(PickupType(id = papierFirmaA, name = "Papier – Firma A", requiresPutOut = true, color = TEST_COLOR))
        typeDao.insert(PickupType(id = papierFirmaB, name = "Papier – Firma B", requiresPutOut = false, color = TEST_COLOR_2))
        val today = LocalDate.of(2026, 6, 15)

        dateDao.insert(PickupDate(typeId = papierFirmaA, date = today))
        dateDao.insert(PickupDate(typeId = papierFirmaB, date = today.plusDays(1)))

        val upcoming = dateDao.getUpcoming(today.toEpochDay())

        val a = upcoming.first { it.typeId == papierFirmaA }
        val b = upcoming.first { it.typeId == papierFirmaB }
        assertEquals("Papier – Firma A", a.typeName)
        assertTrue(a.requiresPutOut)
        assertEquals("Papier – Firma B", b.typeName)
        assertTrue(!b.requiresPutOut)
        assertEquals(TEST_COLOR, a.color)
        assertEquals(TEST_COLOR_2, b.color)
    }

    @Test
    fun `dateCountForType reflects only dates for that type`() = runTest {
        val restmuell = "type-restmuell"
        val biomuell = "type-biomuell"
        typeDao.insert(PickupType(id = restmuell, name = "Restmüll", requiresPutOut = true, color = TEST_COLOR))
        typeDao.insert(PickupType(id = biomuell, name = "Biomüll", requiresPutOut = true, color = TEST_COLOR))

        dateDao.insert(PickupDate(typeId = restmuell, date = LocalDate.of(2026, 6, 15)))
        dateDao.insert(PickupDate(typeId = restmuell, date = LocalDate.of(2026, 6, 22)))

        assertEquals(2, typeDao.dateCountForType(restmuell))
        assertEquals(0, typeDao.dateCountForType(biomuell))
    }

    @Test
    fun `observeAll includes past and future dates`() = runTest {
        val restmuell = "type-restmuell"
        typeDao.insert(PickupType(id = restmuell, name = "Restmüll", requiresPutOut = true, color = TEST_COLOR))
        val today = LocalDate.of(2026, 6, 15)

        dateDao.insert(PickupDate(typeId = restmuell, date = today.minusDays(10)))
        dateDao.insert(PickupDate(typeId = restmuell, date = today))
        dateDao.insert(PickupDate(typeId = restmuell, date = today.plusDays(10)))

        val all = dateDao.observeAll().first()

        assertEquals(
            listOf(today.minusDays(10), today, today.plusDays(10)),
            all.map { it.date },
        )
    }

    @Test
    fun `inserting the same type and date twice is ignored`() = runTest {
        val restmuell = "type-restmuell"
        typeDao.insert(PickupType(id = restmuell, name = "Restmüll", requiresPutOut = true, color = TEST_COLOR))
        val date = LocalDate.of(2026, 6, 15)

        val firstRowId = dateDao.insert(PickupDate(typeId = restmuell, date = date))
        val secondRowId = dateDao.insert(PickupDate(typeId = restmuell, date = date))

        assertTrue(firstRowId != -1L)
        assertEquals(-1L, secondRowId)
        assertEquals(1, dateDao.observeAll().first().size)
    }

    @Test
    fun `the same date is fine for two different types`() = runTest {
        val restmuell = "type-restmuell"
        val biomuell = "type-biomuell"
        typeDao.insert(PickupType(id = restmuell, name = "Restmüll", requiresPutOut = true, color = TEST_COLOR))
        typeDao.insert(PickupType(id = biomuell, name = "Biomüll", requiresPutOut = true, color = TEST_COLOR))
        val date = LocalDate.of(2026, 6, 15)

        val firstRowId = dateDao.insert(PickupDate(typeId = restmuell, date = date))
        val secondRowId = dateDao.insert(PickupDate(typeId = biomuell, date = date))

        assertTrue(firstRowId != -1L)
        assertTrue(secondRowId != -1L)
        assertEquals(2, dateDao.observeAll().first().size)
    }

    @Test
    fun `updating a date to collide with another existing entry is ignored`() = runTest {
        val restmuell = "type-restmuell"
        typeDao.insert(PickupType(id = restmuell, name = "Restmüll", requiresPutOut = true, color = TEST_COLOR))
        val dateA = LocalDate.of(2026, 6, 15)
        val dateB = LocalDate.of(2026, 6, 22)

        val idA = "date-a"
        dateDao.insert(PickupDate(id = idA, typeId = restmuell, date = dateA))
        dateDao.insert(PickupDate(id = "date-b", typeId = restmuell, date = dateB))

        val rowsUpdated = dateDao.update(PickupDate(id = idA, typeId = restmuell, date = dateB))

        assertEquals(0, rowsUpdated)
        assertEquals(dateA, dateDao.getById(idA)?.date)
    }

    @Test
    fun `deleting a type cascades to its dates`() = runTest {
        val restmuell = "type-restmuell"
        typeDao.insert(PickupType(id = restmuell, name = "Restmüll", requiresPutOut = true, color = TEST_COLOR))
        val today = LocalDate.of(2026, 6, 15)
        dateDao.insert(PickupDate(typeId = restmuell, date = today))

        typeDao.delete(PickupType(id = restmuell, name = "Restmüll", requiresPutOut = true, color = TEST_COLOR))

        val upcoming = dateDao.getUpcoming(today.toEpochDay())
        assertTrue(upcoming.isEmpty())
    }
}
