using System.Diagnostics;
using System.Drawing;
using System.Net;
using System.Net.NetworkInformation;
using System.Windows.Forms;

namespace PhonePanel.Companion;

internal sealed class MainForm : Form
{
    private readonly AppSettings settings = AppSettings.Load();
    private readonly LocalApiServer server;
    private readonly NotifyIcon tray;

    private readonly Label state = new();
    private readonly Label ipLabel = new();
    private readonly TextBox pairingBox = new();
    private readonly CheckBox powerBox = new();
    private readonly TextBox logBox = new();

    public MainForm()
    {
        Text = "PhonePanel Companion";

        Icon = Icon.ExtractAssociatedIcon(
            Application.ExecutablePath) ?? SystemIcons.Application;

        MinimumSize = new Size(650, 500);
        Size = new Size(760, 590);

        StartPosition = FormStartPosition.CenterScreen;
        BackColor = Color.FromArgb(20, 24, 32);
        ForeColor = Color.White;
        Font = new Font("Segoe UI", 9F);

        server = new LocalApiServer(settings);
        server.Log += AddLog;

        var menu = new ContextMenuStrip();

        menu.Items.Add(
            "Open PhonePanel",
            null,
            (_, _) =>
            {
                Show();
                WindowState = FormWindowState.Normal;
            });

        menu.Items.Add(
            "Start server",
            null,
            (_, _) => StartServer());

        menu.Items.Add(
            "Stop server",
            null,
            (_, _) => StopServer());

        menu.Items.Add(
            "Exit",
            null,
            (_, _) => Close());

        tray = new NotifyIcon
        {
            Icon = Icon,
            Text = "PhonePanel Companion",
            ContextMenuStrip = menu,
            Visible = true
        };

        tray.DoubleClick += (_, _) =>
        {
            Show();
            WindowState = FormWindowState.Normal;
        };

        BuildUi();

        FormClosing += (_, _) =>
        {
            tray.Visible = false;
            server.Dispose();
        };

        Shown += (_, _) => StartServer();
    }

