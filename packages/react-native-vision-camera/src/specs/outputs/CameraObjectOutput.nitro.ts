import type { useObjectOutput } from '../../hooks/useObjectOutput'
import type {
  ScannedCode,
  ScannedFace,
  ScannedObject,
  ScannedObjectType,
} from '../instances/ScannedObject.nitro'
import type { CameraOutput } from './CameraOutput.nitro'

/**
 * Options for the {@linkcode CameraObjectOutput}.
 * @see {@linkcode ObjectOutputOptions}
 * @see {@linkcode useObjectOutput | useObjectOutput(...)}
 */
export interface ObjectOutputOptions {
  /**
   * The array of {@linkcode ScannedObjectType}s to
   * detect. On Android, only `face` is supported, depending on the camera.
   */
  enabledObjectTypes: ScannedObjectType[]
}

/**
 * The {@linkcode CameraObjectOutput} allows scanning various
 * objects ({@linkcode ScannedObject}), faces ({@linkcode ScannedFace}),
 * or machine-readable codes ({@linkcode ScannedCode}) in the Camera, using
 * a platform-native detection algorithm. On Android it reads face metadata
 * from a single-camera session with another output, such as a preview.
 * Its `currentResolution` is undefined because it has no pixel stream.
 *
 * @see {@linkcode ObjectOutputOptions}
 * @see {@linkcode useObjectOutput | useObjectOutput(...)}
 * @example
 * Creating a `CameraObjectOutput` via the Hooks API:
 * ```ts
 * const objectOutput = useObjectOutput({
 *   types: ['face'],
 *   onObjectsScanned(objects) {
 *     console.log(`Scanned ${objects.length} objects!`)
 *   }
 * })
 * ```
 *
 * @example
 * Creating a `CameraObjectOutput` via the Imperative API:
 * ```ts
 * const objectOutput = VisionCamera.createObjectOutput({
 *   enabledObjectTypes: ['face'],
 * })
 * ```
 */
export interface CameraObjectOutput extends CameraOutput {
  /**
   * Sets the {@linkcode onObjectsScanned} callback.
   */
  setOnObjectsScannedCallback(
    onObjectsScanned: ((objects: ScannedObject[]) => void) | undefined,
  ): void
}
