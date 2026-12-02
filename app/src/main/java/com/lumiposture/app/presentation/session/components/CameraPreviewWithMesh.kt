@file:androidx.annotation.OptIn(androidx.camera.view.TransformExperimental::class)

package com.lumiposture.app.presentation.session.components

import android.util.Size
import android.util.Log
import android.view.ViewGroup
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.camera.view.transform.CoordinateTransform
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.doOnLayout
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lumiposture.app.data.sensor.FaceLandmarkerHelper
import com.lumiposture.app.domain.model.NormalizedPoint
import com.lumiposture.app.presentation.theme.PaletteSunGold
import java.util.concurrent.Executors

@Composable
fun CameraPreviewWithMesh(
    faceLandmarkerHelper: FaceLandmarkerHelper,
    showMeshOverlay: Boolean,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val overlay by faceLandmarkerHelper.overlayFlow.collectAsStateWithLifecycle()
    var previewSize by remember { mutableStateOf(IntSize.Zero) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(lifecycleOwner, isActive, previewSize) {
        if (!isActive || previewSize == IntSize.Zero) {
            return@DisposableEffect onDispose {}
        }

        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)
        var disposed = false
        var provider: ProcessCameraProvider? = null
        var boundPreview: Preview? = null
        var boundAnalysis: ImageAnalysis? = null

        cameraProviderFuture.addListener({
            previewView.doOnLayout {
                if (disposed) return@doOnLayout
                runCatching {
                    val cameraProvider = cameraProviderFuture.get()
                    val viewPort = checkNotNull(previewView.viewPort)
                    val rotation = previewView.display.rotation
                    val preview = Preview.Builder().setTargetRotation(rotation).build().apply {
                        surfaceProvider = previewView.surfaceProvider
                    }

                    val resolutionSelector = ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                Size(640, 480),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                            ),
                        )
                        .build()

                    val imageAnalysis = ImageAnalysis.Builder()
                        .setTargetRotation(rotation)
                        .setResolutionSelector(resolutionSelector)
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                        .build()
                        .apply {
                            setAnalyzer(analysisExecutor) { imageProxy ->
                                faceLandmarkerHelper.analyzeImageProxy(imageProxy)
                            }
                        }

                    provider = cameraProvider
                    boundPreview = preview
                    boundAnalysis = imageAnalysis
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_FRONT_CAMERA,
                        UseCaseGroup.Builder()
                            .setViewPort(viewPort)
                            .addUseCase(preview)
                            .addUseCase(imageAnalysis)
                            .build(),
                    )
                }.onFailure {
                    Log.e("CameraPreviewWithMesh", "Camera binding failed", it)
                }
            }
        }, mainExecutor)

        onDispose {
            disposed = true
            boundAnalysis?.clearAnalyzer()
            provider?.unbind(*listOfNotNull(boundPreview, boundAnalysis).toTypedArray())
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize().onSizeChanged { previewSize = it },
        )

        val frame = overlay
        if (isActive && showMeshOverlay && frame != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val target = previewView.outputTransform ?: return@Canvas
                val transform = CoordinateTransform(frame.sourceTransform, target)

                fun mapPoint(pt: NormalizedPoint): Offset {
                    val mapped = frame.mapPoint(pt, transform)
                    return Offset(mapped[0], mapped[1])
                }

                frame.landmarks.forEach { pt ->
                    drawCircle(
                        color = Color.White.copy(alpha = 0.65f),
                        radius = 2.dp.toPx(),
                        center = mapPoint(pt),
                    )
                }

                listOfNotNull(frame.leftIris, frame.rightIris).forEach { iris ->
                    val center = mapPoint(iris)
                    drawCircle(
                        color = PaletteSunGold,
                        radius = 5.dp.toPx(),
                        center = center,
                        style = Stroke(width = 1.6.dp.toPx()),
                    )
                }

                if (frame.leftIris != null && frame.rightIris != null) {
                    drawLine(
                        color = PaletteSunGold.copy(alpha = 0.65f),
                        start = mapPoint(frame.leftIris),
                        end = mapPoint(frame.rightIris),
                        strokeWidth = 1.2.dp.toPx(),
                    )
                }
            }
        }
    }
}
