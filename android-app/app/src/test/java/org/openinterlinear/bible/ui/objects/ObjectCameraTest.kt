package org.openinterlinear.bible.ui.objects

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.openinterlinear.bible.three.Eye
import org.openinterlinear.bible.three.Mesh
import org.openinterlinear.bible.three.cornersOf
import java.nio.ByteBuffer
import java.nio.IntBuffer
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

class ObjectCameraTest {
    /** How high the eye is above the ground. */
    private fun height(middle: Float, up: Float, away: Float, pitch: Float): Double {
        val b = Math.toRadians(pitch.toDouble())
        return middle + up * cos(b) + away * sin(b)
    }

    @Test
    fun theEyeNeverSinksIntoTheGround() {
        // An ark of a metre and a half, the Temple, Noah's ark, a coin; the sheet covers part of the picture, and a drag moves the point looked at.
        for ((top, away) in listOf(1.5f to 5f, 17f to 120f, 14.6f to 300f, 0.01f to 0.2f)) for (up in listOf(0f, -0.1f * away, -0.3f * away, 0.2f * away)) {
            val lowest = lowestPitch(top / 2, up, away)
            assertEquals(0.015 * away, height(top / 2, up, away, lowest), 0.001 * away)
            assertTrue(height(top / 2, up, away, lowest + 5) > 0.015 * away)
        }
    }

    /** An eye [away] metres from the point ([x], [y], [z]), like orbit(), whose matrices come from Android. */
    @Test fun `stays on the side of someone who stands before something great`() {
        val camera = ObjectCamera(homeYaw = 28f, homePitch = 16f)
        camera.before = true
        repeat(20) { camera.turn(Offset(300f, 0f), 1000f) }
        assertEquals(-17f, camera.yaw, 0.01f)
        repeat(20) { camera.turn(Offset(-300f, 0f), 1000f) }
        assertEquals(63f, camera.yaw, 0.01f)
        camera.before = false
        camera.turn(Offset(-1000f, 0f), 1000f)
        assertEquals(323f, camera.yaw, 0.01f)
    }

    private fun eye(x: Float, y: Float, z: Float, away: Float, yaw: Float, pitch: Float): Eye {
        val a = Math.toRadians(yaw.toDouble()).toFloat()
        val b = Math.toRadians(pitch.toDouble()).toFloat()
        val turn = floatArrayOf(
            cos(a), -sin(b) * sin(a), cos(b) * sin(a), 0f,
            0f, cos(b), sin(b), 0f,
            -sin(a), -sin(b) * cos(a), cos(b) * cos(a), 0f,
            0f, 0f, 0f, 1f,
        )
        return Eye(x + away * cos(b) * sin(a), y + away * sin(b), z + away * cos(b) * cos(a), turn, 30f)
    }

    @Test
    fun aNameStandsWhereItsPointIsSeen() {
        for (yaw in listOf(0f, 35f, 180f, -120f)) for (pitch in listOf(0f, 20f, 80f)) {
            val eye = eye(3f, 1f, -7f, 20f, yaw, pitch)
            val middle = eye.onPicture(3f, 1f, -7f, 1000, 2000)!!
            assertEquals(500f, middle.x, 0.1f)
            assertEquals(1000f, middle.y, 0.1f)
            assertTrue("what is higher stands higher", eye.onPicture(3f, 2f, -7f, 1000, 2000)!!.y < middle.y)
        }
        // Seen from the front, what is to the right is on the right, and 1.7 m at 20 m has its true size.
        val front = eye(0f, 0f, 0f, 20f, 0f, 0f)
        assertTrue(front.onPicture(1f, 0f, 0f, 1000, 2000)!!.x > 500f)
        val tall = front.onPicture(0f, 0f, 0f, 1000, 2000)!!.y - front.onPicture(0f, 1.7f, 0f, 1000, 2000)!!.y
        assertEquals(1.7 / 20 / tan(Math.toRadians(15.0)) * 1000, tall.toDouble(), 0.1)
        assertNull("nothing stands behind the viewer", front.onPicture(0f, 0f, 25f, 1000, 2000))
    }

    @Test
    fun twoHousesSideBySideFitTogether() {
        fun mesh(low: FloatArray, high: FloatArray) = Mesh(ByteBuffer.allocate(0), IntBuffer.allocate(0), emptyList(), low, high, 1)
        val (low, high) = cornersOf(mesh(floatArrayOf(-5f, 0f, -10f), floatArrayOf(5f, 14f, 10f)), mesh(floatArrayOf(-20f, -1f, -30f), floatArrayOf(20f, 50f, 8f)), floatArrayOf(40f, 0f, 2f))
        assertArrayEquals(floatArrayOf(-5f, -1f, -28f), low, 0f)
        assertArrayEquals(floatArrayOf(60f, 50f, 10f), high, 0f)
    }
}
