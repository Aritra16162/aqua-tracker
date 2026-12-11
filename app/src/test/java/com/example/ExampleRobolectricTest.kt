package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AquaTrackDatabase
import com.example.data.local.WaterIntakeEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("AquaTrack", appName)
    }

    @Test
    fun `room database persists and deletes water intake entry`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AquaTrackDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.aquaTrackDao()
            val entity = WaterIntakeEntity(
                id = "test_1",
                quantityMl = 500,
                date = "2026-12-11",
                timestampMillis = 1765450000000L,
                note = "Morning"
            )
            dao.upsertWaterIntake(entity)
            val saved = dao.observeAllWaterIntake().first()
            assertEquals(1, saved.size)
            assertEquals(500, saved.first().quantityMl)

            dao.deleteWaterIntakeById("test_1")
            val afterDelete = dao.observeAllWaterIntake().first()
            assertEquals(0, afterDelete.size)
        } finally {
            db.close()
        }
    }
}
