# OmniBlast

## Purpose and Capabilities

WearTAK plugin scaffold for a Bluetooth sensor.

## Status

Development scaffold only. Bluetooth discovery, pairing, data parsing, and sensor
integration are not implemented.

The OmniBlast Air operation manual describes event-file retrieval over BLE using
the vendor's Android app, but does not document the BLE service, characteristics,
or transfer protocol needed to implement it.

## Point of Contacts

Not documented.

## Ports Required

No network ports are required by the scaffold.

## Equipment Required

Wear OS watch with a compatible WearTAK host and an OmniBlast sensor.

## Equipment Supported

Sensor and watch compatibility have not been verified.

## Compilation

Requires JDK 17 and Android SDK API 34.

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

## Developer Notes

Copied from the WearTAK plugin app template, including its debug and release SDK
AARs. Template demo actions are not exposed by the plugin. Verify SDK
redistribution rights before publishing binaries.

## License

See [LICENSE](LICENSE). SDK artifacts retain their own license terms.
