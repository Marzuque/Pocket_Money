# PoMo Privacy Policy (Draft)

**Last updated:** December 10, 2026  
**Publisher:** [Replace with your legal name or publisher name]  
**Contact:** [Replace with a monitored support email]  
**Public policy URL:** [Host this policy and add its public URL in Play Console]

This draft describes the current PoMo Android app behavior. Review it for
accuracy, replace every bracketed item, and obtain appropriate legal advice
before publishing. It is not legal advice. The in-app copy is in
`app/src/main/res/raw/privacy_policy.txt`; keep both versions synchronized.

## What PoMo does

PoMo helps you track income, expenses, transfers, and other financial activity.
It does not connect to your bank accounts or operate a user account or
developer-operated server.

## Notification access and information stored on your device

If you grant Android notification access, Android provides PoMo with
notifications posted on your device. PoMo examines the app that posted a
notification, its title and text, and its timestamp to identify financial
activity. Notifications from supported bank and messaging apps are checked
locally. Other apps are ignored unless you enable **Monitor all apps**.

PoMo stores recognized transaction details on your device, including amount,
currency, transaction type, merchant or person when recognized, source app, and
date/time. Financial alerts PoMo cannot recognize may be saved to the local
review queue. PoMo does not store full notification text for recognized
transactions. The review queue stores sanitized title and text; sanitization
redacts some number-like sequences and potential verification codes, but may
not remove names or every identifying detail.

Transaction and review data are stored in the app's private local database.
Automatic Android cloud backup and device transfer are disabled for PoMo.
Transactions can be deleted individually, and review alerts can be dismissed
or cleared. Uninstalling PoMo removes its local app data. CSV and JSON files
that you explicitly export or share are saved or sent using the destination
you choose; remove those copies separately if you no longer want them.

## Optional Gemini AI

Gemini is off by default. You must enable it in settings and confirm the
disclosure before PoMo uses it for notification parsing. If enabled, PoMo sends
the source app and sanitized notification title/body to Google's Gemini API
when local parsing cannot recognize an alert or when you explicitly request AI
parsing. The parser test sends the sample text you enter when you tap its test
button. Sanitization is not guaranteed to remove all personal information.

Gemini requests are sent directly from your device to Google using the Google
AI Studio API key you provide. PoMo does not operate a server that receives or
forwards those requests. Your API key is encrypted on the device using the
Android Keystore and can be removed in AI settings. Google's handling,
retention, and use of API requests are governed by Google's applicable terms
and policies; review those before enabling Gemini.

## Information PoMo does not collect

PoMo has no sign-in, advertising, or developer-operated analytics service in
this version. Without Gemini enabled (or an explicit Gemini parser test),
notification and transaction information stays on your device and is not sent
to PoMo's publisher.

## Permissions and your choices

Notification access is optional and can be revoked in Android settings. You
can turn off Gemini and **Monitor all apps** in PoMo settings, delete saved
transactions or review alerts, and remove your Gemini key. You can also use
PoMo without enabling notification access by entering transactions manually.

## Children's privacy

PoMo is not designed for children under 13 and does not knowingly collect
personal information from children.

## Changes and contact

We may update this policy when the app or its data practices change. The
current version will be available at the public policy URL above. For privacy
questions or requests, contact [Replace with a monitored support email].
