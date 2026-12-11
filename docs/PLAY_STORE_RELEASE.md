# PoMo Play Store Release Checklist

## Release identity and signing

- Confirm `com.marzuque.pomo` is available and is the permanent package name
  you want before creating the Play Console app.
- Create an upload keystore and enroll in Play App Signing. Keep the upload
  keystore and passwords backed up securely; never commit them.
- Set these environment variables in the secure release environment:
  `POMO_UPLOAD_KEYSTORE`, `POMO_UPLOAD_STORE_PASSWORD`,
  `POMO_UPLOAD_KEY_ALIAS`, and `POMO_UPLOAD_KEY_PASSWORD`.
- Build the signed bundle with `.\gradlew.bat bundleRelease`. The build fails
  explicitly if signing credentials or the keystore file are missing.
- Increment `versionCode` in `app/build.gradle.kts` for every Play upload.

## Privacy and policy

- Replace every bracketed placeholder in `PRIVACY_POLICY_DRAFT.md`, review
  the statements against the final app, and host it at a public, stable URL.
- Add a monitored developer support email and the hosted privacy policy URL to
  the Play listing and Play Console.
- Complete the Data safety form to reflect notification access, local
  transaction/review storage, optional Gemini transmission to Google, and any
  processing by bundled libraries. Recheck Google's current policy guidance
  before submission.
- Verify the notification access disclosure and the separate Gemini consent
  flow on a device. Confirm Gemini and Monitor all apps are off on a fresh
  install.
- Review Google's current Gemini API terms, model availability, and pricing.
  The app requires each user to provide their own API key; do not embed a
  publisher key in a release.

## Store listing and testing

- Prepare the PoMo name, app icon, phone screenshots, category, content
  rating, and contact details. Suggested listing copy to review:

  **Short description (draft):** Track income and spending from alerts or manual entries.

  **Full description (draft):**

  > PoMo is a personal cashflow tracker for recording income, expenses,
  > transfers, and other activity.
  >
  > Add transactions manually or, with Android notification access, let PoMo
  > recognize activity from supported bank and messaging app notifications.
  > Review alerts PoMo cannot confidently classify, then correct or edit
  > transaction details. Browse monthly totals and export CSV or JSON files
  > when you choose.
  >
  > Transactions and review alerts are stored on your device. PoMo does not
  > connect to bank accounts. Notification access is optional and can be
  > revoked in Android settings.
  >
  > Optional Gemini parsing is off by default. If enabled, sanitized
  > notification details may be sent directly to Google for classification;
  > this feature requires your own Google AI Studio API key. Sanitization may
  > not remove every identifying detail.
  >
  > PoMo is a tracking tool, not financial, tax, or investment advice.

- Complete Play Console app-content declarations, including ads, target
  audience, privacy practices, and any other declarations requested for the
  app.
- Test install, notification access/revocation, supported banks and messaging
  apps, manual entry and editing, export/restore, widget updates, and operation
  with Gemini disabled and enabled.
- Test a signed release bundle through an appropriate Play testing track.
  New personal developer accounts may have additional testing requirements;
  check the current Play Console dashboard.
- Recheck Google Play's current target API requirement before upload. This
  project currently targets API 36.

## Official references

- [Create and set up a Google Play app](https://support.google.com/googleplay/android-developer/answer/9859152)
- [Google Play Data safety section](https://support.google.com/googleplay/android-developer/answer/10787469)
- [Android app signing](https://developer.android.com/studio/publish/app-signing)
- [Google Play target API requirements](https://support.google.com/googleplay/android-developer/answer/11926878)
- [Gemini API models](https://ai.google.dev/gemini-api/docs/models)
