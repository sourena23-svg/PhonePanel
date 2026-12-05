using System.Diagnostics;
using System.Drawing;
using System.Drawing.Imaging;
using System.IO;
using System.Net;
using System.Runtime.InteropServices;
using System.Security.Cryptography;
using System.Text;
using System.Text.Json;

namespace PhonePanel.Companion;

internal sealed class LocalApiServer : IDisposable
{
    private readonly AppSettings settings;
    private readonly HttpListener listener = new();
    private readonly SensorReader sensorReader = new();

    private CancellationTokenSource? cts;

    public event Action<string>? Log;

    public bool IsRunning => listener.IsListening;

    public LocalApiServer(AppSettings settings)
    {
        this.settings = settings;
    }

    public void Start()
    {
        if (IsRunning)
            return;

        listener.Prefixes.Clear();
        listener.Prefixes.Add($"http://+:{settings.Port}/");
        listener.Start();

        cts = new CancellationTokenSource();
        _ = Task.Run(() => ListenLoop(cts.Token));

        Log?.Invoke($"Server listening on port {settings.Port}");
    }

    public void Stop()
    {
        try { cts?.Cancel(); } catch { }
        try { listener.Stop(); } catch { }

        Log?.Invoke("Server stopped");
    }

    private async Task ListenLoop(CancellationToken token)
    {
        while (!token.IsCancellationRequested && listener.IsListening)
        {
            HttpListenerContext context;

            try
            {
                context = await listener.GetContextAsync();
            }
            catch
            {
                break;
            }

            _ = Task.Run(() => Handle(context), token);
        }
    }

    private async Task Handle(HttpListenerContext c)
    {
        try
        {
            c.Response.Headers["Cache-Control"] = "no-store";

            if (c.Request.HttpMethod == "OPTIONS")
            {
                c.Response.Headers["Access-Control-Allow-Methods"] =
                    "GET, POST, OPTIONS";

                c.Response.Headers["Access-Control-Allow-Headers"] =
                    "Authorization, Content-Type";

                c.Response.StatusCode = 204;
                return;
            }

            string path = c.Request.Url?.AbsolutePath ?? "/";
            string method = c.Request.HttpMethod;

            // Public health check
            if (path == "/api/health" && method == "GET")
            {
                await Json(c, new
                {
                    app = "PhonePanel Companion",
                    status = "online",
                    version = "1.1.0",
                    port = settings.Port
                });

                return;
            }

            // Initial pairing
            if (path == "/api/pair" && method == "POST")
            {
                using var body = await ReadBody(c);

                string code =
                    body.RootElement.TryGetProperty("code", out var codeProp)
                        ? codeProp.GetString() ?? ""
                        : "";

                byte[] provided = Encoding.UTF8.GetBytes(code);
                byte[] expected = Encoding.UTF8.GetBytes(settings.PairingCode);

                bool valid =
                    provided.Length == expected.Length &&
                    CryptographicOperations.FixedTimeEquals(
                        provided,
                        expected);

                if (!valid)
                {
                    c.Response.StatusCode = 401;

                    await Json(c, new
                    {
                        success = false,
                        error = "Invalid pairing code"
                    });

                    Log?.Invoke("Rejected pairing attempt.");
                    return;
                }

                await Json(c, new
                {
                    success = true,
                    token = settings.Token
                });

                Log?.Invoke("Phone paired successfully.");
                return;
            }

            // All remaining endpoints require the session token
            if (!Authorized(c))
            {
                c.Response.StatusCode = 401;

                await Json(c, new
                {
                    error = "Unauthorized"
                });

                return;
            }

            if (path == "/api/status" && method == "GET")
            {
                await Json(c, sensorReader.Read());
            }
            else if (path == "/api/processes" && method == "GET")
            {
                // CPU and RAM usage per process.
                // CPU is sampled between successive requests.
                await Json(c, sensorReader.ReadProcesses());
            }
            else if (path == "/api/shortcuts" && method == "GET")
            {
                await Json(c, ShortcutCatalog.List());
            }
            else if (path == "/api/launch" && method == "POST")
            {
                using var body = await ReadBody(c);

                string id =
                    body.RootElement.TryGetProperty("id", out var idProp)
                        ? idProp.GetString() ?? ""
                        : "";

                bool ok = ShortcutCatalog.Launch(id);

                c.Response.StatusCode = ok ? 200 : 404;

                await Json(c, new
                {
                    success = ok
                });
            }
            else if (path == "/api/volume" && method == "POST")
            {
                using var body = await ReadBody(c);

                string action =
                    body.RootElement.TryGetProperty("action", out var a)
                        ? a.GetString() ?? ""
                        : "";

                bool ok = WindowsActions.Volume(action);

                c.Response.StatusCode = ok ? 200 : 400;

                await Json(c, new
                {
                    success = ok
                });
            }
            else if (path == "/api/media" && method == "POST")
            {
                using var body = await ReadBody(c);

                string action =
                    body.RootElement.TryGetProperty("action", out var a)
                        ? a.GetString() ?? ""
                        : "";

                bool ok = WindowsActions.Media(action);

                c.Response.StatusCode = ok ? 200 : 400;

                await Json(c, new
                {
                    success = ok
                });
            }
            else if (path == "/api/lock" && method == "POST")
            {
                bool ok = WindowsActions.Lock();

                await Json(c, new
                {
                    success = ok
                });
            }
            else if (path == "/api/power" && method == "POST")
            {
                using var body = await ReadBody(c);

                string action =
                    body.RootElement.TryGetProperty("action", out var a)
                        ? a.GetString() ?? ""
                        : "";

                bool confirmed =
                    body.RootElement.TryGetProperty("confirmed", out var conf) &&
                    conf.ValueKind == JsonValueKind.True;

                bool ok =
                    settings.AllowPowerCommands &&
                    confirmed &&
                    WindowsActions.Power(action);

                c.Response.StatusCode = ok ? 200 : 403;

                await Json(c, new
                {
                    success = ok,
                    message = ok
                        ? "Command accepted"
                        : "Power commands disabled or confirmation missing"
                });
            }
            else
            {
                c.Response.StatusCode = 404;

                await Json(c, new
                {
                    error = "Not found"
                });
            }
        }
        catch (Exception ex)
        {
            try
            {
                c.Response.StatusCode = 500;

                await Json(c, new
                {
                    error = "Request failed",
                    detail = ex.Message
                });
            }
            catch
            {
            }
        }
        finally
        {
            try { c.Response.Close(); } catch { }
        }
    }

