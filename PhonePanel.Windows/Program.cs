using System.Net;
using System.Text;
using System.Text.Json;
using LibreHardwareMonitor.Hardware;

const int Port = 8765;

// First milestone: a loopback-only health/status server and hardware sensor reader.
// Authentication and phone pairing will be added before enabling control commands.
using var listener = new HttpListener();
listener.Prefixes.Add($"http://127.0.0.1:{Port}/");

try
{
    listener.Start();
}
catch (HttpListenerException ex)
{
    Console.Error.WriteLine($"Could not start the local server: {ex.Message}");
    Console.Error.WriteLine("Try running PhonePanel Companion as Administrator for this first network test.");
    return;
}

Console.WriteLine($"PhonePanel Companion is listening locally at http://127.0.0.1:{Port}.");
Console.WriteLine("Keep this window open during the first test. Press Ctrl+C to stop.");

while (listener.IsListening)
{
    HttpListenerContext context;
    try { context = await listener.GetContextAsync(); }
    catch (HttpListenerException) { break; }

    try
    {
        context.Response.Headers["Access-Control-Allow-Origin"] = "*";
        context.Response.ContentType = "application/json; charset=utf-8";

        if (context.Request.HttpMethod == "OPTIONS")
        {
            context.Response.Headers["Access-Control-Allow-Methods"] = "GET, OPTIONS";
            context.Response.Headers["Access-Control-Allow-Headers"] = "Content-Type, Authorization";
            context.Response.StatusCode = 204;
        }
        else if (context.Request.Url?.AbsolutePath == "/api/health" &&
                 context.Request.HttpMethod == "GET")
        {
            await WriteJson(context.Response, new
            {
                app = "PhonePanel Companion",
                status = "online",
                version = "0.1.0",
                port = Port
            });
        }
        else if (context.Request.Url?.AbsolutePath == "/api/status" &&
                 context.Request.HttpMethod == "GET")
        {
            await WriteJson(context.Response, SensorReader.Read());
        }
        else
        {
            context.Response.StatusCode = 404;
            await WriteJson(context.Response, new { error = "Not found" });
        }
    }
    catch (Exception ex)
    {
        context.Response.StatusCode = 500;
        await WriteJson(context.Response, new { error = "Internal server error", detail = ex.Message });
    }
    finally
    {
        context.Response.Close();
    }
}

static async Task WriteJson(HttpListenerResponse response, object data)
{
    byte[] bytes = Encoding.UTF8.GetBytes(JsonSerializer.Serialize(data));
    response.ContentLength64 = bytes.Length;
    await response.OutputStream.WriteAsync(bytes);
}

static class SensorReader
{
    public static object Read()
    {
        var computer = new Computer
        {
            IsCpuEnabled = true,
            IsGpuEnabled = true,
            IsMemoryEnabled = true,
            IsMotherboardEnabled = true
        };

        try
        {
            computer.Open();
            var sensors = new List<object>();

            foreach (var hardware in computer.Hardware)
            {
                hardware.Update();
                foreach (var subHardware in hardware.SubHardware)
                    subHardware.Update();

                foreach (var sensor in hardware.Sensors)
                {
                    if (sensor.Value is null) continue;
                    if (sensor.SensorType is SensorType.Temperature or SensorType.Load
                        or SensorType.Clock or SensorType.Fan or SensorType.Power)
                    {
                        sensors.Add(new
                        {
                            hardware = hardware.Name,
                            hardwareType = hardware.HardwareType.ToString(),
                            name = sensor.Name,
                            type = sensor.SensorType.ToString(),
                            value = Math.Round(sensor.Value.Value, 1),
                            unit = UnitFor(sensor.SensorType)
                        });
                    }
                }
            }

            return new
            {
                timestamp = DateTimeOffset.Now,
                sensors,
                note = sensors.Count == 0
                    ? "No supported sensor values were exposed. Some systems require Administrator access."
                    : "Sensor values are reported only when exposed by the hardware/driver."
            };
        }
        finally
        {
            computer.Close();
        }
    }

    private static string UnitFor(SensorType type) => type switch
    {
        SensorType.Temperature => "°C",
        SensorType.Load => "%",
        SensorType.Clock => "MHz",
        SensorType.Fan => "RPM",
        SensorType.Power => "W",
        _ => ""
    };
}
