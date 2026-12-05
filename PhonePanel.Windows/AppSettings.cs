using System.Security.Cryptography;
using System.Text.Json;

namespace PhonePanel.Companion;

internal sealed class AppSettings
{
    public int Port { get; set; } = 8765;

    public string Token { get; set; } =
        Convert.ToBase64String(RandomNumberGenerator.GetBytes(32));

    public string PairingCode { get; set; } = CreatePairingCode();

    public bool AllowPowerCommands { get; set; } = false;

    private static string Folder =>
        Path.Combine(
            Environment.GetFolderPath(Environment.SpecialFolder.CommonApplicationData),
            "PhonePanel");

    private static string FilePath => Path.Combine(Folder, "settings.json");

    private static string CreatePairingCode()
    {
        return RandomNumberGenerator.GetInt32(10000000, 100000000).ToString();
    }

    public void RegeneratePairingCode()
    {
        PairingCode = CreatePairingCode();
        Save();
    }

    public static AppSettings Load()
    {
        try
        {
            Directory.CreateDirectory(Folder);

            if (File.Exists(FilePath))
            {
                var loaded = JsonSerializer.Deserialize<AppSettings>(
                    File.ReadAllText(FilePath));

                if (loaded != null &&
                    loaded.Port is > 1024 and < 65536 &&
                    !string.IsNullOrWhiteSpace(loaded.Token))
                {
                    if (string.IsNullOrWhiteSpace(loaded.PairingCode) ||
                        loaded.PairingCode.Length != 8 ||
                        !loaded.PairingCode.All(char.IsDigit))
                    {
                        loaded.PairingCode = CreatePairingCode();
                        loaded.Save();
                    }

                    return loaded;
                }
            }
        }
        catch
        {
        }

        var settings = new AppSettings();
        settings.Save();
        return settings;
    }

    public void Save()
    {
        Directory.CreateDirectory(Folder);

        File.WriteAllText(
            FilePath,
            JsonSerializer.Serialize(
                this,
                new JsonSerializerOptions
                {
                    WriteIndented = true
                }));
    }
}