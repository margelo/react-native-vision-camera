import { describe, expect, it } from 'react-native-harness'
import { createLocationManager } from 'react-native-vision-camera-location'
import { withTimeout } from './test-utils'

describe('LocationManager - Android permissions', () => {
  it('resolves false when Android denies fine and then coarse location', async () => {
    const manager = createLocationManager({
      accuracy: 'balanced',
      distanceFilter: 10,
      updateInterval: 10_000,
    })
    expect(manager.locationPermissionStatus).toBe('not-determined')

    const granted = await withTimeout(
      manager.requestLocationPermission(),
      10_000,
      'Waiting for the coarse location permission result after fine was denied',
    )
    expect(granted).toBe(false)
    // Both requests must finish before the combined status becomes denied.
    expect(manager.locationPermissionStatus).toBe('denied')
  })
})
