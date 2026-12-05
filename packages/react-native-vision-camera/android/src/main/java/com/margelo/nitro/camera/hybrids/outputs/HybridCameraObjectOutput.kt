package com.margelo.nitro.camera.hybrids.outputs

import android.graphics.Rect
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.CaptureResult
import android.hardware.camera2.TotalCaptureResult
import android.os.Build
import androidx.camera.camera2.interop.camera2Interop
import androidx.camera.core.CameraInfo
import androidx.camera.core.SessionConfig
import com.margelo.nitro.camera.CameraOrientation
import com.margelo.nitro.camera.HybridCameraObjectOutputSpec
import com.margelo.nitro.camera.HybridScannedObjectSpec
import com.margelo.nitro.camera.MediaType
import com.margelo.nitro.camera.ObjectOutputOptions
import com.margelo.nitro.camera.ScannedObjectType
import com.margelo.nitro.camera.Size
import com.margelo.nitro.camera.extensions.cameraCharacteristicsOrNull
import com.margelo.nitro.camera.hybrids.instances.HybridScannedFace
import com.margelo.nitro.camera.utils.IdentifiableExecutor

class HybridCameraObjectOutput(
  options: ObjectOutputOptions,
) : HybridCameraObjectOutputSpec() {
  override val mediaType = MediaType.METADATA
  override var outputOrientation = CameraOrientation.UP
  override val currentResolution: Size? = null

  private val detectsFaces = ScannedObjectType.FACE in options.enabledObjectTypes

  @Volatile
  private var onObjectsScanned: ((Array<HybridScannedObjectSpec>) -> Unit)? = null

  override fun setOnObjectsScannedCallback(onObjectsScanned: ((Array<HybridScannedObjectSpec>) -> Unit)?) {
    this.onObjectsScanned = onObjectsScanned
  }

  override fun dispose() {
    onObjectsScanned = null
    super.dispose()
  }

  companion object {
    private val executor = IdentifiableExecutor("com.margelo.camera.face-detection")

    fun configure(
      builder: SessionConfig.Builder,
      outputs: List<HybridCameraObjectOutput>,
      cameraInfo: CameraInfo,
      isDeliveryEnabled: (() -> Boolean)?,
    ) {
      val faceOutputs = outputs.filter { it.detectsFaces }
      if (faceOutputs.isEmpty()) return
      val characteristics = cameraInfo.cameraCharacteristicsOrNull ?: return
      val modes = characteristics[CameraCharacteristics.STATISTICS_INFO_AVAILABLE_FACE_DETECT_MODES] ?: return
      val mode =
        when {
          CaptureRequest.STATISTICS_FACE_DETECT_MODE_FULL in modes -> CaptureRequest.STATISTICS_FACE_DETECT_MODE_FULL
          CaptureRequest.STATISTICS_FACE_DETECT_MODE_SIMPLE in modes -> CaptureRequest.STATISTICS_FACE_DETECT_MODE_SIMPLE
          else -> return
        }
      val activeArray = characteristics[CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE] ?: return
      if (activeArray.isEmpty) return
      builder.camera2Interop {
        setCaptureRequestOption(CaptureRequest.STATISTICS_FACE_DETECT_MODE, mode)
        if (isDeliveryEnabled != null) {
          val uncorrectedArray = characteristics[CameraCharacteristics.SENSOR_INFO_PRE_CORRECTION_ACTIVE_ARRAY_SIZE]
          setRepeatingCaptureCallback(executor, FaceCaptureCallback(faceOutputs, activeArray, uncorrectedArray, isDeliveryEnabled))
        }
      }
    }
  }

  private class FaceCaptureCallback(
    val outputs: List<HybridCameraObjectOutput>,
    val activeArray: Rect,
    uncorrectedArray: Rect?,
    val isDeliveryEnabled: () -> Boolean,
  ) : CameraCaptureSession.CaptureCallback() {
    val fullCrop = Rect(0, 0, activeArray.width(), activeArray.height())
    val uncorrectedFullCrop = uncorrectedArray?.takeUnless { it.isEmpty }?.let { Rect(0, 0, it.width(), it.height()) } ?: fullCrop

    override fun onCaptureCompleted(
      session: CameraCaptureSession,
      request: CaptureRequest,
      result: TotalCaptureResult,
    ) {
      if (!isDeliveryEnabled() || outputs.none { it.onObjectsScanned != null }) return
      // Camera2 reports both faces and the crop relative to the same active array.
      val crop =
        result[CaptureResult.SCALER_CROP_REGION]?.takeUnless { it.isEmpty }
          ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            result[CaptureResult.DISTORTION_CORRECTION_MODE] == CaptureResult.DISTORTION_CORRECTION_MODE_OFF
          ) {
            uncorrectedFullCrop
          } else {
            fullCrop
          }
      val faces =
        result[CaptureResult.STATISTICS_FACES]
          .orEmpty()
          .mapNotNull { face -> HybridScannedFace.fromCamera2(face, crop, activeArray) }
          .toTypedArray<HybridScannedObjectSpec>()
      if (isDeliveryEnabled()) outputs.forEach { it.onObjectsScanned?.invoke(faces) }
    }
  }
}
