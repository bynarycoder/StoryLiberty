# Camera consent and data handling

StoryLiberty is a prototype interactive story, not a medical device. A facial
expression estimate is not a reliable way to determine a person's feelings.
The person in front of the camera should agree before starting. Sensing is off
until the reader chooses Start sensing and confirms the disclosure. Stop camera
ends the session; reading continues without sensing. Sensing is also stopped
when the reader leaves the screen or the app is paused.

The Android app asks SmartSpectra for expression estimates plus the breathing
and cardio metric bundles (including pulse and HRV). It uses recent expression estimates to offer optional fictional side
passages. Expression samples older than 10 seconds are treated as unavailable.
The reader chooses whether to enter a passage and controls all story choices.
Pulse and breathing can be unavailable; the app does not substitute values.

The app does not intentionally record or store camera frames or a history of
measurements. During a session, the latest values and the chosen passage are held
in app memory; stop clears the sensor state. Android DataStore saves preferences
and the SmartSpectra API key entered in settings, unencrypted by this app; use
Settings to replace or clear the key, or Android app storage controls to remove
all local settings. A publicly distributed APK must not contain a real key.

SmartSpectra SDK diagnostic telemetry is disabled in the app configuration.
This does not disable network requests needed for authentication, model delivery,
entitlement or usage accounting. Data received and retained by Presage is subject
to its own policies and cannot be deleted by this app. Review the SDK's current
telemetry and privacy documentation and Presage's privacy policy for details:
https://github.com/Presage-Security/SmartSpectra/blob/main/docs/telemetry-and-privacy.md

No external AI service is used for the story or sensing. The code and this
explanation require device and privacy testing before a competition submission;
SDK behaviour may vary by version and account configuration.
