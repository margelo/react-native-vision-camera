package com.margelo.nitro.camera.extensions

import android.graphics.Rect
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest

internal class FaceDetectionConfig(
  val mode: Int,
  val activeArray: Rect,
)

internal fun CameraCharacteristics.getFaceDetectionConfig(): FaceDetectionConfig? {
  val modes = this[CameraCharacteristics.STATISTICS_INFO_AVAILABLE_FACE_DETECT_MODES] ?: return null
  val mode =
    when {
      CaptureRequest.STATISTICS_FACE_DETECT_MODE_FULL in modes -> CaptureRequest.STATISTICS_FACE_DETECT_MODE_FULL
      CaptureRequest.STATISTICS_FACE_DETECT_MODE_SIMPLE in modes -> CaptureRequest.STATISTICS_FACE_DETECT_MODE_SIMPLE
      else -> return null
    }
  val activeArray = this[CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE] ?: return null
  if (activeArray.isEmpty) return null
  return FaceDetectionConfig(mode, activeArray)
}
