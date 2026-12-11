## Test setup

Record the release version, pipeline, APK SHA-256, WearTAK version, watch model,
Wear OS version, sensor model, and test date. Test the production-signed plugin
with production WearTAK. Install updates without clearing existing data.

## Core acceptance checklist

- [ ] Plugin installs and WearTAK discovers and binds it.
- [ ] Bluetooth permission can be granted on the watch.
- [ ] An OBA+ sensor appears during scanning and can be selected.
- [ ] Connection and disconnection states are reported accurately.
- [ ] Unavailable sensor or denied permission is reported without a crash.

Record unavailable hardware as blocked. Event-file transfer and sensor parsing
are not implemented; do not mark them as tested.

## Results

Overall: PASS / FAIL / BLOCKED

Record failures with steps, expected and actual behavior, and sanitized logs.
