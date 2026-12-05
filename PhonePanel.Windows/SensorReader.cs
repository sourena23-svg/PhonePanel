using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Linq;
using System.Runtime.InteropServices;
using LibreHardwareMonitor.Hardware;

namespace PhonePanel.Companion
{
    public sealed class SensorReader : IDisposable
    {
        private readonly object _lock = new object();
        private readonly Computer _computer;

        private readonly Dictionary<int, ProcessSample> _processSamples =
            new Dictionary<int, ProcessSample>();

        private bool _isOpen;
        private bool _disposed;

        private sealed class ProcessSample
        {
            public TimeSpan CpuTime { get; set; }
            public DateTime SampleTime { get; set; }
        }

        public SensorReader()
        {
            _computer = new Computer
            {
                IsCpuEnabled = true,
                IsGpuEnabled = true,
                IsMemoryEnabled = true,
                IsMotherboardEnabled = true,
                IsControllerEnabled = true,
                IsNetworkEnabled = false,
                IsStorageEnabled = true
            };
        }

        private void EnsureOpen()
        {
            if (_disposed)
                throw new ObjectDisposedException(nameof(SensorReader));

            if (_isOpen)
                return;

            _computer.Open();
            _isOpen = true;
        }

        private void UpdateHardware(IHardware hardware)
        {
            try
            {
                hardware.Update();

                foreach (IHardware subHardware in hardware.SubHardware)
                    UpdateHardware(subHardware);
            }
            catch
            {
                // بعضی سخت‌افزارها ممکن است اطلاعات قابل خواندن نداشته باشند.
            }
        }

        public object Read()
        {
            lock (_lock)
            {
                EnsureOpen();

                var sensors = new List<SensorData>();
                var hardwareList = new List<object>();

                try
                {
                    foreach (IHardware hardware in _computer.Hardware)
                    {
                        UpdateHardware(hardware);

                        hardwareList.Add(new
                        {
                            name = hardware.Name,
                            type = hardware.HardwareType.ToString(),
                            identifier = hardware.Identifier.ToString()
                        });

                        AddHardwareSensors(hardware, sensors);
                    }
                }
                catch
                {
                    // خطای خواندن یک قطعه نباید کل پاسخ API را متوقف کند.
                }

                MemoryStatus memory = GetMemoryStatus();

                return new
                {
                    timestamp = DateTime.UtcNow.ToString("o"),
                    computer = Environment.MachineName,
                    uptimeSeconds = Environment.TickCount64 / 1000,
                    processorCount = Environment.ProcessorCount,

                    memory = new
                    {
                        totalMb = memory.TotalPhysicalMb,
                        availableMb = memory.AvailablePhysicalMb,
                        usedMb = memory.UsedPhysicalMb,
                        usagePercent = memory.UsagePercent
                    },

                    metrics = BuildMetrics(sensors, memory),
                    hardware = hardwareList,
                    sensors = sensors,

                    note = "Only hardware values exposed by Windows and the hardware drivers are reported. Unsupported values are not fabricated."
                };
            }
        }

        private void AddHardwareSensors(IHardware hardware, List<SensorData> sensors)
        {
            foreach (ISensor sensor in hardware.Sensors)
            {
                if (!sensor.Value.HasValue)
                    continue;

                sensors.Add(new SensorData
                {
                    hardware = hardware.Name,
                    hardwareType = hardware.HardwareType.ToString(),
                    name = sensor.Name,
                    type = sensor.SensorType.ToString(),
                    value = Math.Round(sensor.Value.Value, 2),
                    identifier = sensor.Identifier.ToString()
                });
            }

            foreach (IHardware subHardware in hardware.SubHardware)
                AddHardwareSensors(subHardware, sensors);
        }

