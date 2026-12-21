# VirtualApp engine integration audit

## Decision

Do not wire the candidate engine into the NEXORA application module yet. The candidate is a complete legacy Android application plus a native virtualization library, not a small Android library that can safely be added as one dependency.

This audit is intentionally on the `virtual-environment-spike` branch. The `main` branch, application ID, namespace, launcher activity, and signing configuration remain untouched.

## Verified candidate structure

Candidate: `ISEKHON/VirtualApp`, default branch `main`.

- Root Gradle build uses Android Gradle Plugin 7.4.2.
- Gradle wrapper is 7.5.
- The candidate's `:lib` module is an Android library with an NDK build.
- The library pins NDK 21.4.7075529 and compiles native C/C++ sources through `lib/src/main/jni/Android.mk`.
- The candidate app depends on `:lib` and uses legacy Android Support libraries.
- The library uses hidden-API/reflection and ART-hooking dependencies (including free_reflection, Epic and hiddenapibypass).
- The candidate README itself labels the project highly unstable and not recommended for production.

## NEXORA compatibility gap

Current NEXORA app configuration:

- Android Gradle Plugin 8.7.3 (project configuration).
- Kotlin 2.0.21.
- compileSdk 35, minSdk 23, targetSdk 35.
- Java 17 and Jetpack Compose.
- Existing application ID and namespace: `com.nexora.launcher`.

The candidate's AGP 7.4.2 / Gradle 7.5 / Android Support / NDK build assumptions cannot be safely merged by simply adding `implementation(project(":lib"))`. A separate Gradle build or a deliberate migration/compatibility layer is required. The native engine also needs a complete ABI build and runtime validation; a successful Kotlin/Compose compile alone would not prove virtualization works.

## Required next engineering steps

1. Import the candidate's `:lib` source and its required native source tree as a separately licensed, isolated module, preserving Apache-2.0 notices and upstream attribution.
2. Resolve Gradle/AGP/NDK compatibility in an isolated CI branch without changing the NEXORA application identity.
3. Add a minimal engine bootstrap only after the module compiles for the target ABI.
4. Implement APK selection/import, virtual package installation, and virtual launch through the engine's real APIs.
5. Verify on a physical Android 13 ARM device: install a harmless test APK into the virtual space, launch it, confirm its data is separate, restart NEXORA, and confirm the virtual installation persists.
6. Test failure paths and clearly expose unsupported apps rather than showing false success.

## Acceptance criteria

The feature is not considered implemented until an APK installed only in the virtual environment can be launched there, does not appear as an ordinary host-installed app, and retains its virtual app data after a host-app restart. A CI build is necessary but not sufficient; physical-device testing is required.

## Current status

Audit only. No virtualization engine has been integrated, no virtual APK has been installed or launched, and no device compatibility claim is made.
