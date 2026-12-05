import type { CameraSession } from '../session/CameraSession.nitro'
import type { PreviewView } from '../views/PreviewView.nitro'
import type { CameraOutput } from './CameraOutput.nitro'

/**
 * Represents the {@linkcode CameraOutput} for preview.
 *
 * The {@linkcode CameraPreviewOutput} needs to be connected
 * to the {@linkcode CameraSession} as an output, as well
 * as to a {@linkcode PreviewView} as a target.
 *
 * @example
 * Creating a `CameraPreviewOutput` via the Hooks API:
 * ```ts
 * const previewOutput = usePreviewOutput()
 * ```
 *
 * @example
 * Creating a `CameraPreviewOutput` via the Imperative API:
 * ```ts
 * const previewOutput = VisionCamera.createPreviewOutput()
 * ```
 */
export interface CameraPreviewOutput extends CameraOutput {
  /**
   * Freeze the current preview frame. Other outputs keep receiving frames.
   * Call before starting the session to delay preview until you call {@linkcode resume}.
   */
  pause(): Promise<void>
  /**
   * Resume streaming frames to the preview.
   */
  resume(): Promise<void>
}
