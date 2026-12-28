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

## Autonomous development and error recovery

- Continue working autonomously until the requested functionality is fully implemented. Do not stop at planning, partial implementation, helper functions or documentation.
- When encountering an error, investigate its root cause, implement a fix and retry. When an approach fails, investigate alternative implementations.
- Resolve build errors, dependency conflicts, compilation failures and failing tests independently wherever possible.
- If one feature is blocked, continue implementing all independent features rather than stopping the entire task.
- Do not treat unavailable physical Android devices as a reason to stop development. Use automated tests and emulators wherever available.
- Make reasonable technical decisions independently, prioritising security, stability, performance and maintainability. Do not repeatedly ask for permission to make ordinary implementation decisions.
- Continue iterating until the implementation and automated build succeed or a genuine external blocker prevents further progress.
- Never bypass security protections, disable meaningful tests or conceal errors merely to achieve a successful build.
- Only request user intervention when genuinely necessary, such as missing credentials, required permissions or an unavoidable external dependency.
- Clearly document unresolved limitations and continue with all remaining achievable work.
- After every completed feature, test, update documentation, commit, push to GitHub and verify GitHub Actions.

## Usage and resource efficiency

- Treat the user's Codex usage allowance as a limited resource. Prioritise implementation over excessive analysis, planning and testing.
- Inspect only relevant source files instead of repeatedly analysing the entire repository. Reuse existing project knowledge and documentation.
- Avoid unnecessary tool calls, repeated commands and verbose progress reports. Prefer straightforward, maintainable solutions over overengineering.

## Proportional testing

- Test only functionality directly affected by the current changes and relevant dependencies.
- For minor visual changes, perform a compilation check and targeted validation. For ordinary features, run relevant targeted tests and one final build.
- For security, authentication, cookies and critical browser lifecycle changes, perform appropriate additional testing.
- Do not repeatedly run unchanged tests that have already passed or create excessive tests for trivial functionality. Avoid running the entire test suite after every minor modification.
- Reuse GitHub Actions results instead of unnecessarily duplicating identical local checks. Reserve comprehensive regression testing for major releases or substantial architectural changes.
- Never skip essential security or correctness checks merely to save usage.

## GitHub workflow

- After completing each feature, update relevant documentation and the changelog; commit and push tested changes to GitHub; verify the automated build succeeds; and produce an updated APK where appropriate.
- Avoid unnecessary commits, builds and repeated verification cycles.
