# OmniBlast

## Purpose and Capabilities

WearTAK plugin scaffold for a Bluetooth sensor.

## Status

Scan for OBA+ sensors on the watch and connect after granting Bluetooth
permission. The connection checks an observed BLE characteristic. Event-file
transfer and sensor parsing remain unimplemented; hardware compatibility is
unverified.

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

Debug builds use the host-owned
`com.weartak.wearos.dev.permission.BIND_PLUGIN` service permission without
declaring either the Dev or production binding permission. The Dev plugin signer
must match the Dev host signer. Release builds retain the production
`com.weartak.plugin.permission.BIND_PLUGIN` signature protection unchanged.

Copied from the WearTAK plugin app template, including its debug and release SDK
AARs. Template demo actions are not exposed by the plugin. SDK attribution and
redistribution details are documented in
[THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## License

See [LICENSE](LICENSE). SDK artifacts retain their own license terms.
