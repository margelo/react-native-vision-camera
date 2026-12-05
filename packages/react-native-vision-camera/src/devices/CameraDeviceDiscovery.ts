import { Platform } from 'react-native'
import type { CameraDevice } from '../specs/inputs/CameraDevice.nitro'
import type { CameraDeviceFactory } from '../specs/inputs/CameraDeviceFactory.nitro'
import { VisionCamera } from '../VisionCamera'

type DeviceChangeListener = (devices: CameraDevice[]) => void

let factoryPromise: Promise<CameraDeviceFactory> | undefined
let deviceFactory: CameraDeviceFactory | undefined
let cameraDevices: CameraDevice[] = []
const subscriptions = new Set<{ listener: DeviceChangeListener }>()

function setCameraDevices(devices: CameraDevice[]): void {
  cameraDevices = devices
  for (const { listener } of subscriptions) {
    listener(devices)
  }
}

export function getCameraDeviceFactory(): Promise<CameraDeviceFactory> {
  if (factoryPromise == null) {
    factoryPromise = VisionCamera.createDeviceFactory()
    factoryPromise
      .then((factory) => {
        deviceFactory = factory
        const initialDevices = factory.cameraDevices
        factory.addOnCameraDevicesChangedListener(setCameraDevices)
        setCameraDevices(initialDevices)
      })
      .catch((error) => console.error('Failed to load Camera Devices!', error))
  }
  return factoryPromise
}

export function getCachedDeviceFactory(): CameraDeviceFactory | undefined {
  return deviceFactory
}

export function getCameraDevicesSnapshot(): CameraDevice[] {
  void getCameraDeviceFactory()
  return cameraDevices
}

export function subscribeToCameraDevices(
  listener: DeviceChangeListener,
): () => void {
  const subscription = { listener }
  subscriptions.add(subscription)
  void getCameraDeviceFactory()
  return () => {
    subscriptions.delete(subscription)
  }
}

// CameraX caches camera characteristics on startup. Android omits RAW calibration
// data from those characteristics until the app has camera permission.
if (
  Platform.OS !== 'android' ||
  VisionCamera.cameraPermissionStatus === 'authorized'
) {
  void getCameraDeviceFactory()
}
