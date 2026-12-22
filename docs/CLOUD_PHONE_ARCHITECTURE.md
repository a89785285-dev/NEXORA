# NEXORA Cloud Phone — Architecture Decision

## Decision

NEXORA is moving from an on-device app-virtualization experiment toward a cloud-hosted Android device service. The Android app becomes a secure remote client/controller. Android itself runs in an isolated server-side virtual device. The goal is a real Android session, not a launcher-only imitation.

This is an architecture target, not a claim that a cloud device or backend is already deployed.

## First technical candidate: AOSP Cuttlefish

Use AOSP Cuttlefish as the first single-device proof-of-concept candidate. Google's documented flow launches a complete Android virtual device on a Linux host with KVM available. Its default launch configuration enables a WebRTC viewer on host port 8443, which provides a credible starting point for remote display and input. This still needs secure signaling, authentication, public-network deployment, and validation before it can serve NEXORA users.

Official references:
- https://source.android.com/docs/devices/cuttlefish/get-started
- https://source.android.com/docs/devices/cuttlefish/ref-webrtc

The host must expose working KVM; cloud providers may require provider-specific nested-virtualization configuration. A normal shared web-hosting plan is not sufficient. Do not provision a paid server until its virtualization support, resource limits, network rules, and total cost have been verified.

## What changes

- The phone UI and Android runtime are hosted remotely, not emulated by Compose screens.
- NEXORA connects to an authenticated session and displays a live video stream.
- Touch, keyboard, navigation and permitted device controls are sent to that session.
- APK import is uploaded to the user's private session and installed by the guest Android package manager.
- Guest app data and virtual-device storage persist in a per-user disk volume.
- Host-installed applications on the user's physical phone are never enumerated as guest apps.

## Service components

1. **NEXORA Android client**
   - Sign-in and secure session token storage.
   - Create/resume/stop cloud-device session.
   - WebRTC screen and audio transport where supported.
   - Touch, keyboard and navigation input forwarding.
   - APK upload with size/type validation and visible install result.
   - Connection state, reconnect and explicit error reporting.

2. **Control-plane API**
   - User authentication and authorization.
   - Device/session lifecycle and ownership checks.
   - Short-lived session credentials; never embed server secrets in the APK.
   - Per-user quotas, rate limits and audit events.
   - Signed upload URLs and expiring stream credentials.

3. **Android worker host**
   - One isolated Android VM/device per allocated session (subject to capacity).
   - Persistent encrypted user volume mounted only to the assigned device.
   - Snapshot/restore and clean shutdown.
   - Resource limits and isolation between users.
   - No access to another user's disk or session.

4. **Streaming gateway**
   - WebRTC signaling and ICE configuration.
   - Authenticated media and input channels.
   - TURN relay fallback where direct connectivity is unavailable.
   - No unauthenticated public ADB endpoint.

5. **Operations**
   - Health checks, logs, metrics and capacity alarms.
   - Backups and tested restore.
   - Image patching and security updates.
   - Abuse prevention and data deletion controls.

## Staged implementation

### Stage 0 — host feasibility
- Identify a host that explicitly supports KVM or the required nested virtualization.
- Verify CPU architecture, RAM, disk, bandwidth, inbound networking and monthly cost.
- Confirm the selected Cuttlefish image boots on that host.
- Do not build UI claims before the backend can actually create and boot a device.

### Stage 1 — one-device proof of concept
- Provision one isolated Android guest on a qualified host.
- Boot it and verify Android framework and package manager.
- Connect a test browser/client to the real screen stream.
- Send touch input and verify it reaches the guest.
- Reboot the guest and verify persistent disk behavior.

### Stage 2 — NEXORA client connection
- Implement API authentication and session lifecycle.
- Integrate WebRTC viewing and input.
- Show genuine connecting/ready/error states from backend responses.
- Keep existing NEXORA launcher entry and application ID unchanged.

### Stage 3 — real app installation
- Upload a user-selected APK to a private, temporary upload location.
- Validate package metadata and scan according to the deployment's security policy.
- Install inside the guest Android package manager.
- Launch the installed package in the guest and verify app data persists.
- List only packages installed in that guest.

### Stage 4 — multi-user hardening
- Per-user isolation, quotas, scheduling and capacity management.
- Expiring credentials, encrypted storage, backup/restore and deletion.
- Reconnect, guest recovery, monitoring and abuse controls.
- Compatibility testing across guest images and apps.

## Non-negotiable constraints

- Preserve NEXORA application ID `com.nexora.launcher`, existing signing identity, and the `main` branch.
- Work only on `cloud-phone-foundation` until explicitly reviewed.
- No fake device, fake app list, fake install progress, or simulated cloud connection.
- Never expose ADB, hypervisor management, storage credentials, or long-lived service secrets to the client.
- Do not claim Android compatibility, background persistence, Play services, notifications, audio, camera, GPS, Bluetooth or hardware passthrough until individually implemented and tested.
- A cloud phone requires a continuously available server and network access. It cannot be delivered as an APK-only feature.
- The previous VirtualApp experiment is not the cloud backend. It may be retained as a separate local experiment, but must not be described as equivalent to Redfinger.

## Current status

- Architecture branch created from the latest NEXORA virtualization experiment.
- AOSP Cuttlefish selected as the first technical candidate, subject to host feasibility.
- No cloud host/provider has been selected or provisioned.
- No Android guest has booted in the cloud.
- No stream, API, APK upload, or cloud session is implemented yet.
- The existing VirtualApp integration workflow remains a separate experiment and is not evidence of a cloud phone.
