@file:androidx.annotation.OptIn(androidx.camera.view.TransformExperimental::class)

package com.lumiposture.app

import android.graphics.Matrix
import android.graphics.Rect
import android.util.Size
import androidx.camera.core.ImageInfo
import androidx.camera.core.ImageProxy
import androidx.camera.view.transform.CoordinateTransform
import androidx.camera.view.transform.ImageProxyTransformFactory
import androidx.camera.view.transform.OutputTransform
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.lumiposture.app.data.sensor.FaceOverlayFrame
import com.lumiposture.app.domain.model.NormalizedPoint
import java.lang.reflect.Proxy
import org.junit.Assert.assertArrayEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FaceOverlayTransformTest {
    @Test fun rotation90SquarePreview() = checkProjection(
        rotation = 90, crop = Rect(80, 0, 560, 480), viewHeight = 1080f,
        expected = floatArrayOf(405f, 270f),
    )

    @Test fun rotation270SquarePreview() = checkProjection(
        rotation = 270, crop = Rect(80, 0, 560, 480), viewHeight = 1080f,
        expected = floatArrayOf(675f, 810f),
    )

    @Test fun rotation90TallPreview() = checkProjection(
        rotation = 90, crop = Rect(0, 90, 640, 390), viewHeight = 2304f,
        expected = floatArrayOf(324f, 720f),
    )

    @Test fun rotation270TallPreview() = checkProjection(
        rotation = 270, crop = Rect(0, 90, 640, 390), viewHeight = 2304f,
        expected = floatArrayOf(756f, 1584f),
    )

    private fun checkProjection(rotation: Int, crop: Rect, viewHeight: Float, expected: FloatArray) {
        val info = proxy<ImageInfo> { method ->
            when (method) {
                "getRotationDegrees" -> rotation
                else -> error("Unexpected ImageInfo call: $method")
            }
        }
        val image = proxy<ImageProxy> { method ->
            when (method) {
                "getWidth" -> 640
                "getHeight" -> 480
                "getCropRect" -> crop
                "getImageInfo" -> info
                else -> error("Unexpected ImageProxy call: $method")
            }
        }
        val source = ImageProxyTransformFactory().apply {
            isUsingRotationDegrees = true
        }.getOutputTransform(image)

        // Preview's normalized viewport includes the front-camera mirror after rotation.
        val corners = if (rotation == 90) {
            floatArrayOf(0f, 0f, 0f, viewHeight, 1080f, viewHeight, 1080f, 0f)
        } else {
            floatArrayOf(1080f, viewHeight, 1080f, 0f, 0f, 0f, 0f, viewHeight)
        }
        val target = OutputTransform(Matrix().apply {
            setPolyToPoly(floatArrayOf(-1f, -1f, 1f, -1f, 1f, 1f, -1f, 1f), 0, corners, 0, 4)
        }, Size(crop.width(), crop.height()))

        // Sensor point (200, 180), expressed in the full upright image MediaPipe sees.
        val point = if (rotation == 90) NormalizedPoint(300f / 480f, 200f / 640f)
            else NormalizedPoint(180f / 480f, 440f / 640f)
        val frame = FaceOverlayFrame(emptyList(), null, null, 480, 640, source)
        assertArrayEquals(expected, frame.mapPoint(point, CoordinateTransform(source, target)), 0.01f)
    }

    private inline fun <reified T> proxy(crossinline result: (String) -> Any): T =
        Proxy.newProxyInstance(T::class.java.classLoader, arrayOf(T::class.java)) { _, method, _ ->
            result(method.name)
        } as T
}
