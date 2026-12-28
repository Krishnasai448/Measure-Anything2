package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.ConfidenceLevel
import com.example.core.model.MeasurementPoint
import com.example.core.model.PointSource
import com.example.core.model.Vec3
import com.example.data.local.MeasureAnythingDatabase
import com.example.data.local.MeasurementEntity
import com.example.data.repository.MeasurementHistoryRepository
import com.example.data.serialization.MeasurementJsonCodec
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36]) // Pinned to 36 for Robolectric 4.16.1 compatibility
class ExampleRobolectricTest {

    private lateinit var db: MeasureAnythingDatabase
    private lateinit var repo: MeasurementHistoryRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, MeasureAnythingDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = MeasurementHistoryRepository(db.measurementDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `app name matches MeasureAnything`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("MeasureAnything", context.getString(R.string.app_name))
    }

    @Test
    fun `room repository saves searches updates and deletes measurements`() = runTest {
        val id = repo.save(
            MeasurementEntity(
                name = "Dining Table Length",
                type = "QUICK",
                primaryValue = 1.85,
                unitCode = "cm",
                notes = "Oak dining table"
            )
        )
        val loaded = repo.getById(id)
        assertNotNull(loaded)
        assertEquals("Dining Table Length", loaded!!.name)

        val searchResults = repo.search("Dining", null).first()
        assertEquals(1, searchResults.size)

        val filteredOut = repo.search("Dining", "AREA").first()
        assertEquals(0, filteredOut.size)

        repo.updateMeta(id, "Kitchen Table", "Updated note")
        val updated = repo.getById(id)
        assertEquals("Kitchen Table", updated!!.name)
        assertEquals("Updated note", updated.notes)

        repo.deleteById(id)
        assertNull(repo.getById(id))
    }

    @Test
    fun `json codec round trips AR world points accurately`() {
        val points = listOf(
            MeasurementPoint(1L, Vec3(1.23f, -0.45f, 2.67f), PointSource.DEPTH, ConfidenceLevel.HIGH, "L1", 100L),
            MeasurementPoint(2L, Vec3(2.23f, -0.45f, 2.67f), PointSource.PLANE, ConfidenceLevel.MEDIUM, "L2", 200L)
        )
        val encoded = MeasurementJsonCodec.encodePoints(points)
        val decoded = MeasurementJsonCodec.decodePoints(encoded)
        assertEquals(2, decoded.size)
        assertEquals(1.23f, decoded[0].position.x, 1e-4f)
        assertEquals(PointSource.DEPTH, decoded[0].source)
        assertEquals("L2", decoded[1].axisLabel)
    }

    @Test
    fun `capability manager safely detects missing ARCore and Play Store install service`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = com.example.ar.DeviceCapabilityManager(context)
        val capabilities = manager.checkCapabilities(forceRefresh = true)
        assertEquals(false, manager.isArCoreInstalled())
        assertEquals(false, manager.isPlayStoreInstallServiceAvailable())
        assertEquals(com.example.core.model.ArSupportState.UNSUPPORTED_DEVICE, capabilities.arSupportState)
        assertEquals(false, capabilities.canLaunchArSession)
    }
}