    private bool Authorized(HttpListenerContext c)
    {
        string header = c.Request.Headers["Authorization"] ?? "";
        const string prefix = "Bearer ";

        if (!header.StartsWith(prefix, StringComparison.OrdinalIgnoreCase))
            return false;

        byte[] provided =
            Encoding.UTF8.GetBytes(header[prefix.Length..].Trim());

        byte[] expected =
            Encoding.UTF8.GetBytes(settings.Token);

        return provided.Length == expected.Length &&
            CryptographicOperations.FixedTimeEquals(provided, expected);
    }

    private static async Task<JsonDocument> ReadBody(HttpListenerContext c)
    {
        using var reader = new StreamReader(
            c.Request.InputStream,
            c.Request.ContentEncoding);

        return JsonDocument.Parse(await reader.ReadToEndAsync());
    }

    private static async Task Json(HttpListenerContext c, object value)
    {
        c.Response.ContentType = "application/json; charset=utf-8";

        byte[] bytes = Encoding.UTF8.GetBytes(
            JsonSerializer.Serialize(value));

        c.Response.ContentLength64 = bytes.Length;

        await c.Response.OutputStream.WriteAsync(bytes);
    }

    public void Dispose()
    {
        Stop();

        try { sensorReader.Dispose(); } catch { }
        try { listener.Close(); } catch { }
        try { cts?.Dispose(); } catch { }
    }
}

internal static class ShortcutCatalog
{
    private static readonly object sync = new();
    private static readonly Dictionary<string, string> entries =
        new(StringComparer.OrdinalIgnoreCase);

    [StructLayout(LayoutKind.Sequential, CharSet = CharSet.Auto)]
    private struct SHFILEINFO
    {
        public IntPtr hIcon;
        public int iIcon;
        public uint dwAttributes;
        [MarshalAs(UnmanagedType.ByValTStr, SizeConst = 260)]
        public string? szDisplayName;
        [MarshalAs(UnmanagedType.ByValTStr, SizeConst = 80)]
        public string? szTypeName;
    }

    [DllImport("shell32.dll", CharSet = CharSet.Auto)]
    private static extern IntPtr SHGetFileInfo(
        string path, uint fileAttributes, ref SHFILEINFO info,
        uint fileInfoSize, uint flags);

    [DllImport("user32.dll", SetLastError = true)]
    private static extern bool DestroyIcon(IntPtr handle);

    private const uint SHGFI_ICON = 0x000000100;
    private const uint SHGFI_LARGEICON = 0x000000000;