    private void BuildUi()
    {
        var root = new TableLayoutPanel
        {
            Dock = DockStyle.Fill,
            Padding = new Padding(22),
            ColumnCount = 1,
            RowCount = 7
        };

        root.RowStyles.Add(
            new RowStyle(SizeType.Absolute, 58));

        root.RowStyles.Add(
            new RowStyle(SizeType.Absolute, 54));

        root.RowStyles.Add(
            new RowStyle(SizeType.Absolute, 42));

        root.RowStyles.Add(
            new RowStyle(SizeType.Absolute, 88));

        root.RowStyles.Add(
            new RowStyle(SizeType.Absolute, 42));

        root.RowStyles.Add(
            new RowStyle(SizeType.Percent, 100));

        root.RowStyles.Add(
            new RowStyle(SizeType.Absolute, 40));

        Controls.Add(root);

        var heading = new Label
        {
            Text = "PHONEPANEL  /  WINDOWS COMPANION",
            Dock = DockStyle.Fill,
            Font = new Font("Segoe UI Semibold", 16F),
            ForeColor = Color.FromArgb(115, 190, 255),
            TextAlign = ContentAlignment.MiddleLeft
        };

        root.Controls.Add(heading, 0, 0);

        state.Text = "Starting local server...";
        state.Dock = DockStyle.Fill;
        state.TextAlign = ContentAlignment.MiddleLeft;
        state.Font = new Font("Segoe UI Semibold", 11F);

        root.Controls.Add(state, 0, 1);

        ipLabel.Text =
            "Local network addresses: " +
            string.Join("   ", GetIPv4());

        ipLabel.Dock = DockStyle.Fill;
        ipLabel.TextAlign = ContentAlignment.MiddleLeft;

        root.Controls.Add(ipLabel, 0, 2);

        var tokenPanel = new Panel
        {
            Dock = DockStyle.Fill
        };

        var tokenCaption = new Label
        {
            Text = "8-DIGIT PHONE PAIRING CODE",
            Dock = DockStyle.Top,
            Height = 24,
            ForeColor = Color.LightGray
        };

        pairingBox.Text = settings.PairingCode;
        pairingBox.ReadOnly = true;
        pairingBox.UseSystemPasswordChar = true;
        pairingBox.Font = new Font(
            "Segoe UI",
            13F,
            FontStyle.Bold);

        pairingBox.SetBounds(0, 28, 230, 32);

        var reveal = new Button
        {
            Text = "Show",
            Left = 240,
            Top = 27,
            Width = 75,
            Height = 32
        };

        reveal.Click += (_, _) =>
        {
            pairingBox.UseSystemPasswordChar =
                !pairingBox.UseSystemPasswordChar;

            reveal.Text =
                pairingBox.UseSystemPasswordChar
                    ? "Show"
                    : "Hide";
        };

        var copy = new Button
        {
            Text = "Copy",
            Left = 320,
            Top = 27,
            Width = 75,
            Height = 32
        };

        copy.Click += (_, _) =>
        {
            Clipboard.SetText(settings.PairingCode);
            AddLog("Pairing code copied.");
        };

        var regenerate = new Button
        {
            Text = "New code",
            Left = 400,
            Top = 27,
            Width = 95,
            Height = 32
        };

        regenerate.Click += (_, _) =>
        {
            settings.RegeneratePairingCode();
            pairingBox.Text = settings.PairingCode;
            AddLog("New pairing code generated.");
        };

        tokenPanel.Controls.Add(tokenCaption);
        tokenPanel.Controls.Add(pairingBox);
        tokenPanel.Controls.Add(reveal);
        tokenPanel.Controls.Add(copy);
        tokenPanel.Controls.Add(regenerate);

        root.Controls.Add(tokenPanel, 0, 3);

        powerBox.Text =
            "Allow shutdown / restart commands from the paired phone (phone must also confirm)";

        powerBox.Checked = settings.AllowPowerCommands;
        powerBox.Dock = DockStyle.Fill;

        powerBox.CheckedChanged += (_, _) =>
        {
            settings.AllowPowerCommands = powerBox.Checked;
            settings.Save();
        };

        root.Controls.Add(powerBox, 0, 4);

        logBox.Dock = DockStyle.Fill;
        logBox.Multiline = true;
        logBox.ReadOnly = true;
        logBox.ScrollBars = ScrollBars.Vertical;
        logBox.BackColor = Color.FromArgb(12, 15, 21);
        logBox.ForeColor = Color.Gainsboro;

        root.Controls.Add(logBox, 0, 5);

        var bottom = new FlowLayoutPanel
        {
            Dock = DockStyle.Fill,
            FlowDirection = FlowDirection.LeftToRight
        };

        var openHealth = new Button
        {
            Text = "Open local test",
            Width = 130,
            Height = 30
        };

        openHealth.Click += (_, _) =>
        {
            Process.Start(
                new ProcessStartInfo(
                    $"http://127.0.0.1:{settings.Port}/api/health")
                {
                    UseShellExecute = true
                });
        };

        var stop = new Button
        {
            Text = "Stop server",
            Width = 110,
            Height = 30
        };

        stop.Click += (_, _) => StopServer();

        var start = new Button
        {
            Text = "Start server",
            Width = 110,
            Height = 30
        };

        start.Click += (_, _) => StartServer();

        bottom.Controls.Add(openHealth);
        bottom.Controls.Add(start);
        bottom.Controls.Add(stop);

        root.Controls.Add(bottom, 0, 6);
    }

    private void StartServer()
    {
        try
        {
            server.Start();

            state.Text =
                $"● Online  |  Port {settings.Port}  |  Run as Administrator";
        }
        catch (Exception ex)
        {
            state.Text = "● Server failed to start";
            AddLog(ex.Message);
        }
    }

    private void StopServer()
    {
        server.Stop();
        state.Text = "● Offline";
    }

    private void AddLog(string message)
    {
        if (IsDisposed)
            return;

        if (InvokeRequired)
        {
            BeginInvoke(
                new Action(() => AddLog(message)));

            return;
        }

        logBox.AppendText(
            $"[{DateTime.Now:HH:mm:ss}] {message}{Environment.NewLine}");
    }

    private static IEnumerable<string> GetIPv4()
    {
        return NetworkInterface
            .GetAllNetworkInterfaces()
            .Where(n =>
                n.OperationalStatus == OperationalStatus.Up)
            .SelectMany(n =>
                n.GetIPProperties().UnicastAddresses)
            .Where(a =>
                a.Address.AddressFamily ==
                    System.Net.Sockets.AddressFamily.InterNetwork &&
                !IPAddress.IsLoopback(a.Address))
            .Select(a => a.Address.ToString())
            .Distinct();
    }
}