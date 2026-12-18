package com.margelo.nitro.camera.session

import androidx.annotation.UiThread
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfo
import androidx.camera.core.SessionConfig
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.lifecycle.LifecycleOwner
import com.margelo.nitro.camera.CameraOutputConfiguration
import com.margelo.nitro.camera.Constraint
import com.margelo.nitro.camera.public.NativeCameraOutput
import com.margelo.nitro.camera.public.ReusableCameraOutput

class CameraSessionConfig(
  val cameraInfo: CameraInfo,
  val outputs: Array<CameraOutputConfiguration>,
  val constraints: Array<Constraint>,
  val sessionConfig: SessionConfig,
  val preparedUseCases: List<NativeCameraOutput.PreparedUseCase>,
  val resolvedConfig: NativeCameraOutput.Config,
) {
  // Only the UseCase overload lets CameraX keep existing streams attached.
  // Constraints (e.g. FPS, HDR) need joint negotiation across all outputs.
  private val bindIndividually = constraints.isEmpty() && outputs.all { it.output is ReusableCameraOutput }
  private val useCases get() = sessionConfig.useCases

  // An output may have been attached to another session since we last configured it.
  internal fun reusableUseCase(output: CameraOutputConfiguration): NativeCameraOutput.PreparedUseCase? {
    val current = (output.output as? ReusableCameraOutput)?.currentUseCase ?: return null
    val index = outputs.indexOf(output)
    return preparedUseCases.getOrNull(index)?.takeIf { it.useCase === current }
  }

  internal fun notifyAttached() {
    preparedUseCases.forEachIndexed { index, prepared ->
      // Reassigning an existing surface provider would reset the preview pipeline.
      val output = outputs[index].output as? ReusableCameraOutput
      if (output?.currentUseCase !== prepared.useCase) prepared.notifyAttached()
    }
  }

  internal fun isBound(provider: ProcessCameraProvider): Boolean =
    if (bindIndividually) useCases.all { provider.isBound(it) } else provider.isBound(sessionConfig)

  @UiThread
  internal fun unbind(provider: ProcessCameraProvider) {
    if (bindIndividually) {
      provider.unbind(*useCases.toTypedArray())
    } else {
      provider.unbind(sessionConfig)
    }
  }

  @UiThread
  internal fun bind(
    provider: ProcessCameraProvider,
    owner: LifecycleOwner,
    current: ActiveCameraSessionSingle?,
  ): Camera {
    val previous = current?.config
    val selector = cameraInfo.cameraSelector
    if (!bindIndividually) {
      // CameraX replaces a SessionConfig on the same lifecycle, but doesn't
      // allow mixing it with individually bound use cases.
      if (previous?.bindIndividually == true) previous.unbind(provider)
      return provider.bindToLifecycle(owner, selector, sessionConfig)
    }

    if (previous != null && previous.bindIndividually && previous.cameraInfo === cameraInfo) {
      val removed = previous.useCases - useCases
      val added = useCases - previous.useCases
      if (removed.isNotEmpty()) provider.unbind(*removed.toTypedArray())
      if (added.isEmpty()) return current.camera
      if (added.size < useCases.size) {
        try {
          return provider.bindToLifecycle(owner, selector, *added.toTypedArray())
        } catch (_: IllegalArgumentException) {
          // A retained stream's resolution can prevent adding another output.
          // Let CameraX negotiate all resolutions together in a single bind.
          unbind(provider)
        }
      }
    } else {
      previous?.unbind(provider)
    }
    return provider.bindToLifecycle(owner, selector, *useCases.toTypedArray())
  }
}
