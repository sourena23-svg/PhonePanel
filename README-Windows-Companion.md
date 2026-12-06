PhonePanel Windows Companion — integrated Windows app project

IMPORTANT: This is a substantial first integrated Windows companion build, but it still requires a real build and hardware/network testing on the user's PC before it can be called release-ready.

Included:
- Windows Forms desktop UI and custom app/tray icon
- requireAdministrator manifest (UAC elevation is mandatory)
- Local LAN HTTP API on port 8765
- Random pairing token saved under ProgramData\PhonePanel\settings.json
- Bearer-token authentication for all API routes except /api/health
- LibreHardwareMonitor sensor reading
- Start-menu/Desktop shortcut listing and allow-listed shortcut launch
- Volume/media hotkeys, workstation lock, optional shutdown/restart
- Shutdown/restart disabled by default and require both app-side opt-in and `confirmed: true` in API request
- GitHub Actions self-contained win-x64 publish workflow

API routes:
GET  /api/health                         (no token; status only)
GET  /api/status                         (Bearer token)
GET  /api/shortcuts                      (Bearer token)
POST /api/launch   {"id":"..."}          (Bearer token; id must come from /api/shortcuts)
POST /api/volume   {"action":"up|down|mute"}
POST /api/media    {"action":"playpause|next|previous"}
POST /api/lock
POST /api/power    {"action":"shutdown|restart","confirmed":true}

Security / testing notes:
- The app requires Administrator.
- The HTTP API uses HTTP on the private LAN, not HTTPS. Use only on a trusted private Wi-Fi network; do not port-forward 8765 or expose it to the internet.
- Keep the pairing token private. It is a bearer secret.
- Windows Firewall may need a Private-network inbound rule for PhonePanel.Companion.exe / TCP 8765. Do not allow Public networks.
- Power commands are disabled by default in the UI.
- The app does not yet auto-create firewall rules, auto-start at Windows login, or provide a QR pairing screen.
- Phone-side API integration is not yet implemented. This project only prepares the Windows endpoint.
- Some sensors may be unavailable depending on BIOS, drivers, GPU and hardware support. Missing sensors are not fabricated.
- LibreHardwareMonitor may require elevated execution for some sensors.

How to install into the existing repository:
1. Make a backup/commit of your current working repository first.
2. Extract this ZIP.
3. Copy the PhonePanel.Windows folder into the repository root, replacing the previous PhonePanel.Windows folder when asked.
4. Copy .github/workflows/build-windows-companion.yml into the existing .github/workflows folder. Replace the older file with the same name.
5. Do NOT replace or delete the Android app folder or Android workflow.
6. Review GitHub Desktop Changes, commit, then Push origin.
7. Wait for Build Windows Companion in Actions and download artifact PhonePanel-Windows-Companion.
8. Extract artifact and run PhonePanel.Companion.exe; UAC elevation is required.