        public object ReadProcesses()
        {
            lock (_lock)
            {
                DateTime now = DateTime.UtcNow;
                var processes = new List<object>();
                var currentSamples = new Dictionary<int, ProcessSample>();

                Process[] runningProcesses = Process.GetProcesses();

                try
                {
                    foreach (Process process in runningProcesses)
                    {
                        try
                        {
                            int processId = process.Id;
                            string processName = process.ProcessName;
                            long memoryBytes = process.WorkingSet64;
                            TimeSpan cpuTime = process.TotalProcessorTime;

                            double cpuPercent = 0;

                            if (_processSamples.TryGetValue(processId, out ProcessSample previous))
                            {
                                double elapsedSeconds =
                                    (now - previous.SampleTime).TotalSeconds;

                                double cpuSeconds =
                                    (cpuTime - previous.CpuTime).TotalSeconds;

                                if (elapsedSeconds > 0 && cpuSeconds >= 0)
                                {
                                    cpuPercent =
                                        (cpuSeconds / elapsedSeconds) *
                                        100.0 /
                                        Math.Max(1, Environment.ProcessorCount);
                                }
                            }

                            cpuPercent = Math.Max(0, Math.Min(100, cpuPercent));

                            currentSamples[processId] = new ProcessSample
                            {
                                CpuTime = cpuTime,
                                SampleTime = now
                            };

                            processes.Add(new
                            {
                                id = processId,
                                name = processName,
                                cpuPercent = Math.Round(cpuPercent, 1),
                                ramMb = Math.Round(memoryBytes / 1024.0 / 1024.0, 1),
                                memoryBytes = memoryBytes
                            });
                        }
                        catch
                        {
                            // برخی پردازش‌ها به دلیل سطح دسترسی قابل خواندن نیستند.
                        }
                    }
                }
                finally
                {
                    foreach (Process process in runningProcesses)
                        process.Dispose();
                }

                _processSamples.Clear();

                foreach (KeyValuePair<int, ProcessSample> sample in currentSamples)
                    _processSamples[sample.Key] = sample.Value;

                var sortedProcesses = processes
                    .OrderByDescending(p => GetCpuValue(p))
                    .ToList();

                return new
                {
                    timestamp = DateTime.UtcNow.ToString("o"),
                    processorCount = Environment.ProcessorCount,
                    processes = sortedProcesses
                };
            }
        }

        private static double GetCpuValue(object process)
        {
            var property = process.GetType().GetProperty("cpuPercent");

            if (property == null)
                return 0;

            object value = property.GetValue(process);

            return value == null ? 0 : Convert.ToDouble(value);
        }


        private sealed class SensorData
        {
            public string hardware { get; set; } = "";
            public string hardwareType { get; set; } = "";
            public string name { get; set; } = "";
            public string type { get; set; } = "";
            public double value { get; set; }
            public string identifier { get; set; } = "";
        }

        private static object BuildMetrics(List<SensorData> sensors, MemoryStatus memory)
        {
            bool IsCpu(SensorData s) =>
                s.hardwareType.Equals("Cpu", StringComparison.OrdinalIgnoreCase);

            bool IsGpu(SensorData s) =>
                s.hardwareType.StartsWith("Gpu", StringComparison.OrdinalIgnoreCase);

            double? Average(IEnumerable<SensorData> values)
            {
                var list = values.ToList();
                return list.Count == 0 ? (double?)null : Math.Round(list.Average(x => x.value), 1);
            }

            double? Best(IEnumerable<SensorData> values, params string[] preferredNames)
            {
                var list = values.ToList();
                foreach (string preferred in preferredNames)
                {
                    var match = list.FirstOrDefault(x =>
                        x.name.IndexOf(preferred, StringComparison.OrdinalIgnoreCase) >= 0);
                    if (match != null)
                        return Math.Round(match.value, 1);
                }

                return list.Count == 0 ? (double?)null : Math.Round(list.Max(x => x.value), 1);
            }

            var cpu = sensors.Where(IsCpu).ToList();
            var gpu = sensors.Where(IsGpu).ToList();

            var cpuLoads = cpu.Where(x => x.type == "Load").ToList();
            var gpuLoads = gpu.Where(x => x.type == "Load").ToList();

            double? cpuLoad = Best(cpuLoads, "Total", "CPU");
            if (cpuLoad == null)
                cpuLoad = Average(cpuLoads);

            double? gpuLoad = Best(gpuLoads, "D3D", "Core", "GPU");
            if (gpuLoad == null)
                gpuLoad = Average(gpuLoads);

            double? cpuTemp = Best(cpu.Where(x => x.type == "Temperature"), "Package", "Tctl", "Die");
            double? gpuTemp = Best(gpu.Where(x => x.type == "Temperature"), "Core", "GPU");

            double? cpuClock = Best(cpu.Where(x => x.type == "Clock"), "Core");
            double? gpuClock = Best(gpu.Where(x => x.type == "Clock"), "Core", "GPU");

            double? cpuPower = Best(cpu.Where(x => x.type == "Power"), "Package", "CPU");
            double? gpuPower = Best(gpu.Where(x => x.type == "Power"), "Total", "GPU");

