package com.margelo.nitro.camera.hybrids.outputs

import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import com.margelo.nitro.camera.CameraOrientation
import com.margelo.nitro.camera.HybridCameraPreviewOutputSpec
import com.margelo.nitro.camera.MediaType
import com.margelo.nitro.camera.MirrorMode
import com.margelo.nitro.camera.Size
import com.margelo.nitro.camera.TargetStabilizationMode
import com.margelo.nitro.camera.extensions.converters.fromMirrorMode
import com.margelo.nitro.camera.extensions.converters.toMirrorMode
import com.margelo.nitro.camera.extensions.converters.toSize
import com.margelo.nitro.camera.public.NativeCameraOutput
import com.margelo.nitro.camera.public.NativePreviewOutput

class HybridPreviewOutput :
  HybridCameraPreviewOutputSpec(),
  NativeCameraOutput,
  NativePreviewOutput {
  override val mediaType: MediaType = MediaType.VIDEO
  override var outputOrientation: CameraOrientation
    get() = CameraOrientation.UP
    set(_) {
      // Setting orientation in a Preview output does nothing.
      // It is controlled by the PreviewView.
    }
  override val mirrorMode: MirrorMode
    get() {
      val preview = preview ?: return MirrorMode.AUTO
      return MirrorMode.fromMirrorMode(preview.mirrorMode)
    }
  override val currentResolution: Size?
    get() = preview?.resolutionInfo?.resolution?.toSize()

  private var preview: Preview? = null
  private var surfaceProvider: Preview.SurfaceProvider? = null

  override fun setSurfaceProvider(surfaceProvider: Preview.SurfaceProvider) {
    this.surfaceProvider = surfaceProvider
    preview?.surfaceProvider = surfaceProvider
  }

  override fun removeSurfaceProvider(surfaceProvider: Preview.SurfaceProvider) {
    if (this.surfaceProvider == surfaceProvider) {
      this.surfaceProvider = null
      preview?.surfaceProvider = null
    }
  }

  override fun createUseCase(
    mirrorMode: MirrorMode,
    config: NativeCameraOutput.Config,
  ): NativeCameraOutput.PreparedUseCase {
    val preview =
      Preview
        .Builder()
        .apply {
          // isMirrored={...}
          setMirrorMode(mirrorMode.toMirrorMode())

          // Aspect Ratio - CameraX defaults to 4:3. If there is a video output, stream in the aspect
          // ratio it records in instead, so the Preview shows the field of view that is recorded.
          config.videoAspectRatio?.let { aspectRatio ->
            val aspectRatioStrategy = AspectRatioStrategy(aspectRatio, AspectRatioStrategy.FALLBACK_RULE_AUTO)
            val resolutionSelector =
              ResolutionSelector
                .Builder()
                .setAspectRatioStrategy(aspectRatioStrategy)
                .build()
            setResolutionSelector(resolutionSelector)
          }

          // stabilizationMode={...}
          when (config.previewStabilizationMode) {
            TargetStabilizationMode.OFF -> {
              // Stabilization is explicitly disabled.
              setPreviewStabilizationEnabled(false)
            }
            null, TargetStabilizationMode.AUTO -> {
              // Unspecified - might be enabled, might be disabled.
            }
            else -> {
              // Stabilization is explicitly enabled, no matter if it's `STANDARD`, `CINEMATIC`, etc - Android only knows "ON".
              setPreviewStabilizationEnabled(true)
            }
          }
        }.build()

    return NativeCameraOutput.PreparedUseCase(preview) {
      this.preview = preview
      this.preview?.surfaceProvider = surfaceProvider
    }
  }
}
