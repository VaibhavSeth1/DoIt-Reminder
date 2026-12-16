package com.vaibhavseth.doit.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.ImageFormat
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.TotalCaptureResult
import android.media.ImageReader
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.util.Size
import android.view.Surface
import android.view.TextureView
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vaibhavseth.doit.data.local.entity.AttachmentEntity
import com.vaibhavseth.doit.data.local.entity.AttachmentType
import com.vaibhavseth.doit.media.MediaRepository
import com.vaibhavseth.doit.security.PermissionHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

enum class InAppCameraMode { PHOTO, VIDEO }

@SuppressLint("MissingPermission")
@Composable
fun InAppCameraDialog(
    initialMode: InAppCameraMode,
    mediaRepository: MediaRepository,
    onCaptured: (AttachmentEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf(initialMode) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var isRecordingVideo by remember { mutableStateOf(false) }
    var recordElapsedMs by remember { mutableLongStateOf(0L) }
    var isCapturing by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val cameraManager = remember {
        context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    }

    val controller = remember { InAppCameraController(context, cameraManager) }
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }
    var previewTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(isRecordingVideo) {
        if (isRecordingVideo) {
            recordElapsedMs = 0L
            while (isRecordingVideo) {
                delay(250L)
                recordElapsedMs += 250L
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            controller.release()
        }
    }

    LaunchedEffect(useFrontCamera, previewTrigger, mode) {
        val tv = textureViewRef ?: return@LaunchedEffect
        if (tv.isAvailable && !isRecordingVideo) {
            controller.openCamera(
                textureView = tv,
                preferFront = useFrontCamera,
                forVideo = (mode == InAppCameraMode.VIDEO),
                onError = { msg -> cameraError = msg }
            )
        }
    }

    Dialog(
        onDismissRequest = {
            if (!isRecordingVideo) onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).apply {
                        textureViewRef = this
                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                                previewTrigger++
                            }
                            override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {}
                            override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                                controller.release()
                                return true
                            }
                            override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 20.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (isRecordingVideo) {
                            controller.stopVideoRecording(discard = true)
                            isRecordingVideo = false
                        }
                        onDismiss()
                    },
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close camera", tint = Color.White)
                }

                if (isRecordingVideo) {
                    Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFFDC2626)) {
                        Text(
                            text = "REC ${formatDuration(recordElapsedMs)}",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = mode == InAppCameraMode.PHOTO,
                            onClick = { mode = InAppCameraMode.PHOTO },
                            label = { Text("Photo") }
                        )
                        FilterChip(
                            selected = mode == InAppCameraMode.VIDEO,
                            onClick = { mode = InAppCameraMode.VIDEO },
                            label = { Text("Video") }
                        )
                    }
                }

                IconButton(
                    onClick = { if (!isRecordingVideo) useFrontCamera = !useFrontCamera },
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape)
                ) {
                    Icon(Icons.Default.Cameraswitch, contentDescription = "Switch camera", tint = Color.White)
                }
            }

            cameraError?.let { err ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.8f),
                    modifier = Modifier.align(Alignment.Center).padding(24.dp)
                ) {
                    Text(
                        text = err,
                        color = Color.White,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            // Bottom shutter controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .border(4.dp, Color.White, CircleShape)
                        .background(
                            when {
                                isRecordingVideo -> Color(0xFFDC2626)
                                mode == InAppCameraMode.VIDEO -> Color(0xFFEF4444)
                                else -> Color.White.copy(alpha = 0.9f)
                            }
                        )
                        .clickable(enabled = !isCapturing) {
                            val tv = textureViewRef ?: return@clickable
                            if (mode == InAppCameraMode.PHOTO) {
                                isCapturing = true
                                val dest = mediaRepository.createPrivatePhotoFile()
                                controller.takePhoto(
                                    destFile = dest,
                                    onSaved = { saved ->
                                        scope.launch {
                                            val att = mediaRepository.finalizePrivateFile(saved, AttachmentType.PHOTO)
                                            isCapturing = false
                                            if (att != null) {
                                                onCaptured(att)
                                            } else {
                                                Toast.makeText(context, "Could not save captured photo.", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    onError = { msg ->
                                        isCapturing = false
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                )
                            } else {
                                if (!isRecordingVideo) {
                                    val dest = mediaRepository.createPrivateVideoFile()
                                    val withAudio = PermissionHelper.hasMicrophonePermission(context)
                                    val started = controller.startVideoRecording(
                                        textureView = tv,
                                        destFile = dest,
                                        recordAudio = withAudio,
                                        onError = { msg ->
                                            isRecordingVideo = false
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                    if (started) isRecordingVideo = true
                                } else {
                                    val recorded = controller.stopVideoRecording(discard = false)
                                    isRecordingVideo = false
                                    if (recorded != null) {
                                        scope.launch {
                                            val att = mediaRepository.finalizePrivateFile(recorded, AttachmentType.VIDEO)
                                            if (att != null) {
                                                onCaptured(att)
                                            } else {
                                                Toast.makeText(context, "Video too short or failed to save.", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    } else {
                                        Toast.makeText(context, "Video could not be saved.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            isRecordingVideo -> Icons.Default.Stop
                            mode == InAppCameraMode.VIDEO -> Icons.Default.Videocam
                            else -> Icons.Default.PhotoCamera
                        },
                        contentDescription = "Capture",
                        tint = if (mode == InAppCameraMode.PHOTO && !isRecordingVideo) Color.Black else Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = when {
                        isRecordingVideo -> "Tap to stop recording"
                        mode == InAppCameraMode.VIDEO -> "Tap to record video"
                        else -> "Tap to take photo"
                    },
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

private class InAppCameraController(
    private val context: Context,
    private val cameraManager: CameraManager
) {
    private var bgThread: HandlerThread? = null
    private var bgHandler: Handler? = null
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var imageReader: ImageReader? = null
    private var mediaRecorder: MediaRecorder? = null
    private var currentVideoFile: File? = null
    private var currentCameraId: String? = null
    private var sensorOrientation: Int = 90
    private var isFront: Boolean = false
    private var previewSize: Size = Size(1280, 720)

    private fun ensureThread(): Handler {
        if (bgThread == null) {
            bgThread = HandlerThread("DoItCameraBg").also { it.start() }
            bgHandler = Handler(bgThread!!.looper)
        }
        return bgHandler!!
    }

    @SuppressLint("MissingPermission")
    fun openCamera(
        textureView: TextureView,
        preferFront: Boolean,
        forVideo: Boolean,
        onError: (String) -> Unit
    ) {
        closeCameraOnly()
        val handler = ensureThread()
        try {
            val ids = cameraManager.cameraIdList
            if (ids.isEmpty()) {
                onError("No camera hardware detected on this device.")
                return
            }
            val targetFacing = if (preferFront) CameraCharacteristics.LENS_FACING_FRONT else CameraCharacteristics.LENS_FACING_BACK
            val selectedId = ids.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) == targetFacing
            } ?: ids.first()

            currentCameraId = selectedId
            val chars = cameraManager.getCameraCharacteristics(selectedId)
            sensorOrientation = chars.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90
            isFront = chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_FRONT

            val map = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            val previewChoices = map?.getOutputSizes(SurfaceTexture::class.java).orEmpty()
            previewSize = previewChoices
                .filter { it.width <= 1920 && it.height <= 1080 }
                .maxByOrNull { it.width * it.height }
                ?: previewChoices.firstOrNull()
                ?: Size(1280, 720)

            val jpegChoices = map?.getOutputSizes(ImageFormat.JPEG).orEmpty()
            val jpegSize = jpegChoices
                .filter { it.width <= 2560 && it.height <= 1920 }
                .maxByOrNull { it.width * it.height }
                ?: jpegChoices.firstOrNull()
                ?: Size(1280, 960)

            imageReader?.close()
            imageReader = ImageReader.newInstance(jpegSize.width, jpegSize.height, ImageFormat.JPEG, 2)

            cameraManager.openCamera(selectedId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    cameraDevice = camera
                    startPreviewSession(textureView, forVideo, handler, onError)
                }

                override fun onDisconnected(camera: CameraDevice) {
                    camera.close()
                    cameraDevice = null
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    camera.close()
                    cameraDevice = null
                    onError("Camera open error ($error).")
                }
            }, handler)
        } catch (t: Throwable) {
            onError(t.message ?: "Unable to open camera.")
        }
    }

    private fun startPreviewSession(
        textureView: TextureView,
        forVideo: Boolean,
        handler: Handler,
        onError: (String) -> Unit
    ) {
        val device = cameraDevice ?: return
        val st = textureView.surfaceTexture ?: return
        st.setDefaultBufferSize(previewSize.width, previewSize.height)
        val previewSurface = Surface(st)
        val readerSurface = imageReader?.surface

        val surfaces = if (readerSurface != null) listOf(previewSurface, readerSurface) else listOf(previewSurface)
        try {
            @Suppress("DEPRECATION")
            device.createCaptureSession(surfaces, object : CameraCaptureSession.StateCallback() {
                override fun onConfigured(session: CameraCaptureSession) {
                    captureSession = session
                    runCatching {
                        val builder = device.createCaptureRequest(
                            if (forVideo) CameraDevice.TEMPLATE_RECORD else CameraDevice.TEMPLATE_PREVIEW
                        )
                        builder.addTarget(previewSurface)
                        builder.set(
                            CaptureRequest.CONTROL_AF_MODE,
                            if (forVideo) CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO
                            else CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
                        )
                        session.setRepeatingRequest(builder.build(), null, handler)
                    }
                }

                override fun onConfigureFailed(session: CameraCaptureSession) {
                    onError("Camera preview configuration failed.")
                }
            }, handler)
        } catch (t: Throwable) {
            onError(t.message ?: "Camera session failed.")
        }
    }

    fun takePhoto(
        destFile: File,
        onSaved: (File) -> Unit,
        onError: (String) -> Unit
    ) {
        val device = cameraDevice ?: return onError("Camera not ready.")
        val session = captureSession ?: return onError("Preview not ready.")
        val reader = imageReader ?: return onError("Image capture unavailable.")
        val handler = ensureThread()

        reader.setOnImageAvailableListener({ ir ->
            var img: android.media.Image? = null
            try {
                img = ir.acquireLatestImage() ?: return@setOnImageAvailableListener
                val buf = img.planes[0].buffer
                val bytes = ByteArray(buf.remaining())
                buf.get(bytes)
                FileOutputStream(destFile).use { it.write(bytes) }
                Handler(context.mainLooper).post { onSaved(destFile) }
            } catch (t: Throwable) {
                Handler(context.mainLooper).post { onError(t.message ?: "Capture write failed") }
            } finally {
                img?.close()
            }
        }, handler)

        try {
            val captureBuilder = device.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                addTarget(reader.surface)
                set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                set(CaptureRequest.JPEG_ORIENTATION, computeOutputOrientation())
            }
            session.capture(captureBuilder.build(), object : CameraCaptureSession.CaptureCallback() {
                override fun onCaptureCompleted(
                    session: CameraCaptureSession,
                    request: CaptureRequest,
                    result: TotalCaptureResult
                ) {}
            }, handler)
        } catch (t: Throwable) {
            onError(t.message ?: "Still capture failed")
        }
    }

    fun startVideoRecording(
        textureView: TextureView,
        destFile: File,
        recordAudio: Boolean,
        onError: (String) -> Unit
    ): Boolean {
        val device = cameraDevice ?: run { onError("Camera not ready."); return false }
        val st = textureView.surfaceTexture ?: run { onError("Preview surface unavailable."); return false }
        val handler = ensureThread()

        return try {
            captureSession?.close()
            captureSession = null

            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.apply {
                if (recordAudio) setAudioSource(MediaRecorder.AudioSource.MIC)
                setVideoSource(MediaRecorder.VideoSource.SURFACE)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setOutputFile(destFile.absolutePath)
                setVideoEncodingBitRate(4_000_000)
                setVideoFrameRate(30)
                setVideoSize(previewSize.width, previewSize.height)
                setVideoEncoder(MediaRecorder.VideoEncoder.H264)
                if (recordAudio) {
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    setAudioEncodingBitRate(96_000)
                    setAudioSamplingRate(44_100)
                }
                setOrientationHint(computeOutputOrientation())
                prepare()
            }
            mediaRecorder = mr
            currentVideoFile = destFile

            st.setDefaultBufferSize(previewSize.width, previewSize.height)
            val previewSurface = Surface(st)
            val recordSurface = mr.surface

            @Suppress("DEPRECATION")
            device.createCaptureSession(listOf(previewSurface, recordSurface), object : CameraCaptureSession.StateCallback() {
                override fun onConfigured(session: CameraCaptureSession) {
                    captureSession = session
                    runCatching {
                        val builder = device.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply {
                            addTarget(previewSurface)
                            addTarget(recordSurface)
                            set(CaptureRequest.CONTROL_MODE, CameraMetadata.CONTROL_MODE_AUTO)
                        }
                        session.setRepeatingRequest(builder.build(), null, handler)
                        mr.start()
                    }.onFailure { t ->
                        Handler(context.mainLooper).post { onError(t.message ?: "Video start failed") }
                    }
                }

                override fun onConfigureFailed(session: CameraCaptureSession) {
                    Handler(context.mainLooper).post { onError("Video session configuration failed") }
                }
            }, handler)
            true
        } catch (t: Throwable) {
            onError(t.message ?: "Unable to start video recording")
            false
        }
    }

    fun stopVideoRecording(discard: Boolean): File? {
        val file = currentVideoFile
        currentVideoFile = null
        return try {
            mediaRecorder?.stop()
            mediaRecorder?.reset()
            mediaRecorder?.release()
            mediaRecorder = null
            if (discard) {
                file?.delete()
                null
            } else {
                file?.takeIf { it.exists() && it.length() > 0L }
            }
        } catch (_: Throwable) {
            runCatching { mediaRecorder?.release() }
            mediaRecorder = null
            file?.delete()
            null
        }
    }

    private fun computeOutputOrientation(): Int {
        return if (isFront) (360 - sensorOrientation) % 360 else sensorOrientation
    }

    private fun closeCameraOnly() {
        runCatching { captureSession?.close() }
        captureSession = null
        runCatching { cameraDevice?.close() }
        cameraDevice = null
        runCatching { imageReader?.close() }
        imageReader = null
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
    }

    fun release() {
        closeCameraOnly()
        runCatching { bgThread?.quitSafely() }
        bgThread = null
        bgHandler = null
    }
}
