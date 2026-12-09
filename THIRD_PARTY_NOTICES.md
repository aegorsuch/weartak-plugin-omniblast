# Third-party notices

## WearTAK plugin template

Source adapted from the [WearTAK plugin template](https://github.com/aegorsuch/weartak-plugin-template).
Original template source is offered under GPL-3.0-or-later. See LICENSE.

## WearTAK plugin SDK

Bundled SDK files are unchanged from the template:

| File | SHA-256 |
| --- | --- |
| app/libs/weartak-plugin-sdk-debug.aar | 4a02c90b3bee6a0c63337640e8fe609626b8758be4c4d359e4ec8ac2710458d2 |
| app/libs/weartak-plugin-sdk-release.aar | d0dc15f6f7ad7c70003c832c672483d798df76e1968b12911ae76914b4a38b4f |

The repository owner confirmed redistribution permission for these exact SDK
files under compatible terms. No LICENSE or NOTICE files were found inside the
AARs or their classes.jar files. This notice does not relicense the SDK or grant
rights to unrelated vendor material.

SDK source is available at
[revision fc272bd6d55483c5196f008dd6ccbe924ea0aa2f](https://github.com/aegorsuch/weartak-plugin-sdk/tree/fc272bd6d55483c5196f008dd6ccbe924ea0aa2f).
Check out that revision with JDK 17 and an Android SDK configured through
`ANDROID_HOME`, then run:

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest assembleRelease
```

Verification against these bundled AARs found byte-identical `classes.jar`
files in each variant and the same 36 non-directory archive members. The 33
differing members match after CRLF/LF normalization. This establishes source
correspondence, not byte-identical outer AAR archives or original build provenance.
The debug `classes.jar` SHA-256 is
`f70214f06408b045db13d1f7d78bcdd4bfa300eeeb4fd3148e093a937499d264`;
the release `classes.jar` SHA-256 is
`3b3b7d9844a5019d44aad8f805c936b073ea48edcc7b706b32008d3d5cb628ed`.

## Gradle and Android dependencies

Gradle wrapper scripts retain their existing Apache-2.0 notices. Gradle wrapper
components and Android dependencies retain their respective licenses; they are
not relicensed by this repository's GPL declaration.
