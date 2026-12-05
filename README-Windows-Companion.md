# PhonePanel – Windows Companion
The Windows companion application for PhonePanel allows an Android device to monitor and interact with a Windows PC over a local network.

PhonePanel is designed to work over the same Wi-Fi network or mobile hotspot without requiring an internet connection.

---

## Table of Contents

- [Features](#features)
- [Requirements](#requirements)
- [Network Setup](#network-setup)
- [Windows Firewall Setup](#windows-firewall-setup)
- [Running the Windows Application](#running-the-windows-application)
- [Pairing with Android](#pairing-with-android)
- [Using PhonePanel](#using-phonepanel)
- [Troubleshooting](#troubleshooting)
- [Tested Configuration](#tested-configuration)
- [Technologies](#technologies)
- [License](#license)

---

## Features

### Hardware Monitoring

The Windows companion collects and provides hardware information, including:

- CPU usage
- GPU usage
- RAM usage
- VRAM usage
- CPU power, when supported
- GPU power, when supported
- Fan speed, when supported
- GPU fan speed, when supported
- System uptime

Hardware readings depend on the available sensors, hardware, and drivers.

### Windows Shortcuts

- Retrieve available Windows shortcuts.
- Browse shortcuts from the Android application.
- Select and launch supported shortcuts remotely.

### Remote PC Interaction

The Windows companion communicates with the Android application and provides the supported remote-control features.

### Local Network Communication

- Communication over a local network.
- Wi-Fi and mobile hotspot support.
- TCP communication on port `8765`.
- No internet connection required for local communication.

---

## Requirements

Before starting, make sure you have:

- A Windows 11 PC.
- The PhonePanel Windows companion application.
- The PhonePanel Android application.
- A Wi-Fi network or mobile hotspot connecting both devices.
- Windows Firewall configured to allow the connection.
- .NET 10 Windows Desktop Runtime if you are running a framework-dependent Windows build.

---

## Network Setup

The Android phone and Windows PC must be connected to the same local network.

### Option A: Using a Mobile Hotspot

1. Enable the mobile hotspot on your Android phone.
2. Connect your Windows PC to that hotspot.
3. Keep the Android phone connected to its own hotspot.
4. Make sure both devices remain connected to the same local network.

### Option B: Using Wi-Fi

1. Connect your Windows PC to the Wi-Fi network.
2. Connect your Android phone to the same Wi-Fi network.
3. Make sure both devices can communicate over the local network.

An active internet connection is not required for communication between devices on the same local network.

---

## Windows Network Profile Setup

Windows may classify a Wi-Fi connection as a Public network.

For a trusted home network or your own mobile hotspot, set the network profile to Private.

1. Open Windows Settings.
2. Select **Network & Internet**.
3. Open **Wi-Fi**.
4. Select the connected Wi-Fi network.
5. Find **Network profile type**.
6. Select **Private network**.

Private network mode allows the firewall rule in the next section to apply.

Only use Private mode on networks you trust.

---

## Windows Firewall Setup

PhonePanel uses TCP port `8765` for local communication.

If Windows Firewall blocks incoming connections, create an inbound rule.

### Step 1: Open PowerShell as Administrator

1. Open the Windows Start menu.
2. Search for `PowerShell`.
3. Right-click Windows PowerShell.
4. Select **Run as administrator**.

### Step 2: Add the Firewall Rule

Copy and execute this command:

```powershell
New-NetFirewallRule -DisplayName "PhonePanel 8765" -Direction Inbound -Protocol TCP -LocalPort 8765 -Action Allow -Profile Private
```

This creates an inbound firewall rule for TCP port `8765` on Private network profiles.

### Step 3: Verify the Rule

Open Windows Defender Firewall with Advanced Security and check the Inbound Rules list for:

`PhonePanel 8765`

Do not expose this port directly to the public internet. Use PhonePanel only on trusted local networks.

---

## Running the Windows Application

1. Obtain the PhonePanel source code.
2. Open the Windows project located in:

   `PhonePanel.Windows/`

3. Open the project using a compatible .NET development environment.
4. Restore the required dependencies.
5. Build and run the Windows companion application.
6. Keep the Windows application running while using the Android application.

If you are using a prebuilt release, follow the instructions included with that release.

The exact build and packaging requirements depend on the project configuration and release package.

---

## Pairing with Android

After preparing the network and starting the Windows application:

1. Open PhonePanel on your Android phone.
2. Follow the pairing instructions displayed by the Android application.
3. Complete the pairing process using the connection information requested by the application.
4. Wait for the pairing confirmation.
5. Check that the Android application displays the connected status.

Once pairing succeeds, the Android application can communicate with the Windows companion.

Keep both devices connected to the same local network.

---

## Using PhonePanel

After a successful connection, supported features can be accessed from the Android application.

Depending on the available hardware sensors and application features, you can:

- View CPU and GPU usage.
- Monitor RAM and VRAM.
- View available power and fan readings.
- Check system uptime.
- Browse and launch supported Windows shortcuts.
- Use the available PC controls.

Some hardware readings may be unavailable on certain computers.

---

## Troubleshooting

### Android Cannot Connect to Windows

Check the following:

1. Both devices are connected to the same Wi-Fi network or mobile hotspot.
2. The Windows companion application is running.
3. The Windows network profile is set to Private on your trusted network.
4. The inbound TCP firewall rule for port `8765` exists.
5. Windows Firewall is not blocking the application.
6. The devices are still connected to the same local network.

### Pairing Does Not Complete

- Make sure the Windows companion is running.
- Check the network connection on both devices.
- Restart the pairing process using the application's own pairing interface.
- Do not share your pairing token or connection credentials publicly.

### Hardware Values Are Missing

Hardware sensor availability depends on the computer, drivers, and supported sensor interfaces.

Some devices do not expose every reading.

### Fan or GPU Fan Speed Is Missing

Not all motherboards and graphics cards expose fan sensors through the monitoring library.

A missing reading does not necessarily indicate a connection failure.

### Connection Stops Working

- Check that both devices remain connected to the same network.
- Make sure the Windows companion is still running.
- Check the firewall rule and network profile again.
- Restart the companion application if necessary.

---

## Tested Configuration

The following configuration has been used to test pairing and remote-control operation:

| Component | Configuration |
|---|---|
| Windows | Windows 11 |
| Android device | Huawei Ascend G330D / U8825D |
| Android version | Android 4.0.4 |
| Android API | API 15 |
| Screen resolution | 480 × 800 |
| Device RAM | 512 MB |
| Network | Mobile hotspot / local network |

Pairing succeeded and remote controls were exercised in this configuration.

Compatibility with other devices and configurations has not been verified.

---

## Technologies

- C#
- .NET 10
- Windows Forms
- LibreHardwareMonitor
- Local TCP communication

---

## Project Structure

```text
PhonePanel/
├── app/
│   └── Android application
├── PhonePanel.Windows/
│   └── Windows companion application
├── README.md
├── README-Windows-Companion.md
├── CHANGELOG.md
└── LICENSE
```

---

## License

PhonePanel is released under the MIT License.

See the root `LICENSE` file for the complete license text.

---

## Contributing

Contributions, bug reports, and suggestions are welcome.

Please open an issue or submit a pull request through the GitHub repository.

---

**PhonePanel – Your PC companion on Android.**
