# Security Policy

## Verifying Downloads
Always download Vayu from [GitHub Releases](https://github.com/risumisra/vayu/releases) or [vayu.barbarik.dev](https://vayu.barbarik.dev).

Each release includes a `.sha256` sidecar file. Before installing, verify that your APK digest matches:

```bash
sha256sum -c VAYU-full-arm64-v8a-*.apk.sha256
```

## Signing & Build Integrity
- Release APKs are built and signed directly inside GitHub Actions.
- Debug mode is disabled (`debuggable=false`), and APK Signature Scheme v2 and v3 are enforced on every release.
- Official release builds use package ID `com.barbarik.vayu`.

## Reporting Vulnerabilities
If you discover a security or privacy issue, please avoid posting sensitive exploit details publicly right away. Report it privately through the repository's security advisories tab on [GitHub](https://github.com/risumisra/vayu/security/advisories) or reach out via [@vayugramofficial](https://t.me/vayugramofficial).
