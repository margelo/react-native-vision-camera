package com.margelo.nitro.camera.hybrids.instances

import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.RectF
import android.hardware.camera2.params.Face
import com.margelo.nitro.camera.BoundingBox
import com.margelo.nitro.camera.HybridScannedFaceSpec
import com.margelo.nitro.camera.ScannedObjectType

class HybridScannedFace private constructor(
  override val faceID: Double,
  override val boundingBox: BoundingBox,
  private val sensorBounds: RectF,
) : HybridScannedFaceSpec() {
  override val type = ScannedObjectType.FACE
  override val hasRollAngle = false
  override val rollAngle = 0.0
  override val hasYawAngle = false
  override val yawAngle = 0.0

  fun toViewCoordinates(
    sensorToView: Matrix,
    pixelRatio: Float,
  ): HybridScannedFace {
    val viewBounds = RectF()
    sensorToView.mapRect(viewBounds, sensorBounds)
    val density = pixelRatio.toDouble()
    val box = BoundingBox(viewBounds.left / density, viewBounds.top / density, viewBounds.width() / density, viewBounds.height() / density)
    return HybridScannedFace(faceID, box, sensorBounds)
  }

  companion object {
    fun fromCamera2(
      face: Face,
      cropRegion: Rect,
      activeArray: Rect,
    ): HybridScannedFace? {
      val visibleBounds = Rect(face.bounds)
      if (!visibleBounds.intersect(cropRegion)) return null

      // Camera2 reports faces and the crop region in the same post-zoom coordinate system.
      val width = cropRegion.width().toDouble()
      val height = cropRegion.height().toDouble()
      val box =
        BoundingBox(
          (visibleBounds.left - cropRegion.left) / width,
          (visibleBounds.top - cropRegion.top) / height,
          visibleBounds.width() / width,
          visibleBounds.height() / height,
        )
      // CameraX maps the full active array to the preview, including its rotation, mirroring and viewport crop.
      val sensorBounds =
        RectF(
          (activeArray.left + box.x * activeArray.width()).toFloat(),
          (activeArray.top + box.y * activeArray.height()).toFloat(),
          (activeArray.left + (box.x + box.width) * activeArray.width()).toFloat(),
          (activeArray.top + (box.y + box.height) * activeArray.height()).toFloat(),
        )
      return HybridScannedFace(face.id.toDouble(), box, sensorBounds)
    }
  }
}
