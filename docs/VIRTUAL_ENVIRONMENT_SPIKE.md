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
