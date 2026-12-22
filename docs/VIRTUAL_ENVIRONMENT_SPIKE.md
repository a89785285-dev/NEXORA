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
- The current CI run built the unchanged NEXORA debug APK successfully.
- The current CI run also built the upstream VirtualApp baseline APKs successfully as a separate project; this is **not** an integrated NEXORA build.
- No virtual app has been run on a device.
- The existing launcher and application ID remain unchanged.

## CI follow-up (2026-12-21)

The first audit workflow run stopped during Android SDK setup because `android-actions/setup-android@v3` requested the unavailable `tools` SDK package. The workflow was corrected to install explicit SDK/NDK packages using the runner's command-line tools.

The corrected workflow run **50755216301** completed successfully:
- `Verify unchanged NEXORA host`: success; debug APK artifact uploaded.
- `Verify upstream VirtualApp baseline separately`: success; upstream APK artifacts uploaded.

Artifacts are available from the GitHub Actions run until 2027-03-21:
https://github.com/a89785285-dev/NEXORA/actions/runs/50755216301

This confirms both source trees can build independently in CI. It does not confirm that VirtualApp has been ported into NEXORA, nor that it works on the Infinix Hot 60i / Android 13.

## Next engineering stage

Create an isolated integration build that imports only the upstream engine library and its required native/dependency components. Resolve manifest, Gradle, AndroidX, SDK and NDK conflicts without replacing NEXORA's launcher or changing its application ID. The integration is accepted only after the combined NEXORA APK builds and a real virtual APK install/launch test can be performed.


## Integration compile passed (2026-12-21)

Workflow run **50761180711** completed with all three jobs successful:
- unchanged NEXORA host build;
- upstream VirtualApp baseline build;
- experimental combined NEXORA + staged `:virtualapp-lib` compile.

The integration job compiled the staged engine module with AIDL enabled and the upstream native ndkBuild configuration. The staging copy exists only in the CI runner; the engine source has **not** yet been committed into the NEXORA repository. This is a compile-compatibility milestone, not runtime initialization or APK execution proof.

## Runtime bootstrap audit

The upstream host application's bootstrap was inspected before adding runtime code:

- Its `Application.attachBaseContext()` sets VirtualApp settings and calls `VirtualCore.get().startup(base)`.
- Its `Application.onCreate()` then calls `VirtualCore.get().initialize(...)`.
- `VirtualCore.startup()` performs hidden-API setup, detects the process type, installs framework hooks, and depends on the engine's process/service infrastructure.
- The upstream library manifest declares a large set of engine services, stub activities, receivers, and content providers in separate processes. These declarations are not optional decoration: they are part of the runtime host architecture.
- The upstream initializer also wires optional app-specific listeners and delegates. NEXORA must not blindly copy those app-specific components or their package visibility exceptions.

### Safe next implementation

Before enabling startup in NEXORA, the port must include and verify:
1. the complete licensed engine source and required native/JNI dependencies, not just Java API classes;
2. the engine library manifest and its required string/resource definitions, with all authorities correctly namespaced to `com.nexora.launcher`;
3. a NEXORA-owned `Application` bootstrap that reports startup failure rather than swallowing it;
4. only the minimal required `VirtualInitializer` behavior for NEXORA, with no upstream social-app visibility exceptions or Xposed-specific app behavior;
5. CI checks for manifest merge, native ABI packaging, and startup code compilation.

Do not call `VirtualCore.startup()` from the activity or claim the runtime is ready based only on the current successful compile. Runtime startup must be tested on-device because native hooks and process stubs can fail after a clean CI build.


## Guarded runtime bootstrap added (2026-12-22)

NEXORA now declares `NexoraApplication` in its manifest. The application uses reflection to:
- load `VirtualCore` only when the engine library is packaged;
- call `VirtualCore.startup()` from `attachBaseContext()`;
- call `VirtualCore.initialize()` with a NEXORA-owned minimal initializer;
- persist startup/initialization errors and log them instead of silently claiming success.

The CI integration job stages the complete upstream `lib` directory, including its Java, AIDL, resources, JNI, and native build files, then generates the minimal initializer inside that staged module. It packages a separate `nexora-engine-integration-debug` artifact. The workflow uploads this APK as `nexora-engine-integration-debug` after the combined build succeeds. The regular launcher build remains buildable without the staged engine; in that build, the engine is explicitly unavailable and the existing launcher remains usable.

**Not yet proven:** successful runtime startup on a physical device, server-process health, virtual APK installation, or launching an installed virtual app. A green CI build only proves packaging and compilation. The first runtime validation must check the persisted `nexora_virtual_engine` preferences and Android log tag `NEXORA-Engine` on-device, then exercise an APK install and launch before any UI is presented as functional.
