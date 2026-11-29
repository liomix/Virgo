package com.liomix.virgo.feature.subscription.component

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.zxing.BinaryBitmap
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.liomix.virgo.component.Button
import com.liomix.virgo.component.ButtonStyle
import com.liomix.virgo.designsystem.Space
import java.util.concurrent.Executor
import java.util.concurrent.Executors

/**
 * 扫码：整屏相机预览，中间一个取景框，认出一个二维码就把文字交出去。
 *
 * ## 为什么是 Dialog 而不是页面里的浮层
 *
 * 相机要整屏、要盖住底栏。页面里的浮层画在内容区之内 —— 悬浮底栏会浮在它上面，
 * 一条导航胶囊压在取景框下沿，很难看。Dialog 是独立窗口，天然在所有页面内容之上，
 * 也顺带解决了「相机预览被别的视图盖住」这类问题。
 *
 * 代价是它拿不到 [com.liomix.virgo.component.LocalBackdropState]，所以这里不做玻璃：全是黑的。
 *
 * ## 解码
 *
 * 只取 Y 平面（亮度）交给 zxing —— 二维码认的是黑白格，用不上色彩。
 * 每帧只试一次、认出来就上锁：一帧里可能同时出现好几个候选，重复回调会让上层导入两次。
 *
 * @param onResult 认出二维码后的回调，参数是二维码里的原文（通常是一个订阅地址）
 * @param onClose 关闭；用户按返回键或点右上角都会走到这里
 */
@Composable
fun QRCodeScan(
    onResult: (String) -> Unit,
    onClose: () -> Unit,
) {
    Dialog(
        onDismissRequest = onClose,
        // 关掉平台默认宽度与系统栏自适应：相机要贴着屏幕边。
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val context = LocalContext.current
        var granted by remember { mutableStateOf(context.hasCameraPermission()) }
        val requestPermission = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { granted = it }

        // 一进来就申请：扫码这个动作本身已经表达了「我要用相机」。
        LaunchedEffect(Unit) {
            if (!granted) requestPermission.launch(Manifest.permission.CAMERA)
        }

        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            if (granted) {
                CameraPreview(onBarcode = onResult)
                Viewfinder()
            } else {
                PermissionHint(onRequest = { requestPermission.launch(Manifest.permission.CAMERA) })
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(Space.sm),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "关闭",
                    tint = Color.White,
                )
            }
        }
    }
}

/** 取景框：告诉用户「往这儿放」，也挡住屏幕四个角的干扰。 */
@Composable
private fun Viewfinder() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(240.dp)
                .border(
                    width = 2.dp,
                    color = Color.White.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(20.dp),
                ),
        )
        Text(
            text = "把二维码放进框里",
            modifier = Modifier.offset(y = 160.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PermissionHint(onRequest: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(Space.xxl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "需要相机权限才能扫码",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
        )
        Text(
            text = "也可以在弹窗里选「从链接导入」，直接粘贴地址",
            modifier = Modifier.padding(top = Space.sm),
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
        )
        Button(
            text = "去授权",
            onClick = onRequest,
            modifier = Modifier.padding(top = Space.lg),
            style = ButtonStyle.Tonal,
        )
    }
}

@Composable
private fun CameraPreview(onBarcode: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val analyzer = remember(onBarcode) { QrAnalyzer(onBarcode) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val mainExecutor = remember {
        val handler = Handler(Looper.getMainLooper())
        Executor { command -> handler.post(command) }
    }

    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { viewContext ->
            val previewView = PreviewView(viewContext).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            }
            val providerFuture = ProcessCameraProvider.getInstance(viewContext)
            providerFuture.addListener({
                val provider = providerFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val analysis = ImageAnalysis.Builder()
                    // 只留最新一帧：扫码要的是「此刻」的画面，排队只会延迟。
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { it.setAnalyzer(analysisExecutor, analyzer) }
                // 相机被别处占用会抛异常（比如系统相机正在用），此时保持黑屏而不是崩掉。
                runCatching {
                    provider.unbindAll()
                    provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis,
                    )
                }
            }, mainExecutor)
            previewView
        },
    )
}

/**
 * 逐帧解二维码。
 *
 * `delivered` 是必需的：一帧里可能同时命中多个候选，回调两次就等于导入两条。
 * 它在相机线程上读写，所以标 `@Volatile`。
 */
private class QrAnalyzer(private val onBarcode: (String) -> Unit) : ImageAnalysis.Analyzer {

    private val reader = QRCodeReader()

    @Volatile
    private var delivered = false

    override fun analyze(image: ImageProxy) {
        try {
            if (delivered) return
            val text = image.decodeText() ?: return
            delivered = true
            onBarcode(text)
        } finally {
            image.close()
        }
    }

    private fun ImageProxy.decodeText(): String? {
        val plane = planes.firstOrNull() ?: return null
        // Y 平面每个像素一个字节；别的排布说明这一帧不是给亮度解析用的，直接跳过。
        if (plane.pixelStride != 1) return null
        val rowStride = plane.rowStride
        if (rowStride < width) return null

        val buffer = plane.buffer
        buffer.rewind()
        val data = ByteArray(width * height)
        if (rowStride == width) {
            buffer.get(data, 0, minOf(data.size, buffer.remaining()))
        } else {
            // 每行末尾有对齐填充：逐行拷，把填充丢掉，得到一个紧实的 width × height 缓冲。
            val row = ByteArray(rowStride)
            for (y in 0 until height) {
                val read = minOf(rowStride, buffer.remaining())
                if (read <= 0) break
                buffer.get(row, 0, read)
                System.arraycopy(row, 0, data, y * width, minOf(width, read))
            }
        }

        val source = PlanarYUVLuminanceSource(data, width, height, 0, 0, width, height, false)
        return runCatching { reader.decode(BinaryBitmap(HybridBinarizer(source))).text }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }
}

private fun Context.hasCameraPermission(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    } else {
        // Android 6 之前是安装时授权：问 PackageManager 才是准的。
        packageManager.checkPermission(Manifest.permission.CAMERA, packageName) ==
            PackageManager.PERMISSION_GRANTED
    }
