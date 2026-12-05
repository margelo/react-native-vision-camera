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
import com.margelo.nitro.camera.public.NativeCameraOutput
import com.margelo.nitro.camera.public.NativePreviewOutput
import com.margelo.nitro.core.Promise
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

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

  private val uiScope = CoroutineScope(Dispatchers.Main.immediate)
  private var isPaused = false
  private var preview: Preview? = null
  private var surfaceProvider: Preview.SurfaceProvider? = null

  override fun pause(): Promise<Unit> = setPaused(true)

  override fun resume(): Promise<Unit> = setPaused(false)

  private fun setPaused(paused: Boolean): Promise<Unit> =
    Promise.async(uiScope) {
      if (isPaused != paused) {
        isPaused = paused
        preview?.setSurfaceProvider(if (paused) null else surfaceProvider)
      }
    }

  override fun setSurfaceProvider(surfaceProvider: Preview.SurfaceProvider) {
    this.surfaceProvider = surfaceProvider
    if (!isPaused) {
      preview?.setSurfaceProvider(surfaceProvider)
    }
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
      if (!isPaused) {
        preview.setSurfaceProvider(surfaceProvider)
      }
    }
  }
}
