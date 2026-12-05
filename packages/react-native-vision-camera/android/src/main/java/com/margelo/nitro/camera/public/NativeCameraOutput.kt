package com.margelo.nitro.camera.public

import android.util.Range
import androidx.camera.core.CameraInfo
import androidx.camera.core.UseCase
import androidx.camera.lifecycle.ProcessCameraProvider
import com.margelo.nitro.camera.MirrorMode
import com.margelo.nitro.camera.TargetDynamicRange
import com.margelo.nitro.camera.TargetStabilizationMode

interface NativeCameraOutput {
  /**
   * Resolved configuration for a camera output.
   * `null` values mean "no constraint specified, platform decides".
   */
  data class Config(
    val fpsRange: Range<Int>?,
    val previewStabilizationMode: TargetStabilizationMode?,
    val videoStabilizationMode: TargetStabilizationMode?,
    val videoDynamicRange: TargetDynamicRange?,
    val photoHDR: Boolean?,
  )

  /**
   * A [UseCase] that has been prepared by a [NativeCameraOutput],
   * but not yet attached to the Camera.
   *
   * The output captures its own typed reference (e.g. [androidx.camera.core.ImageCapture],
   * [androidx.camera.core.Preview]) inside its attachment callback at creation time,
   * so no downcasting is ever needed.
   *
   * After `bindToLifecycle(...)`, call [notifyAttached] with the provider and
   * the bound camera's [CameraInfo] so the output can query its capabilities.
   */
  class PreparedUseCase private constructor(
    val useCase: UseCase,
    private val onAttachedToCamera: (getBoundCameraInfo: () -> CameraInfo?) -> Unit,
  ) {
    constructor(useCase: UseCase, onAttached: () -> Unit) : this(useCase, { _ -> onAttached() })

    /** Notify an output that does not need camera information. */
    fun notifyAttached() = onAttachedToCamera { null }

    fun notifyAttached(
      provider: ProcessCameraProvider,
      cameraInfo: CameraInfo,
    ) = onAttachedToCamera {
      // Another session can unbind this use case, including via unbindAll().
      if (provider.isBound(useCase)) cameraInfo else null
    }

    internal companion object {
      fun withCameraInfo(
        useCase: UseCase,
        onAttached: (getBoundCameraInfo: () -> CameraInfo?) -> Unit,
      ): PreparedUseCase = PreparedUseCase(useCase, onAttached)
    }
  }

  /**
   * Get the currently selected [MirrorMode].
   */
  val mirrorMode: MirrorMode

  /**
   * Creates a [PreparedUseCase] for the given [Config].
   *
   * This may be called multiple times for probing feature
   * compatibility (e.g. in [ConstraintResolver]).
   * Only the final winning [PreparedUseCase] will have
   * [PreparedUseCase.notifyAttached] called on it.
   *
   * You may re-use a previously created [UseCase]
   * if the given [config] is the same for your
   * [UseCase], which could result in better
   * performance and session start times with large
   * allocations.
   */
  fun createUseCase(
    mirrorMode: MirrorMode,
    config: Config,
  ): PreparedUseCase
}
