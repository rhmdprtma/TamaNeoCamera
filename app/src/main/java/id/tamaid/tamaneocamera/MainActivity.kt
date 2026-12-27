package id.tamaid.tamaneocamera

import android.Manifest
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {

    private lateinit var previewView: PreviewView
    private lateinit var tintView: View
    private lateinit var statusText: TextView
    private lateinit var shutter: TextView
    private lateinit var flashIcon: TextView
    private lateinit var timerIcon: TextView
    private lateinit var aspectIcon: TextView
    private lateinit var filterIcon: TextView
    private lateinit var picker: LinearLayout
    private lateinit var fotoPill: TextView
    private lateinit var videoPill: TextView
    private lateinit var thumb: ImageView
    private val dots = mutableListOf<TextView>()

    private var cameraProvider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var activeRecording: Recording? = null

    private var lensFacing = CameraSelector.LENS_FACING_BACK
    private var isRecording = false
    private var isVideoMode = false
    private var flashMode = ImageCapture.FLASH_MODE_OFF
    private var timerSeconds = 0
    private var latestMedia: Uri? = null
    private var exposureIndex = 0
    private var aspect = "4:3"
    private var filterIndex = 0

    private val yellow = Color.rgb(255, 214, 10)

    private data class FilterDef(
        val name: String, val sat: Float, val contrast: Float, val bright: Float,
        val r: Float, val g: Float, val b: Float, val tint: Int
    )

    private val filters = listOf(
        FilterDef("Asli", 1f, 1f, 0f, 1f, 1f, 1f, Color.TRANSPARENT),
        FilterDef("Vivid", 1.55f, 1.12f, 0f, 1f, 1f, 1f, Color.TRANSPARENT),
        FilterDef("Vivid Hangat", 1.55f, 1.12f, 0f, 1.12f, 1f, 0.82f, Color.argb(28, 255, 140, 0)),
        FilterDef("Vivid Sejuk", 1.55f, 1.12f, 0f, 0.85f, 1f, 1.15f, Color.argb(28, 0, 120, 255)),
        FilterDef("Dramatis", 0.82f, 1.32f, -14f, 1f, 1f, 1f, Color.argb(22, 0, 0, 0)),
        FilterDef("Dramatis Hangat", 0.85f, 1.32f, -14f, 1.14f, 1f, 0.8f, Color.argb(30, 255, 120, 0)),
        FilterDef("Dramatis Sejuk", 0.82f, 1.32f, -14f, 0.82f, 1f, 1.18f, Color.argb(30, 0, 110, 255)),
        FilterDef("Mono", 0f, 1.05f, 0f, 1f, 1f, 1f, Color.argb(70, 128, 128, 128)),
        FilterDef("Silvertone", 0f, 0.88f, 22f, 1f, 1f, 1f, Color.argb(55, 190, 190, 190)),
        FilterDef("Noir", 0f, 1.55f, -26f, 1f, 1f, 1f, Color.argb(85, 40, 40, 40))
    )

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            if (hasPermission(Manifest.permission.CAMERA)) startCamera()
            else showStatus("Izin kamera diperlukan")
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        buildInterface()
        UpdateChecker.check(this)
        val missing = arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            .filter { !hasPermission(it) }
        if (missing.isEmpty()) startCamera()
        else permissionLauncher.launch(missing.toTypedArray())
    }

    private fun hasPermission(p: String) =
        ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED

    private fun buildInterface() {
        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }

        previewView = PreviewView(this).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
        root.addView(previewView, FrameLayout.LayoutParams(-1, -1))

        tintView = View(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
            isClickable = false
        }
        root.addView(tintView, FrameLayout.LayoutParams(-1, -1))

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(38), dp(12), dp(4))
        }
        flashIcon = icon("⚡̸") { showFlashPicker() }
        timerIcon = icon("◷") { showTimerPicker() }
        aspectIcon = icon("4:3") { showAspectPicker() }
        aspectIcon.textSize = 15f
        aspectIcon.typeface = Typeface.DEFAULT_BOLD
        filterIcon = icon("◐") { showFilterPicker() }
        val chevron = icon("⌄") { showExposurePicker() }
        top.addView(flashIcon, LinearLayout.LayoutParams(0, dp(44), 1f))
        top.addView(timerIcon, LinearLayout.LayoutParams(0, dp(44), 1f))
        top.addView(aspectIcon, LinearLayout.LayoutParams(0, dp(44), 1f))
        top.addView(filterIcon, LinearLayout.LayoutParams(0, dp(44), 1f))
        top.addView(chevron, LinearLayout.LayoutParams(0, dp(44), 1f))
        root.addView(top, FrameLayout.LayoutParams(-1, -2, Gravity.TOP))

        val dotRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        repeat(6) { i ->
            val d = TextView(this).apply {
                text = "●"
                textSize = 6f
                setTextColor(if (i == 0) yellow else Color.argb(120, 255, 255, 255))
                setPadding(dp(3), 0, dp(3), 0)
            }
            dots.add(d)
            dotRow.addView(d)
        }
        root.addView(dotRow, FrameLayout.LayoutParams(-1, -2, Gravity.TOP).apply {
            topMargin = dp(86)
        })

        picker = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            visibility = View.GONE
            background = rounded(Color.argb(200, 28, 28, 30), dp(24), Color.argb(60, 255, 255, 255))
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        root.addView(picker, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply {
            topMargin = dp(108)
        })

        statusText = TextView(this).apply {
            textSize = 11f
            letterSpacing = .15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = rounded(Color.argb(160, 28, 28, 30), dp(30), Color.argb(60, 255, 255, 255))
            setPadding(dp(16), dp(8), dp(16), dp(8))
            visibility = View.GONE
        }
        root.addView(statusText, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply {
            topMargin = dp(160)
        })

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(10), dp(18), dp(26))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.TRANSPARENT, Color.argb(170, 0, 0, 0), Color.BLACK)
            )
        }

        val zoomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = rounded(Color.argb(120, 28, 28, 30), dp(30), Color.argb(50, 255, 255, 255))
            setPadding(dp(6), dp(4), dp(6), dp(4))
        }
        listOf(.5f, 1f, 2f, 3f).forEach { z ->
            val b = TextView(this).apply {
                text = if (z == .5f) ".5" else z.toInt().toString()
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(if (z == 1f) yellow else Color.WHITE)
                setPadding(dp(14), dp(6), dp(14), dp(6))
                setOnClickListener { setZoom(z) }
            }
            zoomRow.addView(b)
        }
        bottom.addView(zoomRow)

        val modeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(16), 0, dp(4))
        }
        fotoPill = pill("FOTO", true) { setMode(false) }
        videoPill = pill("VIDEO", false) { setMode(true) }
        modeRow.addView(fotoPill)
        modeRow.addView(videoPill)
        bottom.addView(modeRow)

        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(14), 0, 0)
        }
        thumb = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = rounded(Color.DKGRAY, dp(10), Color.WHITE)
            clipToOutline = true
            setOnClickListener { openLatestMedia() }
        }
        actionRow.addView(thumb, LinearLayout.LayoutParams(dp(48), dp(48)))

        val center = LinearLayout(this).apply { gravity = Gravity.CENTER }
        shutter = TextView(this).apply {
            background = rounded(Color.WHITE, dp(60), Color.WHITE, dp(5))
            setOnClickListener { onShutter() }
        }
        center.addView(shutter, LinearLayout.LayoutParams(dp(74), dp(74)))
        actionRow.addView(center, LinearLayout.LayoutParams(0, -2, 1f))

        val flip = icon("↻") { switchCamera() }
        flip.background = rounded(Color.argb(120, 28, 28, 30), dp(60), Color.argb(50, 255, 255, 255))
        actionRow.addView(flip, LinearLayout.LayoutParams(dp(48), dp(48)))
        bottom.addView(actionRow)

        root.addView(bottom, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))

        previewView.setOnTouchListener { _, e ->
            if (e.action == MotionEvent.ACTION_UP) {
                picker.visibility = View.GONE
                focusAt(e.x, e.y)
            }
            true
        }
        setContentView(root)
        applyAspect()
        updateFlashIcon()
    }

    private fun icon(label: String, action: () -> Unit) = TextView(this).apply {
        text = label
        textSize = 22f
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        setShadowLayer(6f, 0f, 1f, Color.BLACK)
        isClickable = true
        setOnClickListener { action() }
    }

    private fun pill(label: String, active: Boolean, action: () -> Unit) = TextView(this).apply {
        text = label
        textSize = 12f
        letterSpacing = .12f
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        setTextColor(if (active) yellow else Color.WHITE)
        setPadding(dp(18), dp(8), dp(18), dp(8))
        isClickable = true
        setOnClickListener { action() }
    }

    private fun showPicker(options: List<Pair<String, Boolean>>, onPick: (Int) -> Unit) {
        picker.removeAllViews()
        options.forEachIndexed { i, (label, active) ->
            val b = TextView(this).apply {
                text = label
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(if (active) Color.BLACK else Color.WHITE)
                background = if (active) rounded(yellow, dp(20), yellow)
                             else rounded(Color.TRANSPARENT, dp(20), Color.TRANSPARENT)
                setPadding(dp(14), dp(9), dp(14), dp(9))
                isClickable = true
                setOnClickListener { onPick(i); picker.visibility = View.GONE }
            }
            picker.addView(b)
        }
        picker.visibility = View.VISIBLE
    }

    private fun updateFlashIcon() {
        val off = flashMode == ImageCapture.FLASH_MODE_OFF
        flashIcon.text = if (off) "⚡̸" else "⚡"
        flashIcon.setTextColor(if (off) Color.WHITE else yellow)
    }

    private fun showFlashPicker() {
        val modes = listOf(
            ImageCapture.FLASH_MODE_OFF,
            ImageCapture.FLASH_MODE_AUTO,
            ImageCapture.FLASH_MODE_ON
        )
        showPicker(listOf(
            "Mati" to (flashMode == modes[0]),
            "Otomatis" to (flashMode == modes[1]),
            "Nyala" to (flashMode == modes[2])
        )) { i ->
            flashMode = modes[i]
            imageCapture?.flashMode = flashMode
            updateFlashIcon()
            showStatus("Flash: ${listOf("Mati", "Otomatis", "Nyala")[i]}")
        }
    }

    private fun showTimerPicker() {
        val values = listOf(0, 3, 5, 10)
        showPicker(values.map {
            (if (it == 0) "Mati" else "${it}s") to (timerSeconds == it)
        }) { i ->
            timerSeconds = values[i]
            timerIcon.setTextColor(if (timerSeconds == 0) Color.WHITE else yellow)
            showStatus(if (timerSeconds == 0) "Timer mati" else "Timer ${timerSeconds} detik")
        }
    }

    private fun showAspectPicker() {
        val values = listOf("4:3", "16:9", "1:1", "Penuh")
        showPicker(values.map { it to (aspect == it) }) { i ->
            aspect = values[i]
            aspectIcon.text = if (aspect == "Penuh") "FULL" else aspect
            applyAspect()
            showStatus("Aspek $aspect")
        }
    }

    private fun applyAspect() {
        val w = resources.displayMetrics.widthPixels
        val hScreen = resources.displayMetrics.heightPixels
        if (aspect == "Penuh") {
            previewView.layoutParams = FrameLayout.LayoutParams(-1, -1)
            tintView.layoutParams = FrameLayout.LayoutParams(-1, -1)
            return
        }
        val ratio = when (aspect) {
            "4:3" -> 4f / 3f
            "16:9" -> 16f / 9f
            else -> 1f
        }
        val h = (w * ratio).toInt()
        val top = maxOf(0, (hScreen - h) / 2 - dp(46))
        previewView.layoutParams = FrameLayout.LayoutParams(-1, h, Gravity.TOP).apply { topMargin = top }
        tintView.layoutParams = FrameLayout.LayoutParams(-1, h, Gravity.TOP).apply { topMargin = top }
    }

    private fun showFilterPicker() {
        val first = filters.take(5)
        val second = filters.drop(5)
        val showingSecond = filterIndex >= 5
        val group = if (showingSecond) second else first
        val offset = if (showingSecond) 5 else 0
        val options = group.mapIndexed { i, f -> f.name to (filterIndex == offset + i) } +
            listOf((if (showingSecond) "‹" else "›") to false)
        showPicker(options) { i ->
            if (i == group.size) {
                filterIndex = if (showingSecond) 0 else 5
                applyFilterPreview()
                showFilterPicker()
            } else {
                filterIndex = offset + i
                applyFilterPreview()
                showStatus("Filter: ${filters[filterIndex].name}")
            }
        }
    }

    private fun applyFilterPreview() {
        tintView.setBackgroundColor(filters[filterIndex].tint)
        filterIcon.setTextColor(if (filterIndex == 0) Color.WHITE else yellow)
    }

    private fun showExposurePicker() {
        showPicker(listOf("− EV" to false, "0" to (exposureIndex == 0), "+ EV" to false)) { i ->
            when (i) {
                0 -> changeExposure(-1)
                1 -> { exposureIndex = 0; applyExposure() }
                2 -> changeExposure(1)
            }
        }
    }

    private fun setMode(video: Boolean) {
        if (isRecording) { showStatus("Hentikan rekaman dahulu"); return }
        isVideoMode = video
        fotoPill.setTextColor(if (video) Color.WHITE else yellow)
        videoPill.setTextColor(if (video) yellow else Color.WHITE)
        shutter.background = rounded(Color.WHITE, if (video) dp(20) else dp(60), Color.WHITE, dp(5))
        showStatus(if (video) "Mode Video" else "Mode Foto")
    }

    private fun startCamera() {
        if (!hasPermission(Manifest.permission.CAMERA)) return
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            try {
                cameraProvider = future.get()
                bindCamera()
            } catch (e: Exception) {
                showStatus("Kamera gagal dibuka")
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun bindCamera() {
        val provider = cameraProvider ?: return
        var selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
        if (!provider.hasCamera(selector)) {
            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK)
                CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
            selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
        }
        val preview = Preview.Builder().build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }
        imageCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setFlashMode(flashMode)
            .build()
        val recorder = Recorder.Builder()
            .setQualitySelector(QualitySelector.from(
                Quality.FHD, FallbackStrategy.lowerQualityOrHigherThan(Quality.HD)))
            .build()
        videoCapture = VideoCapture.withOutput(recorder)
        try {
            provider.unbindAll()
            camera = provider.bindToLifecycle(this, selector, preview, imageCapture, videoCapture)
            camera?.cameraControl?.setZoomRatio(1f)
            exposureIndex = 0
        } catch (e: Exception) {
            showStatus("Konfigurasi kamera tidak didukung")
        }
    }

    private fun onShutter() {
        if (isVideoMode) toggleVideo() else takePhoto()
    }

    private fun takePhoto() {
        val capture = imageCapture ?: run { showStatus("Kamera belum siap"); return }
        if (timerSeconds > 0) {
            val s = timerSeconds
            lifecycleScope.launch {
                for (i in s downTo 1) { showStatus("$i"); delay(1000) }
                savePhoto(capture)
            }
        } else savePhoto(capture)
    }

    private fun savePhoto(capture: ImageCapture) {
        capture.takePicture(ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    try {
                        val bitmap = imageProxyToBitmap(image)
                        val cropped = cropToAspect(bitmap)
                        val filtered = applyFilter(cropped)
                        val uri = saveBitmap(filtered)
                        latestMedia = uri
                        if (uri != null) thumb.setImageURI(uri)
                        Toast.makeText(this@MainActivity, "Foto tersimpan", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        showStatus("Gagal mengambil foto")
                    } finally {
                        image.close()
                    }
                }
                override fun onError(exception: ImageCaptureException) {
                    showStatus("Gagal mengambil foto")
                }
            })
    }

    private fun imageProxyToBitmap(image: ImageProxy): Bitmap {
        val buffer = image.planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        var bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        val rotation = image.imageInfo.rotationDegrees
        if (rotation != 0 || lensFacing == CameraSelector.LENS_FACING_FRONT) {
            val matrix = Matrix()
            matrix.postRotate(rotation.toFloat())
            if (lensFacing == CameraSelector.LENS_FACING_FRONT) matrix.postScale(-1f, 1f)
            bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }
        return bitmap
    }

    private fun cropToAspect(bitmap: Bitmap): Bitmap {
        if (aspect == "Penuh") return bitmap
        val ratio = when (aspect) {
            "4:3" -> 3f / 4f
            "16:9" -> 9f / 16f
            else -> 1f
        }
        var w = bitmap.width
        var h = (w / ratio).toInt()
        if (h > bitmap.height) {
            h = bitmap.height
            w = (h * ratio).toInt()
        }
        val x = (bitmap.width - w) / 2
        val y = (bitmap.height - h) / 2
        return Bitmap.createBitmap(bitmap, x, y, w, h)
    }

    private fun applyFilter(bitmap: Bitmap): Bitmap {
        val f = filters[filterIndex]
        if (filterIndex == 0) return bitmap
        val out = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val matrix = ColorMatrix()
        matrix.setSaturation(f.sat)
        val c = f.contrast
        val t = (1f - c) * 127.5f + f.bright
        val contrastMatrix = ColorMatrix(floatArrayOf(
            c * f.r, 0f, 0f, 0f, t,
            0f, c * f.g, 0f, 0f, t,
            0f, 0f, c * f.b, 0f, t,
            0f, 0f, 0f, 1f, 0f
        ))
        matrix.postConcat(contrastMatrix)
        val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(matrix) }
        canvas.drawBitmap(bitmap, 0f, 0f, paint)
        return out
    }

    private fun saveBitmap(bitmap: Bitmap): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "TamaNeo_${stamp()}.jpg")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= 29)
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/TamaNeoCamera")
        }
        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return null
        contentResolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
        }
        return uri
    }

    private fun toggleVideo() {
        if (isRecording) {
            activeRecording?.stop()
            showStatus("Menyimpan video…")
            return
        }
        val capture = videoCapture ?: run { showStatus("Video belum siap"); return }
        if (!hasPermission(Manifest.permission.RECORD_AUDIO)) {
            permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
            showStatus("Izinkan mikrofon untuk merekam")
            return
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "TamaNeo_${stamp()}.mp4")
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= 29)
                put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/TamaNeoCamera")
        }
        val output = MediaStoreOutputOptions.Builder(
            contentResolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
            .setContentValues(values).build()
        try {
            activeRecording = capture.output.prepareRecording(this, output)
                .withAudioEnabled()
                .start(ContextCompat.getMainExecutor(this)) { event ->
                    when (event) {
                        is VideoRecordEvent.Start -> {
                            isRecording = true
                            shutter.background = rounded(Color.rgb(255, 69, 58), dp(14), Color.WHITE, dp(4))
                            showStatus("Merekam")
                        }
                        is VideoRecordEvent.Finalize -> {
                            isRecording = false
                            activeRecording = null
                            shutter.background = rounded(Color.WHITE, dp(20), Color.WHITE, dp(5))
                            if (!event.hasError()) {
                                latestMedia = event.outputResults.outputUri
                                showStatus("Video tersimpan")
                            } else showStatus("Rekaman gagal disimpan")
                        }
                    }
                }
        } catch (e: Exception) {
            showStatus("Tidak dapat memulai video")
        }
    }

    private fun switchCamera() {
        if (isRecording) { showStatus("Hentikan rekaman dahulu"); return }
        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK)
            CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
        bindCamera()
    }

    private fun setZoom(requested: Float) {
        val state = camera?.cameraInfo?.zoomState?.value ?: return
        if (requested < state.minZoomRatio) {
            showStatus("0,5x tidak ada di HP ini")
            return
        }
        val target = requested.coerceIn(state.minZoomRatio, state.maxZoomRatio)
        camera?.cameraControl?.setZoomRatio(target)
        showStatus("Zoom ${String.format(Locale.US, "%.1f", target)}×")
    }

    private fun changeExposure(direction: Int) {
        val range = camera?.cameraInfo?.exposureState?.exposureCompensationRange
        if (range == null || (range.lower == 0 && range.upper == 0)) { showStatus("Exposure tidak didukung"); return }
        exposureIndex = (exposureIndex + direction).coerceIn(range.lower, range.upper)
        applyExposure()
    }

    private fun applyExposure() {
        camera?.cameraControl?.setExposureCompensationIndex(exposureIndex)
        showStatus("Exposure: $exposureIndex")
    }

    private fun focusAt(x: Float, y: Float) {
        val point = previewView.meteringPointFactory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(
            point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
            .setAutoCancelDuration(3, TimeUnit.SECONDS)
            .build()
        camera?.cameraControl?.startFocusAndMetering(action)
    }

    private fun openLatestMedia() {
        val uri = latestMedia ?: run { showStatus("Belum ada media baru"); return }
        try {
            startActivity(Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, contentResolver.getType(uri) ?: "image/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            })
        } catch (_: Exception) {
            showStatus("Tidak ada aplikasi untuk membuka media")
        }
    }

    private fun rounded(fill: Int, radius: Int, stroke: Int, strokeWidth: Int = dp(1)) =
        GradientDrawable().apply {
            setColor(fill)
            cornerRadius = radius.toFloat()
            setStroke(strokeWidth, stroke)
        }

    private val hideStatus = Runnable {
        if (::statusText.isInitialized) statusText.visibility = View.GONE
    }

    private fun showStatus(message: String) {
        if (!::statusText.isInitialized) return
        statusText.text = message.uppercase(Locale.getDefault())
        statusText.visibility = View.VISIBLE
        statusText.removeCallbacks(hideStatus)
        statusText.postDelayed(hideStatus, 2200)
    }

    private fun stamp() = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        activeRecording?.stop()
        super.onDestroy()
    }
}
