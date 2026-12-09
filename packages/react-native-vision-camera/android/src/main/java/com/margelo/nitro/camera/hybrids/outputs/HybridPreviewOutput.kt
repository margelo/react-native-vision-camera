package com.margelo.nitro.camera.hybrids.outputs

import androidx.camera.core.Preview
import com.margelo.nitro.camera.CameraOrientation
import com.margelo.nitro.camera.HybridCameraPreviewOutputSpec
import com.margelo.nitro.camera.MediaType
import com.margelo.nitro.camera.MirrorMode
import com.margelo.nitro.camera.Size
import com.margelo.nitro.camera.TargetStabilizationMode
import com.margelo.nitro.camera.extensions.converters.fromMirrorMode
import com.margelo.nitro.camera.extensions.converters.toMirrorMode
import com.margelo.nitro.camera.extensions.converters.toSize
import com.margelo.nitro.camera.extensions.surfaceRotation
import com.margelo.nitro.camera.public.NativeCameraOutput
import com.margelo.nitro.camera.public.NativePreviewOutput

class HybridPreviewOutput :
  HybridCameraPreviewOutputSpec(),
  NativeCameraOutput,
  NativePreviewOutput {
  override val mediaType: MediaType = MediaType.VIDEO
  private var fixedOrientation: CameraOrientation? = null
  override var outputOrientation: CameraOrientation
    get() = fixedOrientation ?: CameraOrientation.UP
    set(value) {
      fixedOrientation = value
      preview?.targetRotation = value.surfaceRotation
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
          fixedOrientation?.let { setTargetRotation(it.surfaceRotation) }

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
