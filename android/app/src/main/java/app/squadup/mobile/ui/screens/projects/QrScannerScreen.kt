package app.squadup.mobile.ui.screens.projects

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import app.squadup.mobile.data.api.ApiResult
import app.squadup.mobile.data.api.ApiService
import app.squadup.mobile.data.api.apiCall
import app.squadup.mobile.data.models.JoinProjectResponse
import app.squadup.mobile.ui.components.LoadingState
import app.squadup.mobile.ui.components.NeoButton
import app.squadup.mobile.ui.components.NeoCard
import app.squadup.mobile.ui.components.NeoOutlineButton
import app.squadup.mobile.ui.components.NeoTextField
import app.squadup.mobile.ui.components.SectionHeader
import app.squadup.mobile.ui.theme.Neo
import app.squadup.mobile.ui.theme.NeoGreenLight
import app.squadup.mobile.ui.theme.NeoRedLight
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

/** Accepts a bare code, `squadup://join/CODE`, or any URL ending in `/join/CODE`. */
fun extractJoinCode(raw: String): String? {
    val s = raw.trim()
    val code = if (s.contains("join/")) s.substringAfterLast("join/") else s
    return code.trim('/', ' ').takeIf { it.isNotEmpty() && it.length <= 32 && it.all { c -> c.isLetterOrDigit() || c == '-' } }
}

data class JoinState(
    val joining: Boolean = false,
    val result: JoinProjectResponse? = null,
    val error: String? = null,
)

@HiltViewModel
class JoinViewModel @Inject constructor(
    private val api: ApiService,
    savedState: SavedStateHandle,
) : ViewModel() {
    private val _state = MutableStateFlow(JoinState())
    val state = _state.asStateFlow()

    /** Present when opened from a deep link (`join/{code}` route). */
    val linkCode: String? = savedState.get<String>("code")

    init { linkCode?.let(::join) }

    fun join(code: String) {
        if (_state.value.joining) return
        _state.value = JoinState(joining = true)
        viewModelScope.launch {
            _state.value = when (val res = apiCall { api.joinByCode(code.uppercase()) }) {
                is ApiResult.Ok -> JoinState(result = res.value)
                is ApiResult.Err -> JoinState(error = if (res.code == 404) "No squad found for code \"$code\"." else res.message)
            }
        }
    }

    fun reset() { _state.value = JoinState() }
}

@Composable
fun QrScannerScreen(
    onJoined: (String) -> Unit,
    viewModel: JoinViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    var hasCamera by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var askedOnce by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasCamera = it }
    LaunchedEffect(Unit) {
        if (!hasCamera && !askedOnce) { askedOnce = true; launcher.launch(Manifest.permission.CAMERA) }
    }
    LaunchedEffect(state.result) { state.result?.let { onJoined(it.projectId) } }

    var manual by rememberSaveable { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val frame = RoundedCornerShape(16.dp)
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(frame)
                .background(Neo.colors.surfaceAlt, frame)
                .border(3.dp, Neo.colors.border, frame),
            contentAlignment = Alignment.Center,
        ) {
            when {
                state.joining -> LoadingState(label = "Joining squad…")
                hasCamera -> CameraScanner(
                    paused = state.error != null,
                    onCode = { raw -> extractJoinCode(raw)?.let(viewModel::join) },
                )
                else -> Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.CameraAlt, null, tint = Neo.colors.ink)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Allow camera access to scan a squad's QR code, or type the code below.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(14.dp))
                    NeoButton(text = "Allow camera", onClick = { launcher.launch(Manifest.permission.CAMERA) })
                }
            }
        }

        state.error?.let { err ->
            NeoCard(Modifier.fillMaxWidth(), backgroundColor = NeoRedLight, shadowOffset = 3.dp) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ErrorOutline, null)
                        Spacer(Modifier.width(8.dp))
                        Text(err, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    NeoOutlineButton("Scan again", viewModel::reset)
                }
            }
        }

        SectionHeader("Or enter a code")
        NeoTextField(
            value = manual,
            onValueChange = { manual = it.filter { c -> c.isLetterOrDigit() || c == '-' }.take(16).uppercase() },
            placeholder = "e.g. K7P2QX",
            leadingIcon = Icons.Default.Key,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { if (manual.isNotBlank()) viewModel.join(manual) }),
        )
        NeoButton(
            text = "Join squad",
            icon = Icons.Default.Groups,
            enabled = manual.length >= 4,
            loading = state.joining,
            onClick = { viewModel.join(manual) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * CameraX preview + ML Kit analysis. Frames are analysed on a background executor (not the main thread) and the
 * first valid hit wins; further frames are dropped until [paused] goes back to false.
 */
@Composable
private fun CameraScanner(paused: Boolean, onCode: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val handled = remember { AtomicBoolean(false) }
    LaunchedEffect(paused) { if (!paused) handled.set(false) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember {
        BarcodeScanning.getClient(BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build())
    }
    val providerFuture = remember { ProcessCameraProvider.getInstance(context) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { providerFuture.get().unbindAll() }
            scanner.close()
            executor.shutdown()
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val view = PreviewView(ctx).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
            providerFuture.addListener({
                val provider = providerFuture.get()
                val preview = Preview.Builder().build().also { it.surfaceProvider = view.surfaceProvider }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(executor) { proxy ->
                    val media = proxy.image
                    if (media == null || handled.get()) { proxy.close(); return@setAnalyzer }
                    scanner.process(InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees))
                        .addOnSuccessListener { codes ->
                            val raw = codes.firstNotNullOfOrNull { it.rawValue }
                            if (raw != null && extractJoinCode(raw) != null && handled.compareAndSet(false, true)) {
                                ContextCompat.getMainExecutor(ctx).execute { onCode(raw) }
                            }
                        }
                        .addOnCompleteListener { proxy.close() }
                }
                runCatching {
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                }
            }, ContextCompat.getMainExecutor(ctx))
            view
        },
    )
}

/** Landing screen for `squadup://join/{code}` deep links. */
@Composable
fun JoinByCodeScreen(
    onOpenProject: (String) -> Unit,
    onDone: () -> Unit,
    viewModel: JoinViewModel = hiltViewModel(),
) {
    val s by viewModel.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
        when {
            s.joining || (s.result == null && s.error == null) -> LoadingState(label = "Joining squad ${viewModel.linkCode.orEmpty()}…")
            s.result != null -> NeoCard(Modifier.fillMaxWidth(), backgroundColor = NeoGreenLight) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("You're in!", style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(s.result!!.message, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    NeoButton(text = "Open project", onClick = { onOpenProject(s.result!!.projectId) })
                }
            }
            else -> NeoCard(Modifier.fillMaxWidth(), backgroundColor = NeoRedLight) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Couldn't join", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(6.dp))
                    Text(s.error.orEmpty(), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NeoOutlineButton("Back", onDone)
                        viewModel.linkCode?.let { code -> NeoButton(text = "Retry", onClick = { viewModel.join(code) }) }
                    }
                }
            }
        }
    }
}
