# Implementation Plan - Enabling Default SMS App Status

This plan focuses on adding the four mandatory Android components required for an app to qualify as a "Default SMS Replacement." Without these specific intent-filters and permissions in the manifest, the Android system will refuse to grant the `ROLE_SMS`.

## 🔴 Mandatory Components Missing

To satisfy the Android Telephony requirements, we must add the following:

### 1. SMS Deliver Receiver
- **Purpose**: Receives new SMS messages when Zeeky is the default app.
- **Action**: `android.provider.Telephony.SMS_DELIVER`
- **Permission**: `android.permission.BROADCAST_SMS`

### 2. WAP Push Deliver Receiver
- **Purpose**: Receives MMS notifications and data.
- **Action**: `android.provider.Telephony.WAP_PUSH_DELIVER`
- **Data Type**: `application/vnd.wap.mms-message`
- **Permission**: `android.permission.BROADCAST_WAP_PUSH`

### 3. Headless SMS Send Service
- **Purpose**: Allows the system (e.g., the Phone app) to send quick-reply SMS via Zeeky.
- **Action**: `android.intent.action.RESPOND_VIA_MESSAGE`
- **Permission**: `android.permission.SEND_RESPOND_VIA_MESSAGE`

### 4. SENDTO Intent Filters
- **Status**: Mostly implemented, but needs verification for all schemes (`sms`, `smsto`, `mms`, `mmsto`).

## User Review Required

> [!IMPORTANT]
> **Headless Components**: These components are called by the system in the background. I will implement them as "Passthroughs" that update our local message database and trigger notifications, ensuring Zeeky stays in sync with all incoming traffic.
>
> **Security**: These receivers use specific Android permissions to ensure that only the system can trigger them, keeping your messaging secure.

## Proposed Changes

### Logic & System Handlers

#### [NEW] [SmsDeliverReceiver.kt](file:///C:/Users/Ve7gasKnights/AndroidStudioProjects/zeekymessenger/app/src/main/java/com/example/zeekymessenger/scheduler/SmsDeliverReceiver.kt)
- Real implementation of the `SMS_DELIVER` handler.

#### [NEW] [WapPushDeliverReceiver.kt](file:///C:/Users/Ve7gasKnights/AndroidStudioProjects/zeekymessenger/app/src/main/java/com/example/zeekymessenger/scheduler/WapPushDeliverReceiver.kt)
- Basic handler for MMS data signals.

#### [NEW] [HeadlessSmsSendService.kt](file:///C:/Users/Ve7gasKnights/AndroidStudioProjects/zeekymessenger/app/src/main/java/com/example/zeekymessenger/scheduler/HeadlessSmsSendService.kt)
- Required service for the "Respond via Message" feature.

### Manifest Configuration

#### [MODIFY] [AndroidManifest.xml](file:///C:/Users/Ve7gasKnights/AndroidStudioProjects/zeekymessenger/app/src/main/AndroidManifest.xml)
- Declaring the new components with their respective intent-filters and required permissions.

## Verification Plan

### Automated Tests
- `gradle_build(":app:assembleDebug")` to ensure the new classes are correctly integrated.
- `analyze_file` to verify the manifest against Android's strict Telephony rules.

### Manual Verification
- Open Zeeky Messenger on the Revvo 8 Pro.
- Tap "Start Messaging" on the onboarding screen.
- **SUCCESS**: The system dialog "Set Zeeky Messenger as default SMS app?" should now appear and allow you to select "Set as default."
