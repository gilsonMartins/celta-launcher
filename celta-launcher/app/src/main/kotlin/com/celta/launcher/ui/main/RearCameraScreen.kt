package com.celta.launcher.ui.main

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat

/**
 * Tela cheia da câmera de ré. Exibida enquanto a marcha "R" estiver engatada.
 * Prioriza câmera externa (USB/UVC), depois traseira, depois qualquer disponível.
 */
@Composable
fun RearCameraScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var error by remember { mutableStateOf<String?>(null) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { hasPermission = it }

    LaunchedEffect(Unit) {
        if (!hasPermission) launcher.launch(Manifest.permission.CAMERA)
    }

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        if (hasPermission) {
            CameraPreview(onError = { error = it }, modifier = Modifier.fillMaxSize())
        } else {
            error = "Permissão de câmera necessária"
        }

        Text(
            text = "🅡  CÂMERA DE RÉ",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
                .background(Color(0xAAFF1744), RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )

        error?.let {
            Text(
                text = "⚠️ $it",
                color = Color(0xFFFF9100),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@SuppressLint("MissingPermission")
private class RearCameraSessionController(
    context: Context,
    private val onError: (String) -> Unit
) {
    private val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private var thread: HandlerThread? = null
    private var handler: Handler? = null
    private var device: CameraDevice? = null
    private var session: CameraCaptureSession? = null

    fun start() {
        if (thread != null) return
        val t = HandlerThread("RearCamera").apply { start() }
        thread = t
        handler = Handler(t.looper)
    }

    fun closeCamera() {
        runCatching { session?.close() }
        runCatching { device?.close() }
        session = null
        device = null
    }

    fun release() {
        closeCamera()
        thread?.quitSafely()
        thread = null
        handler = null
    }

    fun open(texture: SurfaceTexture) {
        val h = handler ?: return
        val id = pickCameraId(manager)
        if (id == null) {
            onError("Nenhuma câmera encontrada")
            return
        }
        runCatching {
            val map = manager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            val size = map?.getOutputSizes(SurfaceTexture::class.java)
                ?.filter { it.width <= 1280 }
                ?.maxByOrNull { it.width * it.height }
            if (size != null) texture.setDefaultBufferSize(size.width, size.height)

            manager.openCamera(id, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    device = camera
                    val surface = Surface(texture)
                    val request = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW)
                        .apply { addTarget(surface) }
                    @Suppress("DEPRECATION")
                    camera.createCaptureSession(
                        listOf(surface),
                        object : CameraCaptureSession.StateCallback() {
                            override fun onConfigured(s: CameraCaptureSession) {
                                session = s
                                runCatching { s.setRepeatingRequest(request.build(), null, h) }
                            }

                            override fun onConfigureFailed(s: CameraCaptureSession) {
                                onError("Falha ao configurar a câmera")
                            }
                        },
                        h
                    )
                }

                override fun onDisconnected(camera: CameraDevice) {
                    camera.close()
                    onError("Câmera desconectada")
                }

                override fun onError(camera: CameraDevice, code: Int) {
                    camera.close()
                    onError("Erro na câmera ($code)")
                }
            }, h)
        }.onFailure { onError("Não foi possível abrir a câmera") }
    }
}

@Composable
private fun CameraPreview(onError: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val controller = remember(context) { RearCameraSessionController(context, onError) }

    DisposableEffect(controller) {
        controller.start()
        onDispose { controller.release() }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).apply {
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) = controller.open(st)
                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) = Unit
                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                        controller.closeCamera()
                        return true
                    }
                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                }
            }
        }
    )
}

private fun pickCameraId(manager: CameraManager): String? {
    val ids = runCatching { manager.cameraIdList.toList() }.getOrDefault(emptyList())
    fun facing(id: String) = manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING)
    return ids.firstOrNull { facing(it) == CameraCharacteristics.LENS_FACING_EXTERNAL }
        ?: ids.firstOrNull { facing(it) == CameraCharacteristics.LENS_FACING_BACK }
        ?: ids.firstOrNull()
}
