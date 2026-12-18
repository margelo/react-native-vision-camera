const locationPermissions =
  '**/visioncamera.location-permissions.android.harness.ts'

const config = {
  preset: 'react-native-harness',
  testMatch:
    process.env.HARNESS_ANDROID_DENY_LOCATION === 'true'
      ? [locationPermissions]
      : [
          '<rootDir>/__tests__/**/*.harness.{js,jsx,ts,tsx}',
          `!${locationPermissions}`,
        ],
}

export default config
