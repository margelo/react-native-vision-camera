import { useSyncExternalStore } from 'react'
import {
  getCachedDeviceFactory,
  getCameraDeviceFactory,
} from '../../devices/CameraDeviceDiscovery'
import type { CameraDeviceFactory } from '../../specs/inputs/CameraDeviceFactory.nitro'

function subscribe(onStoreChange: () => void): () => void {
  let subscribed = true
  const notify = () => {
    if (subscribed) onStoreChange()
  }
  getCameraDeviceFactory().then(notify, notify)
  return () => {
    subscribed = false
  }
}

export function useCameraDeviceFactory(): CameraDeviceFactory | undefined {
  return useSyncExternalStore(subscribe, getCachedDeviceFactory)
}
