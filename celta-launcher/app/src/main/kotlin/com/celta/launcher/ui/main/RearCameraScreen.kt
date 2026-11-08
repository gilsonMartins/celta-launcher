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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.celta.launcher.ui.designsystem.atoms.AutomotiveButton
import com.celta.launcher.ui.designsystem.atoms.AutomotiveIcon
import com.celta.launcher.ui.designsystem.atoms.DistanceGuideLines
import com.celta.launcher.ui.designsystem.organisms.CameraOverlayHUD
import com.celta.launcher.ui.designsystem.tokens.AutomotiveColors
import com.celta.launcher.ui.designsystem.tokens.AutomotiveSpacing
import com.celta.launcher.ui.designsystem.tokens.AutomotiveTypography

/**
 * Tela cheia da câmera de ré refatorada em Atomic Design.
 * Exibida automaticamente quando a marcha "R" estiver engatada ou ativada manualmente.
 * Inclui guias dinâmicas com perspectiva veicular, sensor HUD e controles com alvos >= 56dp.
 */
@Composable
fun RearCameraScreen(
    modifier: Modifier = Modifier,
    steeringAngleDegree: Float = 0f,
    onDismiss: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var error by remember { mutableStateOf<String?>(null) }
    var showGuides by remember { mutableStateOf(true) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { hasPermission = it }

    LaunchedEffect(Unit) {
        if (!hasPermission) launcher.launch(Manifest.permission.CAMERA)
    }

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        if (hasPermission) {
            CameraPreview(onError = { error = it }, modifier = Modifier.fillMaxSize())
            // 1. Átomo: Linhas guia de manobra
            DistanceGuideLines(
                steeringAngleDegree = steeringAngleDegree,
                showGuides = showGuides,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 2. Organismo: Overlay HUD com telemetria de ré, avisos regulatórios e alternador
        CameraOverlayHUD(
            showGuides = showGuides,
            onToggleGuides = { showGuides = !showGuides },
            onDismissManual = onDismiss,
            modifier = Modifier.fillMaxSize()
        )

        // 3. Fallback atômico para ausência de permissão ou erro de hardware
        if (!hasPermission || error != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.82f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .widthIn(max = 440.dp)
                        .padding(AutomotiveSpacing.spacingLarge)
                ) {
                    AutomotiveIcon(
                        imageVector = if (!hasPermission) Icons.Default.CameraAlt else Icons.Default.Warning,
                        contentDescription = "Alerta de Câmera",
                        tint = if (!hasPermission) AutomotiveColors.CyanAccent else AutomotiveColors.Warning,
                        size = 56.dp
                    )
                    Spacer(modifier = Modifier.height(AutomotiveSpacing.spacingMedium))
                    Text(
                        text = if (!hasPermission) "Acesso à Câmera Necessário" else "Câmera Indisponível",
                        style = AutomotiveTypography.TitleMedium,
                        color = AutomotiveColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(AutomotiveSpacing.spacingSmall))
                    Text(
                        text = if (!hasPermission) {
                            "Para exibir o vídeo de manobra e as linhas guias, autorize o acesso à câmera neste dispositivo."
                        } else {
                            error ?: "Nenhum sinal de vídeo recebido da câmera de ré USB ou integrada."
                        },
                        style = AutomotiveTypography.BodyMedium,
                        color = AutomotiveColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    Spacer(modifier = Modifier.height(AutomotiveSpacing.spacingLarge))
                    if (!hasPermission) {
                        AutomotiveButton(
                            text = "Autorizar Câmera",
                            icon = Icons.Default.CameraAlt,
                            onClick = { launcher.launch(Manifest.permission.CAMERA) }
                        )
                    }
                }
            }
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
