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
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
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
    private lateinit var thumb: ImageView

    private val modePills = mutableMapOf<String, TextView>()
    private val zoomButtons = mutableMapOf<Float, TextView>()

    private var cameraProvider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var activeRecording: Recording? = null

    private var lensFacing = CameraSelector.LENS_FACING_BACK
    private var isRecording = false
    private var mode = "FOTO"

    private val videoModes = listOf(
        "SLO-MO",
        "VIDEO",
        "CINEMATIC",
        "TIME-LAPSE"
    )

    private val isVideoMode
        get() = mode in videoModes

    private var flashMode = ImageCapture.FLASH_MODE_OFF
    private var timerSeconds = 0
    private var latestMedia: Uri? = null
    private var exposureIndex = 0
    private var aspect = "4:3"
    private var filterIndex = 0

    private var currentZoom = 1f
    private var wasPinching = false
    private lateinit var scaleDetector: ScaleGestureDetector

    private val yellow = Color.rgb(255, 214, 10)
    private val accent = Color.rgb(255, 214, 10)
    private val dark = Color.rgb(18, 18, 20)

    private data class FilterDef(
        val name: String,
        val sat: Float,
        val contrast: Float,
        val bright: Float,
        val r: Float,
        val g: Float,
        val b: Float,
        val tint: Int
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
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) {
            if (hasPermission(Manifest.permission.CAMERA)) {
                startCamera()
            } else {
                showStatus("Izin kamera diperlukan")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )

        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK

        buildInterface()

        UpdateChecker.check(this)

        val missing = arrayOf(
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
        ).filter {
            !hasPermission(it)
        }

        if (missing.isEmpty()) {
            startCamera()
        } else {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    private fun hasPermission(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            permission
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun buildInterface() {

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }

        previewView = PreviewView(this).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode =
                PreviewView.ImplementationMode.PERFORMANCE
        }

        root.addView(
            previewView,
            FrameLayout.LayoutParams(-1, -1)
        )

        tintView = View(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
            isClickable = false
        }

        root.addView(
            tintView,
            FrameLayout.LayoutParams(-1, -1)
        )

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(38), dp(10), dp(4))
        }

        flashIcon = topButton("FLASH") {
            showFlashPicker()
        }

        timerIcon = topButton("TIMER") {
            showTimerPicker()
        }

        aspectIcon = topButton("4:3") {
            showAspectPicker()
        }

        filterIcon = topButton("FILTER") {
            showFilterPicker()
        }

        val evButton = topButton("EV") {
            showExposurePicker()
        }

        listOf(
            flashIcon,
            timerIcon,
            aspectIcon,
            filterIcon,
            evButton
        ).forEach {
            top.addView(
                it,
                LinearLayout.LayoutParams(
                    0,
                    dp(42),
                    1f
                ).apply {
                    marginStart = dp(3)
                    marginEnd = dp(3)
                }
            )
        }

        root.addView(
            top,
            FrameLayout.LayoutParams(
                -1,
                -2,
                Gravity.TOP
            )
        )

        picker = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            visibility = View.GONE
            background = rounded(
                Color.argb(225, 28, 28, 30),
                dp(24),
                Color.argb(80, 255, 255, 255)
            )
            setPadding(
                dp(10),
                dp(8),
                dp(10),
                dp(8)
            )
        }

        val pickerScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(picker)
        }

        root.addView(
            pickerScroll,
            FrameLayout.LayoutParams(
                -1,
                -2,
                Gravity.TOP
            ).apply {
                topMargin = dp(88)
                marginStart = dp(12)
                marginEnd = dp(12)
            }
        )

        statusText = TextView(this).apply {
            textSize = 11f
            letterSpacing = .15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = rounded(
                Color.argb(190, 28, 28, 30),
                dp(30),
                Color.argb(70, 255, 255, 255)
            )
            setPadding(
                dp(16),
                dp(9),
                dp(16),
                dp(9)
            )
            visibility = View.GONE
        }

        root.addView(
            statusText,
            FrameLayout.LayoutParams(
                -2,
                -2,
                Gravity.TOP or Gravity.CENTER_HORIZONTAL
            ).apply {
                topMargin = dp(145)
            }
        )

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(
                dp(18),
                dp(10),
                dp(18),
                dp(26)
            )
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(205, 0, 0, 0),
                    Color.BLACK
                )
            )
        }

        val zoomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = rounded(
                Color.argb(160, 28, 28, 30),
                dp(30),
                Color.argb(70, 255, 255, 255)
            )
            setPadding(
                dp(6),
                dp(4),
                dp(6),
                dp(4)
            )
        }

        listOf(.5f, 1f, 2f, 3f, 5f).forEach { zoom ->

            val button = TextView(this).apply {
                text = if (zoom == .5f) {
                    ".5x"
                } else {
                    "${zoom.toInt()}x"
                }

                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER

                setTextColor(
                    if (zoom == 1f) accent
                    else Color.WHITE
                )

                setPadding(
                    dp(13),
                    dp(7),
                    dp(13),
                    dp(7)
                )

                isClickable = true

                setOnClickListener {
                    setZoom(zoom)
                }
            }

            zoomButtons[zoom] = button
            zoomRow.addView(button)
        }

        bottom.addView(zoomRow)

        val modeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(
                dp(8),
                dp(14),
                dp(8),
                dp(4)
            )
        }

        listOf(
            "SLO-MO",
            "VIDEO",
            "SIRI",
            "FOTO",
            "POTRET",
            "CINEMATIC",
            "TIME-LAPSE",
            "PANO"
        ).forEach { name ->

            val button = pill(
                name,
                name == mode
            ) {
                setMode(name)
            }

            modePills[name] = button
            modeRow.addView(button)
        }

        val modeScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(modeRow)
        }

        bottom.addView(
            modeScroll,
            LinearLayout.LayoutParams(-1, -2)
        )

        modeScroll.post {
            val foto = modePills["FOTO"] ?: return@post

            modeScroll.scrollTo(
                foto.left - modeScroll.width / 2 +
                    foto.width / 2,
                0
            )
        }

        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(14), 0, 0)
        }

        thumb = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = rounded(
                Color.DKGRAY,
                dp(10),
                Color.WHITE
            )
            clipToOutline = true

            setOnClickListener {
                openLatestMedia()
            }
        }

        actionRow.addView(
            thumb,
            LinearLayout.LayoutParams(
                dp(50),
                dp(50)
            )
        )

        val center = LinearLayout(this).apply {
            gravity = Gravity.CENTER
        }

        shutter = TextView(this).apply {
            background = rounded(
                Color.WHITE,
                dp(60),
                Color.WHITE,
                dp(5)
            )

            setOnClickListener {
                onShutter()
            }
        }

        center.addView(
            shutter,
            LinearLayout.LayoutParams(
                dp(76),
                dp(76)
            )
        )

        actionRow.addView(
            center,
            LinearLayout.LayoutParams(
                0,
                -2,
                1f
            )
        )

        val flip = topButton("BALIK") {
            switchCamera()
        }

        actionRow.addView(
            flip,
            LinearLayout.LayoutParams(
                dp(66),
                dp(48)
            )
        )

        bottom.addView(actionRow)

        root.addView(
            bottom,
            FrameLayout.LayoutParams(
                -1,
                -2,
                Gravity.BOTTOM
            )
        )

        scaleDetector = ScaleGestureDetector(
            this,
            object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                override fun onScale(
                    detector: ScaleGestureDetector
                ): Boolean {

                    wasPinching = true

                    val state = camera
                        ?.cameraInfo
                        ?.zoomState
                        ?.value ?: return false

                    val target = (
                        currentZoom * detector.scaleFactor
                    ).coerceIn(
                        state.minZoomRatio,
                        state.maxZoomRatio
                    )

                    currentZoom = target

                    camera?.cameraControl?.setZoomRatio(target)

                    return true
                }
            }
        )

        previewView.setOnTouchListener { _, event ->

            scaleDetector.onTouchEvent(event)

            if (
                event.action == MotionEvent.ACTION_UP &&
                !scaleDetector.isInProgress &&
                !wasPinching &&
                event.pointerCount == 1
            ) {
                picker.visibility = View.GONE
                focusAt(event.x, event.y)
            }

            if (event.action == MotionEvent.ACTION_UP) {
                wasPinching = false
            }

            true
        }

        setContentView(root)

        applyAspect()
        updateFlashIcon()
    }

    private fun topButton(
        label: String,
        action: () -> Unit
    ) = TextView(this).apply {

        text = label
        textSize = 11f
        letterSpacing = .08f
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)

        background = rounded(
            Color.argb(165, 28, 28, 30),
            dp(30),
            Color.argb(75, 255, 255, 255)
        )

        isClickable = true
        setOnClickListener {
            action()
        }
    }

    private fun pill(
        label: String,
        active: Boolean,
        action: () -> Unit
    ) = TextView(this).apply {

        text = label
        textSize = 12f
        letterSpacing = .1f
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER

        setTextColor(
            if (active) accent
            else Color.WHITE
        )

        setPadding(
            dp(14),
            dp(9),
            dp(14),
            dp(9)
        )

        isClickable = true

        setOnClickListener {
            action()
        }
    }

    private fun showPicker(
        options: List<Pair<String, Boolean>>,
        onPick: (Int) -> Unit
    ) {

        picker.removeAllViews()

        options.forEachIndexed { index, option ->

            val button = TextView(this).apply {

                text = option.first
                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER

                setTextColor(
                    if (option.second) Color.BLACK
                    else Color.WHITE
                )

                background = if (option.second) {
                    rounded(accent, dp(20), accent)
                } else {
                    rounded(
                        Color.TRANSPARENT,
                        dp(20),
                        Color.TRANSPARENT
                    )
                }

                setPadding(
                    dp(14),
                    dp(9),
                    dp(14),
                    dp(9)
                )

                isClickable = true

                setOnClickListener {
                    onPick(index)
                    picker.visibility = View.GONE
                }
            }

            picker.addView(button)
        }

        picker.visibility = View.VISIBLE
    }

    private fun updateFlashIcon() {
        val off = flashMode == ImageCapture.FLASH_MODE_OFF

        flashIcon.setTextColor(
            if (off) Color.WHITE
            else accent
        )
    }

    private fun showFlashPicker() {

        val modes = listOf(
            ImageCapture.FLASH_MODE_OFF,
            ImageCapture.FLASH_MODE_AUTO,
            ImageCapture.FLASH_MODE_ON
        )

        showPicker(
            listOf(
                "Mati" to (flashMode == modes[0]),
                "Otomatis" to (flashMode == modes[1]),
                "Nyala" to (flashMode == modes[2])
            )
        ) { index ->

            flashMode = modes[index]

            imageCapture?.flashMode = flashMode

            updateFlashIcon()

            showStatus(
                "Flash: ${listOf("Mati", "Otomatis", "Nyala")[index]}"
            )
        }
    }

    private fun showTimerPicker() {

        val values = listOf(0, 3, 5, 10)

        showPicker(
            values.map {
                (if (it == 0) "Mati" else "${it}s") to
                    (timerSeconds == it)
            }
        ) { index ->

            timerSeconds = values[index]

            timerIcon.setTextColor(
                if (timerSeconds == 0) Color.WHITE
                else accent
            )

            showStatus(
                if (timerSeconds == 0) {
                    "Timer mati"
                } else {
                    "Timer ${timerSeconds} detik"
                }
            )
        }
    }

    private fun showAspectPicker() {

        val values = listOf(
            "4:3",
            "16:9",
            "1:1",
            "Penuh"
        )

        showPicker(
            values.map {
                it to (aspect == it)
            }
        ) { index ->

            aspect = values[index]

            aspectIcon.text = if (aspect == "Penuh") {
                "FULL"
            } else {
                aspect
            }

            applyAspect()

            showStatus("Aspek $aspect")
        }
    }

    private fun applyAspect() {

        if (aspect == "Penuh") {

            previewView.layoutParams =
                FrameLayout.LayoutParams(-1, -1)

            tintView.layoutParams =
                FrameLayout.LayoutParams(-1, -1)

            return
        }

        val width = resources.displayMetrics.widthPixels

        val ratio = when (aspect) {
            "4:3" -> 4f / 3f
            "16:9" -> 16f / 9f
            else -> 1f
        }

        val height = (width * ratio).toInt()

        val screenHeight =
            resources.displayMetrics.heightPixels

        val top = maxOf(
            0,
            (screenHeight - height) / 2 - dp(46)
        )

        previewView.layoutParams =
            FrameLayout.LayoutParams(
                -1,
                height,
                Gravity.TOP
            ).apply {
                topMargin = top
            }

        tintView.layoutParams =
            FrameLayout.LayoutParams(
                -1,
                height,
                Gravity.TOP
            ).apply {
                topMargin = top
            }
    }

    private fun showFilterPicker() {

        showPicker(
            filters.mapIndexed { index, filter ->
                filter.name to (filterIndex == index)
            }
        ) { index ->

            filterIndex = index

            applyFilterPreview()

            showStatus(
                "Filter: ${filters[filterIndex].name}"
            )
        }
    }

    private fun applyFilterPreview() {

        tintView.setBackgroundColor(
            filters[filterIndex].tint
        )

        filterIcon.setTextColor(
            if (filterIndex == 0) Color.WHITE
            else accent
        )
    }

    private fun showExposurePicker() {

        showPicker(
            listOf(
                "- EV" to false,
                "0" to (exposureIndex == 0),
                "+ EV" to false
            )
        ) { index ->

            when (index) {
                0 -> changeExposure(-1)

                1 -> {
                    exposureIndex = 0
                    applyExposure()
                }

                2 -> changeExposure(1)
            }
        }
    }

    private fun setMode(newMode: String) {

        if (isRecording) {
            showStatus("Hentikan rekaman dahulu")
            return
        }

        mode = newMode

        modePills.forEach { (name, button) ->

            button.setTextColor(
                if (name == mode) accent
                else Color.WHITE
            )
        }

        shutter.background = if (isVideoMode) {

            rounded(
                Color.rgb(255, 69, 58),
                dp(60),
                Color.WHITE,
                dp(5)
            )

        } else {

            rounded(
                Color.WHITE,
                dp(60),
                Color.WHITE,
                dp(5)
            )
        }

        showStatus("Mode $mode")
    }

    private fun startCamera() {

        if (!hasPermission(Manifest.permission.CAMERA)) {
            return
        }

        val future =
            ProcessCameraProvider.getInstance(this)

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

        var selector = CameraSelector.Builder()
            .requireLensFacing(lensFacing)
            .build()

        if (!provider.hasCamera(selector)) {

            lensFacing = if (
                lensFacing == CameraSelector.LENS_FACING_BACK
            ) {
                CameraSelector.LENS_FACING_FRONT
            } else {
                CameraSelector.LENS_FACING_BACK
            }

            selector = CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build()
        }

        val preview = Preview.Builder()
            .build()
            .also {
                it.setSurfaceProvider(
                    previewView.surfaceProvider
                )
            }

        imageCapture = ImageCapture.Builder()
            .setCaptureMode(
                ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
            )
            .setFlashMode(flashMode)
            .build()

        // Prioritas FHD agar kamera tidak gagal dibuka
        // di HP yang tidak kuat UHD bersamaan dengan foto.
        // Jika FHD tidak tersedia, CameraX memilih kualitas
        // yang kompatibel berdasarkan fallback.
        val recorder = Recorder.Builder()
            .setQualitySelector(
                QualitySelector.from(
                    Quality.FHD,
                    FallbackStrategy.lowerQualityOrHigherThan(
                        Quality.HD
                    )
                )
            )
            .build()

        videoCapture = VideoCapture.withOutput(recorder)

        try {

            provider.unbindAll()

            camera = provider.bindToLifecycle(
                this,
                selector,
                preview,
                imageCapture,
                videoCapture
            )

            currentZoom = 1f

            camera?.cameraControl?.setZoomRatio(1f)

            exposureIndex = 0

            zoomButtons.forEach { (zoom, button) ->

                button.setTextColor(
                    if (zoom == 1f) accent
                    else Color.WHITE
                )
            }

            showStatus("Kamera siap")

        } catch (e: Exception) {

            showStatus(
                "Konfigurasi kamera tidak didukung"
            )
        }
    }

    private fun onShutter() {

        when {

            isVideoMode -> toggleVideo()

            mode == "SIRI" -> {
                showStatus("Kontrol suara belum tersedia")
            }

            else -> takePhoto()
        }
    }

    private fun takePhoto() {

        val capture = imageCapture ?: run {
            showStatus("Kamera belum siap")
            return
        }

        if (timerSeconds > 0) {

            val seconds = timerSeconds

            lifecycleScope.launch {

                for (i in seconds downTo 1) {

                    showStatus("$i")

                    delay(1000)
                }

                savePhoto(capture)
            }

        } else {

            savePhoto(capture)
        }
    }

    private fun savePhoto(capture: ImageCapture) {

        capture.takePicture(
            ContextCompat.getMainExecutor(this),

            object : ImageCapture.OnImageCapturedCallback() {

                override fun onCaptureSuccess(image: ImageProxy) {

                    try {

                        val bitmap = imageProxyToBitmap(image)

                        val cropped = cropToAspect(bitmap)

                        val filtered = applyFilter(cropped)

                        val uri = saveBitmap(filtered)

                        latestMedia = uri

                        if (uri != null) {

                            thumb.setImageURI(uri)

                            showStatus("Foto tersimpan")

                        } else {

                            showStatus("Gagal menyimpan foto")
                        }

                        if (
                            filtered !== cropped &&
                            !filtered.isRecycled
                        ) {
                            filtered.recycle()
                        }

                        if (
                            cropped !== bitmap &&
                            !cropped.isRecycled
                        ) {
                            cropped.recycle()
                        }

                        if (!bitmap.isRecycled) {
                            bitmap.recycle()
                        }

                    } catch (e: Exception) {

                        showStatus("Gagal mengambil foto")

                    } finally {

                        image.close()
                    }
                }

                override fun onError(
                    exception: ImageCaptureException
                ) {

                    showStatus("Gagal mengambil foto")
                }
            }
        )
    }

    private fun imageProxyToBitmap(
        image: ImageProxy
    ): Bitmap {

        val buffer = image.planes[0].buffer

        val bytes = ByteArray(buffer.remaining())

        buffer.get(bytes)

        var bitmap = BitmapFactory.decodeByteArray(
            bytes,
            0,
            bytes.size
        ) ?: throw IllegalStateException(
            "Gambar tidak dapat dibaca"
        )

        val rotation = image.imageInfo.rotationDegrees

        if (
            rotation != 0 ||
            lensFacing == CameraSelector.LENS_FACING_FRONT
        ) {

            val matrix = Matrix()

            matrix.postRotate(rotation.toFloat())

            if (
                lensFacing ==
                CameraSelector.LENS_FACING_FRONT
            ) {
                matrix.postScale(-1f, 1f)
            }

            val rotated = Bitmap.createBitmap(
                bitmap,
                0,
                0,
                bitmap.width,
                bitmap.height,
                matrix,
                true
            )

            if (rotated !== bitmap) {
                bitmap.recycle()
            }

            bitmap = rotated
        }

        return bitmap
    }

    private fun cropToAspect(bitmap: Bitmap): Bitmap {

        if (aspect == "Penuh" && mode != "PANO") {
            return bitmap
        }

        val ratio = when {

            mode == "PANO" -> 9f / 21f

            aspect == "4:3" -> 3f / 4f

            aspect == "16:9" -> 9f / 16f

            else -> 1f
        }

        var width = bitmap.width

        var height = (width / ratio).toInt()

        if (height > bitmap.height) {

            height = bitmap.height

            width = (height * ratio).toInt()
        }

        val x = (bitmap.width - width) / 2

        val y = (bitmap.height - height) / 2

        return Bitmap.createBitmap(
            bitmap,
            x,
            y,
            width,
            height
        )
    }

    private fun applyFilter(bitmap: Bitmap): Bitmap {

        val filter = filters[filterIndex]

        if (filterIndex == 0) {
            return bitmap
        }

        val output = Bitmap.createBitmap(
            bitmap.width,
            bitmap.height,
            Bitmap.Config.ARGB_8888
        )

        val canvas = Canvas(output)

        val matrix = ColorMatrix()

        matrix.setSaturation(filter.sat)

        val contrast = filter.contrast

        val offset =
            (1f - contrast) * 127.5f + filter.bright

        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrast * filter.r, 0f, 0f, 0f, offset,
                0f, contrast * filter.g, 0f, 0f, offset,
                0f, 0f, contrast * filter.b, 0f, offset,
                0f, 0f, 0f, 1f, 0f
            )
        )

        matrix.postConcat(contrastMatrix)

        val paint = Paint(
            Paint.ANTI_ALIAS_FLAG
        ).apply {

            colorFilter = ColorMatrixColorFilter(matrix)

            isFilterBitmap = true
        }

        canvas.drawBitmap(
            bitmap,
            0f,
            0f,
            paint
        )

        // Terapkan tint juga ke hasil foto.
        if (filter.tint != Color.TRANSPARENT) {
            canvas.drawColor(
                filter.tint,
                PorterDuff.Mode.SRC_OVER
            )
        }

        return output
    }

    private fun saveBitmap(bitmap: Bitmap): Uri? {

        val values = ContentValues().apply {

            put(
                MediaStore.MediaColumns.DISPLAY_NAME,
                "TamaNeo_${stamp()}.jpg"
            )

            put(
                MediaStore.MediaColumns.MIME_TYPE,
                "image/jpeg"
            )

            if (Build.VERSION.SDK_INT >= 29) {

                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "Pictures/TamaNeoCamera"
                )
            }
        }

        val uri = contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            values
        ) ?: return null

        try {

            val output = contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException(
                    "Output tidak tersedia"
                )

            output.use {
                bitmap.compress(
                    Bitmap.CompressFormat.JPEG,
                    100,
                    it
                )
            }

            return uri

        } catch (e: Exception) {

            contentResolver.delete(uri, null, null)

            throw e
        }
    }

    private fun toggleVideo() {

        if (isRecording) {

            activeRecording?.stop()

            showStatus("Menyimpan video")

            return
        }

        val capture = videoCapture ?: run {

            showStatus("Video belum siap")

            return
        }

        if (!hasPermission(Manifest.permission.RECORD_AUDIO)) {

            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.CAMERA,
                    Manifest.permission.RECORD_AUDIO
                )
            )

            showStatus("Izinkan mikrofon untuk merekam")

            return
        }

        val values = ContentValues().apply {

            put(
                MediaStore.MediaColumns.DISPLAY_NAME,
                "TamaNeo_${stamp()}.mp4"
            )

            put(
                MediaStore.MediaColumns.MIME_TYPE,
                "video/mp4"
            )

            if (Build.VERSION.SDK_INT >= 29) {

                put(
                    MediaStore.Video.Media.RELATIVE_PATH,
                    "Movies/TamaNeoCamera"
                )
            }
        }

        val output = MediaStoreOutputOptions.Builder(
            contentResolver,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        )
            .setContentValues(values)
            .build()

        try {

            activeRecording = capture.output
                .prepareRecording(this, output)
                .withAudioEnabled()
                .start(
                    ContextCompat.getMainExecutor(this)
                ) { event ->

                    when (event) {

                        is VideoRecordEvent.Start -> {

                            isRecording = true

                            shutter.background = rounded(
                                Color.rgb(255, 69, 58),
                                dp(14),
                                Color.WHITE,
                                dp(4)
                            )

                            showStatus("Merekam $mode")
                        }

                        is VideoRecordEvent.Finalize -> {

                            isRecording = false

                            activeRecording = null

                            shutter.background = rounded(
                                Color.rgb(255, 69, 58),
                                dp(60),
                                Color.WHITE,
                                dp(5)
                            )

                            if (!event.hasError()) {

                                latestMedia =
                                    event.outputResults.outputUri

                                showStatus("Video tersimpan")

                            } else {

                                showStatus(
                                    "Rekaman gagal disimpan"
                                )
                            }
                        }
                    }
                }

        } catch (e: Exception) {

            isRecording = false

            activeRecording = null

            showStatus("Tidak dapat memulai video")
        }
    }

    private fun switchCamera() {

        if (isRecording) {

            showStatus("Hentikan rekaman dahulu")

            return
        }

        lensFacing = if (
            lensFacing == CameraSelector.LENS_FACING_BACK
        ) {

            CameraSelector.LENS_FACING_FRONT

        } else {

            CameraSelector.LENS_FACING_BACK
        }

        bindCamera()
    }

    private fun setZoom(requested: Float) {

        val state = camera
            ?.cameraInfo
            ?.zoomState
            ?.value ?: return

        if (requested < state.minZoomRatio) {

            showStatus("0,5x tidak tersedia di HP ini")

            return
        }

        val target = requested.coerceIn(
            state.minZoomRatio,
            state.maxZoomRatio
        )

        currentZoom = target

        camera?.cameraControl?.setZoomRatio(target)

        zoomButtons.forEach { (zoom, button) ->

            button.setTextColor(
                if (zoom == requested) accent
                else Color.WHITE
            )
        }

        showStatus(
            "Zoom ${String.format(Locale.US, "%.1f", target)}x"
        )
    }

    private fun changeExposure(direction: Int) {

        val range = camera
            ?.cameraInfo
            ?.exposureState
            ?.exposureCompensationRange

        if (
            range == null ||
            (range.lower == 0 && range.upper == 0)
        ) {

            showStatus("Exposure tidak didukung")

            return
        }

        exposureIndex = (
            exposureIndex + direction
        ).coerceIn(
            range.lower,
            range.upper
        )

        applyExposure()
    }

    private fun applyExposure() {

        camera?.cameraControl
            ?.setExposureCompensationIndex(exposureIndex)

        showStatus("Exposure: $exposureIndex")
    }

    private fun focusAt(x: Float, y: Float) {

        val point = previewView
            .meteringPointFactory
            .createPoint(x, y)

        val action = FocusMeteringAction.Builder(
            point,
            FocusMeteringAction.FLAG_AF or
                FocusMeteringAction.FLAG_AE
        )
            .setAutoCancelDuration(
                3,
                TimeUnit.SECONDS
            )
            .build()

        camera?.cameraControl
            ?.startFocusAndMetering(action)
    }

    private fun openLatestMedia() {

        val uri = latestMedia ?: run {

            showStatus("Belum ada media baru")

            return
        }

        try {

            startActivity(
                Intent(Intent.ACTION_VIEW).apply {

                    setDataAndType(
                        uri,
                        contentResolver.getType(uri) ?: "*/*"
                    )

                    addFlags(
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            )

        } catch (e: Exception) {

            showStatus(
                "Tidak ada aplikasi untuk membuka media"
            )
        }
    }

    private fun rounded(
        fill: Int,
        radius: Int,
        stroke: Int,
        strokeWidth: Int = dp(1)
    ): GradientDrawable {

        return GradientDrawable().apply {

            setColor(fill)

            cornerRadius = radius.toFloat()

            setStroke(
                strokeWidth,
                stroke
            )
        }
    }

    private val hideStatus = Runnable {

        if (::statusText.isInitialized) {
            statusText.visibility = View.GONE
        }
    }

    private fun showStatus(message: String) {

        if (!::statusText.isInitialized) {
            return
        }

        statusText.text = message.uppercase(
            Locale.getDefault()
        )

        statusText.visibility = View.VISIBLE

        statusText.removeCallbacks(hideStatus)

        statusText.postDelayed(
            hideStatus,
            2200
        )
    }

    private fun stamp(): String {

        return SimpleDateFormat(
            "yyyyMMdd_HHmmss",
            Locale.US
        ).format(Date())
    }

    private fun dp(value: Int): Int {

        return (
            value * resources.displayMetrics.density
        ).toInt()
    }

    override fun onDestroy() {

        activeRecording?.stop()

        cameraProvider?.unbindAll()

        super.onDestroy()
    }
}
