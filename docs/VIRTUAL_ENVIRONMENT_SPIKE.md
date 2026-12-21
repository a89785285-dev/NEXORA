# NEXORA Virtual Environment — Engineering Spike

## Goal
Evaluate and integrate a real, no-root Android app virtualization runtime while preserving the existing NEXORA launcher and application ID.

## Non-goals
- This is not a replacement Android operating system or a bootable guest OS.
- Do not list host-installed apps as virtual apps.
- Do not show placeholder system apps, fake installation progress, or simulated settings.
- Do not claim compatibility with apps or Android versions until tested.

## Runtime candidate
VirtualApp fork: https://github.com/ISEKHON/VirtualApp

The candidate is a source-level runtime, not a drop-in Gradle dependency. Its repository contains multiple Android modules and native code. Its own documentation describes it as unstable and lists compatibility limitations. Integration must therefore be treated as experimental.

## Required integration stages

1. **Build isolation**
   - Keep this work on the `virtual-environment-spike` branch.
   - Preserve `applicationId = com.nexora.launcher`.
   - Keep the current launcher usable and do not replace its entry point.
   - Confirm the runtime's Gradle, Android Gradle Plugin, JDK, NDK and ABI requirements before importing source.

2. **Runtime boot**
   - Initialize the runtime once from the host application.
   - Fail visibly and safely if initialization is unsupported.
   - Do not report the environment as ready until runtime initialization succeeds.

3. **Private app storage**
   - Verify that imported APKs and their app data are stored in the runtime's private directory.
   - Verify that removing a virtual app does not remove the host installation.
   - Verify persistence after process death and device restart.

4. **APK installation and launch**
   - Import an APK selected by the user.
   - Validate package metadata and installation result.
   - List only apps registered in the virtual runtime.
   - Launch a virtual app through the runtime, not the host package manager.

5. **Virtual system shell**
   - Add only system utilities that have real implementations and use the virtual runtime's APIs.
   - Clearly mark unsupported Android system services.
   - Do not imply that virtual Wi-Fi, cellular, Bluetooth, Google Play services, notifications, or hardware isolation exist unless implemented and verified.

6. **Device verification**
   - Build in CI, then test on the user's Infinix Hot 60i / Android 13.
   - Test APK import, launch, data isolation, persistence, uninstall and failure recovery.
   - Record each tested app and outcome. CI success alone is not proof of device compatibility.

## Acceptance criteria
The spike is not considered complete until at least one independently selected test APK can be imported, launched inside the runtime, retain its private data after restart, and remain absent from the host launcher unless separately installed on the host.

## License
Review and preserve the upstream VirtualApp Apache-2.0 license and required notices before copying or modifying its source.


## Verified compatibility audit (2026-12-21)

The upstream candidate was inspected at `ISEKHON/VirtualApp` (default branch `main`). The current source is not safe to add as a normal dependency.

### Concrete build conflicts

| Area | NEXORA | VirtualApp candidate |
|---|---|---|
| Android Gradle Plugin | 8.7.3 | 7.4.2 |
| Build scripts | Kotlin DSL | Groovy |
| AndroidX | Enabled | Explicitly disabled |
| Compile SDK | 35 | app 34; engine module 30 |
| Java | 17 | Java 8 |
| Native toolchain | No NDK currently configured | NDK 21.4.7075529 + ndkBuild |
| App structure | Existing Compose launcher | Separate legacy host app plus `:lib` engine |

The candidate app module has its own application ID (`io.va.exposed64`) and is a complete host application. It must **not** be included as an application module in NEXORA. Only its engine library and the required runtime components could be considered, after a compatibility port.

### Runtime and device risk

- Upstream README explicitly labels the project highly unstable and not production-ready.
- The candidate documents Android 5–14 support and a tested Android 14 device, but this is not evidence that it works on NEXORA's target phone.
- The native engine uses ndkBuild and ARM-specific hooking. ABI availability and native-library loading must be checked on the actual device.
- Upstream lists SELinux denials and scoped-storage limitations. Some applications may fail due to signatures, services, Google components, notifications, or Android framework differences.
- The NEXORA project currently has no runtime integration, no APK import path, and no virtual-app registry. The current launcher code must not be treated as a virtualization layer.

### Engineering decision

Do not copy the upstream `:app` module, change NEXORA's application ID, downgrade the root Android toolchain, or add an unverified Maven coordinate. The safe next engineering task is an isolated compatibility port of the upstream `:lib` engine (including its JNI/native build and license notices), followed by a clean CI build. Only after that build succeeds should runtime boot and a minimal APK install/launch test be implemented.

### Current verified state

- Repository and upstream build files inspected.
- No upstream engine source has been copied into NEXORA.
- No runtime API is called by the app.
- No APK has been built from this spike and no virtual app has been run on a device.
- The existing launcher and application ID remain unchanged.


## CI follow-up (2026-12-21)

The first audit workflow run started, but both jobs stopped during Android SDK setup before any Gradle build was attempted. The log shows `android-actions/setup-android@v3` invoked `sdkmanager tools`, and the current SDK repository no longer provides a package named `tools`.

The workflow was corrected to use the runner's installed command-line tools directly and request explicit SDK/NDK packages. This is a CI setup correction only; it is not evidence that either project now builds. The corrected commit is `dca954ed713d353bb14463bd5f86b9aa45ab701e`. A fresh run has not yet been observed, so the corrected workflow remains unverified.
