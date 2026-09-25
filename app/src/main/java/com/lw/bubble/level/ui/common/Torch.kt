package com.lw.bubble.level.ui.common

import android.content.Context
import android.hardware.camera2.CameraManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/** Small holder that toggles the device torch. */
class TorchController(context: Context) {
    private val cameraManager =
        context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val cameraId: String? = runCatching {
        cameraManager.cameraIdList.firstOrNull { id ->
            cameraManager.getCameraCharacteristics(id)
                .get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }.getOrNull()

    val hasTorch: Boolean get() = cameraId != null

    fun setEnabled(on: Boolean) {
        val id = cameraId ?: return
        runCatching { cameraManager.setTorchMode(id, on) }
    }
}

@Composable
fun rememberTorch(): Pair<Boolean, () -> Unit> {
    val context = LocalContext.current
    val controller = remember { TorchController(context) }
    var on by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { if (on) controller.setEnabled(false) }
    }

    val toggle = {
        val next = !on
        controller.setEnabled(next)
        on = next
    }
    return on to toggle
}
