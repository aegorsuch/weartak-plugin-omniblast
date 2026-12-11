# TAK.gov pipeline

TAK.gov `weartak-plugins/weartak-plugin-omniblast` is canonical. Merge requests
run unit tests and a debug build. Protected `main` pushes additionally build and
verify a production-signed APK, then publish the verified APK to the rolling
GitHub release. Version tags retain a signed artifact in GitLab. CI versions use
`5.9.0-p<IID>+<SHA8>` and version code `5900000 + IID`.

The publisher and release-testing automation are adapted from the GPL-3.0
[WearTAK Sextant plugin](https://github.com/aegorsuch/weartak-plugin-sextant).
They verify the APK checksum and GitHub upload, serialize
publishers, reject stale pipelines, and only remove older publisher-owned assets.
The source commit in the release body is authoritative; the fixed GitHub tag is
an anchor, not a moving source reference.

## Administrator setup

1. Keep `main` protected and enable CI only after this configuration is merged.
2. Confirm inherited protected signing variables `WEARTAK_RELEASE_KEYSTORE_B64`,
   `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, and `RELEASE_KEY_PASSWORD`.
3. Create GitHub tag `TAK.gov-Forge-CI-CD-Pipeline-Release` on a commit already
   in the personal mirror. The publisher never creates or moves tags.
4. Configure protected, masked, hidden GitLab variable `OMNIBLAST_GITHUB_TOKEN`
   with Contents read/write scoped only to `aegorsuch/weartak-plugin-omniblast`.
5. Configure a separate protected, masked, hidden `MARKET_CATALOG_DISPATCH_TOKEN`
   scoped to `aegorsuch/weartak-wearos` Actions read/write. It is not shared
   with the release publisher token.
6. Set GitHub repository variable `RELEASE_TESTER` to an assignable tester.
   The release-testing workflow must exist on GitHub's default branch.

The catalog dispatch occurs only after release verification; a dispatch failure
fails the job without undoing the release. Retry the same publication job after
resolving credentials or connectivity. A dispatch acceptance is not proof of
catalog publication.
