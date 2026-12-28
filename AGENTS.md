# Engineering instructions

Prioritize security and stability; maximum responsiveness and speed; efficient RAM, CPU and battery use; a smooth, minimalist native UI; minimal background activity; effective integrated ad blocking; maintainability and upstream compatibility.

Keep `main` stable and use feature branches when necessary. Preserve the upstream Git history, license notices, attribution, and compatibility. Do not expose credentials, private signing keys, passwords, or other secrets.

After each completed feature or optimization:

1. Test the changes appropriately and report the results.
2. Update relevant documentation and the changelog.
3. Commit with a descriptive message and push the tested changes to GitHub.
4. Verify that automated builds succeed.
5. Produce a downloadable APK when appropriate.
6. Report unresolved issues honestly. If authentication, tooling, or another blocker prevents a step, report it rather than claiming completion.

Keep the application ID and release signing identity stable once established. Never commit signing material. Follow `docs/FOUNDATION.md` for the current status and release-signing requirements.
