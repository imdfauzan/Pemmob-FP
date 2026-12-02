@file:androidx.annotation.OptIn(androidx.camera.view.TransformExperimental::class)

package com.lumiposture.app.data.sensor

import androidx.camera.view.transform.CoordinateTransform
import androidx.camera.view.transform.OutputTransform
import com.lumiposture.app.domain.model.NormalizedPoint

data class FaceOverlayFrame(
    val landmarks: List<NormalizedPoint>,
    val leftIris: NormalizedPoint?,
    val rightIris: NormalizedPoint?,
    val width: Int,
    val height: Int,
    val sourceTransform: OutputTransform,
) {
    fun mapPoint(point: NormalizedPoint, transform: CoordinateTransform): FloatArray =
        floatArrayOf(point.x * width, point.y * height).also(transform::mapPoints)
}
