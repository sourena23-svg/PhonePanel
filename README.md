# PhonePanel

**Control and monitor your Windows PC from an Android phone over a local network.**

PhonePanel is a lightweight LAN-based PC companion consisting of a Windows desktop application and an Android application. It allows you to monitor hardware information, access PC controls, and launch Windows shortcuts directly from your phone.

The connection is designed to work over a local network or phone hotspot, without requiring an internet connection or cloud service.

## Features

### Home Dashboard
- PC connection status
- CPU and memory usage overview
- Hardware monitoring at a glance
- Compact dashboard designed for small Android screens

### Hardware Monitoring
- CPU usage and information
- GPU usage and information
- RAM usage
- VRAM usage
- CPU power monitoring
- GPU power monitoring
- Fan speed monitoring
- GPU fan speed when supported by the hardware
- System uptime
- FPS display slot (requires an FPS data source; not currently provided by LibreHardwareMonitor)

Hardware readings depend on sensor availability and hardware/driver support.

### Windows Shortcuts
- Retrieve the available Windows application shortcuts
- Refresh the application list
- Select and manage shortcuts
- Launch applications remotely
- Display application icons on Android when available

### PC Controls
- Remote controls through the Android interface
- Local network communication between the phone and PC

### Connection and Settings
- Pairing between Android and Windows
- Saved pairing information
- Automatic reconnection support
- LAN-based communication
- No cloud account or internet connection required

## Architecture

PhonePanel consists of two applications:

| Component | Technology |
|---|---|
| Windows application | C# / .NET 10 WinForms |
| Hardware monitoring | LibreHardwareMonitor |
| Android application | Java |
| Android minimum API | API 15 |
| Communication | Local network / TCP |

## Requirements

### Windows
- Windows 11
- NET 10 Windows Desktop Runtime (for framework-dependent builds)
- A supported hardware monitoring environment
- Windows Firewall permission for the PhonePanel connection

### Android
- Android 4.0.3 or newer (API 15 minimum)
- Wi-Fi connection to the same local network as the PC

## Getting Started

1. Download or clone this repository.
2. Build and run the Windows application.
3. Connect your Android phone and PC to the same Wi-Fi network or phone hotspot.
4. Allow PhonePanel through Windows Firewall on your private network.
5. Open the Android application.
6. Enter the PC connection information and complete the pairing process.
7. Once paired, use the dashboard, hardware monitoring, shortcuts, and PC controls.

**Important:** PhonePanel uses a local network connection. Both devices must be able to communicate with each other. Guest Wi-Fi networks or client isolation may prevent the connection.

## Network and Firewall

The Windows application uses TCP port **8765**.

If Windows Firewall blocks the connection, create an inbound rule for TCP port 8765 on your Private network profile.

Example PowerShell command (run as Administrator):

```powershell
New-NetFirewallRule -DisplayName "PhonePanel 8765" -Direction Inbound -Protocol TCP -LocalPort 8765 -Action Allow -Profile Private
```

Only allow network access on trusted networks.

## Tested Configuration

Development and device-use configuration:

- Windows 11
- Huawei Ascend G330D / U8825D
- Android 4.0.4
- Android API 15
- 480 × 800 display
- 512 MB RAM

Pairing and remote controls were exercised in this environment.

Hardware sensor availability may vary between PCs and graphics cards. Some readings may not be available on every system.

## Screenshots

### Android Application

![Home](docs/images/Home.jpg)

![Hardware](docs/images/Hardware.jpg)

![Shortcuts](docs/images/Shortcuts.jpg)

### Windows Companion

![Windows Companion](docs/images/PC%20screen.jpg)

## Open Source

PhonePanel is open-source software licensed under the MIT License. See the repository's `LICENSE` file for the applicable terms.

Contributions, bug reports, and suggestions are welcome.

## Documentation

- [Windows Companion Guide](README-Windows-Companion.md) – Windows installation, network configuration, firewall setup, pairing, and troubleshooting.
- [Changelog](CHANGELOG.md) – Project version history.
- [License](LICENSE) – MIT License.

## Version

Current release: **v1.0.0**

See [Releases](../../releases) for version history and downloads.

## Disclaimer

This project is provided as-is. Use it only on trusted local networks and review firewall permissions before enabling remote access.
