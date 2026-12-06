# PhonePanel Windows Companion
The Windows companion application for **PhonePanel**. It works with the Android app to provide local-network PC monitoring and remote interaction from your phone.

## Overview

PhonePanel connects an Android device to a Windows PC over a local network. The connection is designed to work over the same Wi-Fi network or phone hotspot without requiring an internet connection.

## Features

### Hardware Monitoring
- CPU usage and hardware information.
- GPU usage and hardware information.
- RAM usage.
- VRAM usage.
- CPU and GPU power readings when supported.
- Fan speed readings when supported by the hardware and sensors.
- GPU fan speed when an appropriate sensor is available.
- System uptime.

**Sensor note:** Available readings depend on the PC hardware, drivers, and sensors exposed to LibreHardwareMonitor. Some values may not be available on every computer.

### Android Integration
- Pair the Android app with the Windows companion.
- Communicate over the local network.
- Use the phone as a companion interface for PC monitoring and supported remote controls.

### Windows Shortcuts
- Retrieve available Windows shortcuts.
- Select shortcuts from the Android app.
- Launch supported shortcuts remotely.

### Connection
- Local-network communication.
- Designed for Wi-Fi and phone-hotspot networks.
- Uses TCP port `8765`.
- Does not require an internet connection for local communication.

## Requirements

- Windows 11.
- .NET 10 Windows Desktop Runtime, if running a framework-dependent build.
- A compatible Android PhonePanel application.
- Both devices connected to the same local network or phone hotspot.
- Windows Firewall configured to allow the connection.

## Getting Started

1. Obtain the PhonePanel source code.
2. Open the Windows companion project from the `PhonePanel.Windows` directory using a compatible .NET development environment.
3. Restore the project dependencies.
4. Build and run the Windows companion application.
5. Connect the Android phone and Windows PC to the same Wi-Fi network or phone hotspot.
6. Open the Android PhonePanel app and follow its pairing instructions.
7. Once pairing succeeds, use the Android app to view available PC information and access supported controls.

> The exact build and distribution steps may depend on the project configuration and the release package being used.

## Network and Firewall Setup

PhonePanel uses TCP port `8765` for local communication.

If Windows Firewall blocks the connection, open PowerShell as Administrator and run:

```powershell
New-NetFirewallRule -DisplayName "PhonePanel 8765" -Direction Inbound -Protocol TCP -LocalPort 8765 -Action Allow -Profile Private
```

Make sure the active Windows network profile is set to **Private** when appropriate for your trusted home or personal network.

Both devices must be connected to the same local network. A working internet connection is not required for communication between devices on that network.

**Security note:** Only allow connections on trusted networks. Do not expose the companion port directly to the public internet.

## Tested Configuration

The following setup has been used to test the project’s pairing and remote-control workflow:

| Component | Configuration |
|---|---|
| Windows | Windows 11 |
| Android device | Huawei Ascend G330D / U8825D |
| Android version | Android 4.0.4 |
| Android API | API 15 |
| Display resolution | 480 × 800 |
| Device RAM | 512 MB |
| Network | Phone hotspot / local network |

Pairing succeeded and remote controls were exercised in this configuration.

This is a record of the tested setup, not a guarantee of compatibility with every Windows PC or Android device.

## Troubleshooting

### Android cannot connect to Windows
- Confirm both devices are on the same Wi-Fi network or hotspot.
- Check that the Windows companion application is running.
- Check the Windows network profile.
- Confirm that inbound TCP port `8765` is allowed through Windows Firewall.

### Pairing succeeds but some hardware values are missing
- Check whether the relevant hardware sensor is exposed by the system.
- Update or verify the appropriate hardware drivers.
- Remember that not all hardware exposes every sensor.

### Fan or GPU fan readings are unavailable
Not every motherboard or graphics card exposes fan sensors through the monitoring library. Missing readings are not necessarily a connection problem.

## Technologies

- C# and .NET 10
- Windows Forms
- LibreHardwareMonitor
- Local TCP communication

## Project Structure

The Windows companion source code is located in:

```text
PhonePanel.Windows/
```

The Android application source code is located in:

```text
app/
```

## License

PhonePanel is distributed under the MIT License. See the root `LICENSE` file for the full license text.

## Related Documentation

- Main project documentation: [README.md](README.md)
- Change history: [CHANGELOG.md](CHANGELOG.md)
- License: [LICENSE](LICENSE)

---

PhonePanel is an open-source project. Contributions, bug reports, and suggestions are welcome.