            var fanSensors = sensors.Where(x => x.type == "Fan").ToList();
            double? fanRpm = Best(fanSensors, "CPU", "System");

            // GPU fan telemetry is only available on some cards and drivers.
            // Prefer a fan sensor attached to GPU hardware, then a named GPU fan.
            var gpuFanSensors = fanSensors.Where(x =>
                IsGpu(x) ||
                x.name.IndexOf("GPU", StringComparison.OrdinalIgnoreCase) >= 0 ||
                x.name.IndexOf("Graphics", StringComparison.OrdinalIgnoreCase) >= 0).ToList();
            double? gpuFanRpm = Best(gpuFanSensors, "GPU", "Graphics");

            var gpuMemory = gpu.Where(x =>
                (x.type == "Data" || x.type == "SmallData") &&
                x.name.IndexOf("memory", StringComparison.OrdinalIgnoreCase) >= 0).ToList();

            double? vramUsed = Best(gpuMemory.Where(x =>
                x.name.IndexOf("used", StringComparison.OrdinalIgnoreCase) >= 0), "Used");
            double? vramTotal = Best(gpuMemory.Where(x =>
                x.name.IndexOf("total", StringComparison.OrdinalIgnoreCase) >= 0), "Total");

            return new
            {
                cpuUsagePercent = cpuLoad,
                gpuUsagePercent = gpuLoad,
                cpuTempC = cpuTemp,
                gpuTempC = gpuTemp,
                cpuClockMhz = cpuClock,
                gpuClockMhz = gpuClock,
                ramUsedMb = memory.UsedPhysicalMb,
                ramTotalMb = memory.TotalPhysicalMb,
                vramUsedGb = vramUsed,
                vramTotalGb = vramTotal,
                cpuPowerW = cpuPower,
                gpuPowerW = gpuPower,
                fanRpm = fanRpm,
                gpuFanRpm = gpuFanRpm,

                // LibreHardwareMonitor does not provide a general per-game FPS
                // sensor. Keep this null rather than presenting a fabricated value.
                fps = (double?)null
            };
        }

        private sealed class MemoryStatus
        {
            public double TotalPhysicalMb { get; set; }
            public double AvailablePhysicalMb { get; set; }
            public double UsedPhysicalMb { get; set; }
            public double UsagePercent { get; set; }
        }

        [StructLayout(LayoutKind.Sequential, CharSet = CharSet.Auto)]
        private class MEMORYSTATUSEX
        {
            public uint dwLength;
            public uint dwMemoryLoad;
            public ulong ullTotalPhys;
            public ulong ullAvailPhys;
            public ulong ullTotalPageFile;
            public ulong ullAvailPageFile;
            public ulong ullTotalVirtual;
            public ulong ullAvailVirtual;
            public ulong ullAvailExtendedVirtual;

            public MEMORYSTATUSEX()
            {
                dwLength = (uint)Marshal.SizeOf(typeof(MEMORYSTATUSEX));
            }
        }

        [DllImport("kernel32.dll", CharSet = CharSet.Auto, SetLastError = true)]
        [return: MarshalAs(UnmanagedType.Bool)]
        private static extern bool GlobalMemoryStatusEx(
            [In, Out] MEMORYSTATUSEX lpBuffer);

        private static MemoryStatus GetMemoryStatus()
        {
            var result = new MemoryStatus();

            try
            {
                var status = new MEMORYSTATUSEX();

                if (GlobalMemoryStatusEx(status))
                {
                    double total = status.ullTotalPhys / 1024.0 / 1024.0;
                    double available = status.ullAvailPhys / 1024.0 / 1024.0;
                    double used = Math.Max(0, total - available);

                    result.TotalPhysicalMb = Math.Round(total, 1);
                    result.AvailablePhysicalMb = Math.Round(available, 1);
                    result.UsedPhysicalMb = Math.Round(used, 1);
                    result.UsagePercent = total > 0
                        ? Math.Round((used / total) * 100.0, 1)
                        : 0;
                }
            }
            catch
            {
                // اگر اطلاعات حافظه در دسترس نبود، مقادیر صفر برمی‌گردند.
            }

            return result;
        }

        public void Dispose()
        {
            lock (_lock)
            {
                if (_disposed)
                    return;

                try
                {
                    if (_isOpen)
                        _computer.Close();
                }
                catch
                {
                    // آزادسازی منابع در صورت خطای درایور.
                }

                _isOpen = false;
                _disposed = true;
                _processSamples.Clear();
            }
        }
    }
}