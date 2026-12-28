# Tab lifecycle work in progress

The feature branch contains a time-boundary policy and unit tests only. It is not wired into the browser and does not suspend or close tabs. Do not treat the branch APK as implementing automatic tab management.

The integration must preserve the user's existing explicit clear-on-exit choices, and must not clear cookies or website data when a tab expires. The current app has a shared WebView cookie store and no identifiable isolated private-tab mode. Any future private browsing implementation must have real isolation; it must not persist private tabs or cookies through this mechanism.

Before integration, the tab model needs stable identities and persisted last-use timestamps, migration of existing URL-only saved tabs, and a lifecycle-aware scheduler that does not run in the background. Closing an expired tab must handle the selected and final tabs without using the ordinary confirmation flow. Inactive WebViews need a restorable representation and correct cleanup; `WebView.onPause()` alone does not pause JavaScript or guarantee reclamation of page memory. Avoid destroying a tab when state cannot be restored safely, such as unsaved form content or active media. Handle renderer termination, clock changes, activity recreation, process death, and restarts.

Verify cookies and site storage across tab closure and restart, private data isolation, state restoration, media, expiry boundaries, and memory behavior on Android. Unit tests of time calculations alone cannot demonstrate these properties. Samsung device testing remains pending.