    public static object List()
    {
        lock (sync)
        {
            // Build a complete replacement catalog atomically. This prevents
            // simultaneous refresh requests from invalidating IDs being launched.
            var nextEntries = new Dictionary<string, string>(
                StringComparer.OrdinalIgnoreCase);

            var dirs = new[]
            {
                Environment.GetFolderPath(Environment.SpecialFolder.StartMenu),
                Environment.GetFolderPath(Environment.SpecialFolder.CommonStartMenu),
                Environment.GetFolderPath(Environment.SpecialFolder.DesktopDirectory),
                Environment.GetFolderPath(Environment.SpecialFolder.CommonDesktopDirectory)
            };

            var result = new List<object>();

            foreach (var dir in dirs.Where(Directory.Exists).Distinct())
            {
                try
                {
                    foreach (var file in Directory
                        .EnumerateFiles(dir, "*.lnk", SearchOption.AllDirectories)
                        .Take(500))
                    {
                        string id = Convert.ToHexString(
                            SHA256.HashData(Encoding.UTF8.GetBytes(file)))[..16];

                        if (nextEntries.ContainsKey(id))
                            continue;

                        nextEntries[id] = file;

                        result.Add(new
                        {
                            id,
                            name = Path.GetFileNameWithoutExtension(file),
                            iconBase64 = GetIconBase64(file)
                        });
                    }
                }
                catch
                {
                    // Ignore folders that Windows does not allow us to enumerate.
                }
            }

            entries.Clear();
            foreach (var pair in nextEntries)
                entries[pair.Key] = pair.Value;

            return result;
        }
    }

    private static string GetIconBase64(string path)
    {
        SHFILEINFO info = new();
        IntPtr result = SHGetFileInfo(
            path, 0, ref info, (uint)Marshal.SizeOf<SHFILEINFO>(),
            SHGFI_ICON | SHGFI_LARGEICON);

        if (result == IntPtr.Zero || info.hIcon == IntPtr.Zero)
            return "";

        try
        {
            using Icon icon = Icon.FromHandle(info.hIcon);
            using Bitmap source = icon.ToBitmap();
            using Bitmap scaled = new Bitmap(32, 32);
            using (Graphics graphics = Graphics.FromImage(scaled))
            {
                graphics.Clear(Color.Transparent);
                graphics.DrawImage(source, 0, 0, 32, 32);
            }

            using MemoryStream stream = new();
            scaled.Save(stream, ImageFormat.Png);
            return Convert.ToBase64String(stream.ToArray());
        }
        catch
        {
            return "";
        }
        finally
        {
            DestroyIcon(info.hIcon);
        }
    }

    public static bool Launch(string id)
    {
        string? path;

        lock (sync)
        {
            if (!entries.TryGetValue(id, out path))
                return false;
        }

        if (string.IsNullOrWhiteSpace(path) || !File.Exists(path))
            return false;

        Process.Start(new ProcessStartInfo(path)
        {
            UseShellExecute = true
        });

        return true;
    }
}

internal static class WindowsActions
{
    [DllImport("user32.dll")]
    private static extern void keybd_event(
        byte key,
        byte scan,
        uint flags,
        UIntPtr extra);

    [DllImport("user32.dll")]
    private static extern bool LockWorkStation();

    private const uint KeyUp = 0x0002;

    private const byte VkVolumeMute = 0xAD;
    private const byte VkVolumeDown = 0xAE;
    private const byte VkVolumeUp = 0xAF;

    private const byte VkMediaNext = 0xB0;
    private const byte VkMediaPrevious = 0xB1;
    private const byte VkMediaPlayPause = 0xB3;

    private static void Press(byte key)
    {
        keybd_event(key, 0, 0, UIntPtr.Zero);
        keybd_event(key, 0, KeyUp, UIntPtr.Zero);
    }

    public static bool Volume(string action)
    {
        byte key = action.ToLowerInvariant() switch
        {
            "up" => VkVolumeUp,
            "down" => VkVolumeDown,
            "mute" => VkVolumeMute,
            _ => 0
        };

        if (key == 0)
            return false;

        Press(key);
        return true;
    }

    public static bool Media(string action)
    {
        byte key = action.ToLowerInvariant() switch
        {
            "playpause" => VkMediaPlayPause,
            "next" => VkMediaNext,
            "previous" => VkMediaPrevious,
            _ => 0
        };

        if (key == 0)
            return false;

        Press(key);
        return true;
    }

    public static bool Lock()
    {
        return LockWorkStation();
    }

    public static bool Power(string action)
    {
        string args = action.ToLowerInvariant() switch
        {
            "shutdown" => "/s /t 10",
            "restart" => "/r /t 10",
            _ => ""
        };

        if (args.Length == 0)
            return false;

        Process.Start(new ProcessStartInfo("shutdown.exe", args)
        {
            CreateNoWindow = true,
            UseShellExecute = false
        });

        return true;
    }
}