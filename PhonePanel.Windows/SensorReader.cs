using LibreHardwareMonitor.Hardware;

namespace PhonePanel.Companion;

internal static class SensorReader
{
    public static object Read()
    {
        var computer = new Computer
        {
            IsCpuEnabled = true,
            IsGpuEnabled = true,
            IsMemoryEnabled = true,
            IsMotherboardEnabled = true,
            IsControllerEnabled = true
        };

        try
        {
            computer.Open();
            var sensors = new List<object>();
            foreach (var hardware in computer.Hardware)
            {
                UpdateTree(hardware);
                foreach (var sensor in EnumerateSensors(hardware))
                {
                    if (sensor.Value is not float value) continue;
                    if (sensor.SensorType is not (SensorType.Temperature or SensorType.Load or
                        SensorType.Clock or SensorType.Fan or SensorType.Power or
                        SensorType.Data or SensorType.SmallData)) continue;

                    sensors.Add(new
                    {
                        hardware = hardware.Name,
                        hardwareType = hardware.HardwareType.ToString(),
                        name = sensor.Name,
                        type = sensor.SensorType.ToString(),
                        value = Math.Round(value, 2),
                        unit = sensor.SensorType switch
                        {
                            SensorType.Temperature => "°C",
                            SensorType.Load => "%",
                            SensorType.Clock => "MHz",
                            SensorType.Fan => "RPM",
                            SensorType.Power => "W",
                            SensorType.Data => "GB",
                            SensorType.SmallData => "MB",
                            _ => ""
                        }
                    });
                }
            }

            return new
            {
                timestamp = DateTimeOffset.Now,
                computer = Environment.MachineName,
                uptimeSeconds = Environment.TickCount64 / 1000,
                sensors,
                note = sensors.Count == 0
                    ? "No supported sensor values were exposed by hardware/driver."
                    : "Only values exposed by hardware and drivers are reported."
            };
        }
        finally { computer.Close(); }
    }

    private static void UpdateTree(IHardware hardware)
    {
        hardware.Update();
        foreach (var child in hardware.SubHardware) UpdateTree(child);
    }

    private static IEnumerable<ISensor> EnumerateSensors(IHardware hardware)
    {
        foreach (var sensor in hardware.Sensors) yield return sensor;
        foreach (var child in hardware.SubHardware)
            foreach (var sensor in EnumerateSensors(child))
                yield return sensor;
    }
}
