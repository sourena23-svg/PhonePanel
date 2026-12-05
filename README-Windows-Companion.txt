PhonePanel Windows Companion — starter milestone

This is the first Windows-side foundation, not the finished companion.

What this starter does:
- Builds as a self-contained Windows x64 executable through GitHub Actions.
- Starts an HTTP listener on 127.0.0.1:8765 (this computer only; not reachable from the phone yet).
- Exposes GET /api/health.
- Attempts to read CPU/GPU/memory/motherboard sensor values through LibreHardwareMonitor.
- Reports only values actually exposed by the hardware and drivers.

Important limitations in this milestone:
- The server is deliberately restricted to this PC (127.0.0.1) for the first safe test.
- No phone pairing or authentication yet.
- No shutdown/restart/lock/media/volume commands.
- The next milestone will add authenticated LAN access and pairing before the phone can connect.

How to add:
1. Extract this ZIP into the root of your existing PhonePanel repository.
   It adds the PhonePanel.Windows folder and one workflow under .github/workflows.
   It does not replace the Android app files.
2. Open GitHub Desktop, review the added files, commit and push.
3. On GitHub, open Actions and run "Build Windows Companion" (or let the push trigger it).
4. Download the "PhonePanel-Windows-Companion" artifact from the completed workflow.

First run:
- Extract the artifact ZIP.
- Run PhonePanel.Windows.exe.
- Keep the console window open.
- On the same PC, open http://127.0.0.1:8765/api/health in a browser.
  A JSON response with status "online" confirms the local server is running.
- The phone cannot connect in this milestone; that is intentional.

If the build fails, send me the Actions error log before changing anything.
