package app.nim.launcher

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.widget.Toast

internal class FlashlightToggle(private val context: Context) {
    private val manager = context.getSystemService(CameraManager::class.java)
    private val cameraId = manager.cameraIdList.firstOrNull { id ->
        val camera = manager.getCameraCharacteristics(id)
        camera[CameraCharacteristics.LENS_FACING] == CameraCharacteristics.LENS_FACING_BACK &&
            camera[CameraCharacteristics.FLASH_INFO_AVAILABLE] == true
    }

    private var waitingForStatus = cameraId != null
    private var pendingToggle = false
    private var enabled: Boolean? = null
    private val callback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == this@FlashlightToggle.cameraId) updateStatus(enabled)
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (cameraId == this@FlashlightToggle.cameraId) updateStatus(null)
        }
    }

    init {
        if (cameraId != null) manager.registerTorchCallback(context.mainExecutor, callback)
    }

    fun toggle() {
        if (waitingForStatus) {
            pendingToggle = !pendingToggle
            return
        }

        val id = cameraId
        val current = enabled
        if (id == null || current == null) {
            showUnavailable()
            return
        }
        runCatching { manager.setTorchMode(id, !current) }
            .onSuccess { enabled = !current }
            .onFailure { showUnavailable() }
    }

    fun close() {
        pendingToggle = false
        if (cameraId != null) manager.unregisterTorchCallback(callback)
    }

    private fun updateStatus(value: Boolean?) {
        enabled = value
        waitingForStatus = false
        if (pendingToggle) {
            pendingToggle = false
            toggle()
        }
    }

    private fun showUnavailable() {
        Toast.makeText(context, "Flashlight unavailable", Toast.LENGTH_SHORT).show()
    }
}
