package com.phonepanel;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.AsyncTask;
import android.os.Handler;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.util.Base64;
import android.content.SharedPreferences;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.HorizontalScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;

import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {

    private static final int BG = Color.rgb(10, 14, 22);
    private static final int PANEL = Color.rgb(23, 30, 43);
    private static final int PANEL2 = Color.rgb(30, 39, 54);
    private static final int TEXT = Color.rgb(239, 244, 250);
    private static final int MUTED = Color.rgb(145, 159, 178);
    private static final int ACCENT = Color.rgb(38, 207, 190);
    private static final int BLUE = Color.rgb(83, 153, 255);
    private static final int PURPLE = Color.rgb(174, 133, 255);
    private static final int ORANGE = Color.rgb(255, 174, 93);

    private SharedPreferences prefs;
    private LinearLayout root;
    private LinearLayout content;
    private LinearLayout nav;
      private final LinearLayout[] navItems = new LinearLayout[4];
      private final IconView[] navIcons = new IconView[4];
      private final TextView[] navLabels = new TextView[4];

    private TextView connectionLabel;
    private TextView cpuValue;
    private TextView ramValue;
    private TextView gpuValue;
    private TextView processStatus;

    private LinearLayout processStrip;
    private LinearLayout hardwareList;
    private LinearLayout shortcutsList;
    private JSONArray availableShortcuts = new JSONArray();
    private final Set<String> selectedShortcutIds = new HashSet<String>();
    private JSONObject shortcutAliases = new JSONObject();
    private boolean shortcutsLoading = false;

    private final Handler handler = new Handler();
    private boolean polling = false;
    private boolean requestRunning = false;
    private boolean compact = true;
    private int currentTab = 0;

    private final Runnable pollRunnable = new Runnable() {
        @Override
        public void run() {
            if (!polling)
                return;

            refreshData();
            handler.postDelayed(this, 3000);
        }
    };

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        prefs = getSharedPreferences("phonepanel", MODE_PRIVATE);

        int w = (int) (getResources().getDisplayMetrics().widthPixels /
                getResources().getDisplayMetrics().density);
        int h = (int) (getResources().getDisplayMetrics().heightPixels /
                getResources().getDisplayMetrics().density);

        compact = w > h || h < 430;

        buildShell();
        showTab(0);
    }

    @Override
    protected void onResume() {
        super.onResume();
        polling = true;
        handler.removeCallbacks(pollRunnable);
        handler.post(pollRunnable);
    }

    @Override
    protected void onPause() {
        polling = false;
        handler.removeCallbacks(pollRunnable);
        super.onPause();
    }

    private void buildShell() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(13), dp(4), dp(13), dp(4));

        TextView brand = text("PHONEPANEL", 17, TEXT, true);
        header.addView(brand, new LinearLayout.LayoutParams(0, dp(36), 1));

        connectionLabel = text("● OFFLINE", 10, ORANGE, true);
        header.addView(connectionLabel);

        IconView settings = new IconView(this, "GEAR", ACCENT, dp(22));
        header.addView(settings, new LinearLayout.LayoutParams(dp(30), dp(30)));
        settings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSettings();
            }
        });

        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(10), dp(4), dp(10), dp(10));

        scroll.addView(content);

        root.addView(scroll, new LinearLayout.LayoutParams(
                -1, 0, 1));

        nav = new LinearLayout(this);
        nav.setGravity(Gravity.CENTER);
        nav.setBackgroundColor(Color.rgb(16, 22, 32));
        nav.setPadding(dp(4), dp(3), dp(4), dp(3));

            String[] labels = {"Home", "Hardware", "Shortcuts", "Controls"};
            String[] icons = {"HOME", "CHIP", "BOLT", "SLIDERS"};

            for (int i = 0; i < labels.length; i++) {
                final int index = i;

                LinearLayout item = new LinearLayout(this);
                item.setOrientation(LinearLayout.VERTICAL);
                item.setGravity(Gravity.CENTER);
                item.setPadding(dp(2), dp(3), dp(2), dp(3));

                IconView icon = new IconView(this, icons[i], MUTED, dp(21));
                TextView label = text(labels[i], 9, MUTED, true);

                item.addView(icon, new LinearLayout.LayoutParams(dp(25), dp(23)));
                item.addView(label);

                navItems[i] = item;
                navIcons[i] = icon;
                navLabels[i] = label;

                nav.addView(item, new LinearLayout.LayoutParams(0, dp(45), 1));

                item.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                       showTab(index);
                    }
               });
           }

        root.addView(nav);
        setContentView(root);
    }

    private void showTab(int tab) {
        currentTab = tab;
        content.removeAllViews();

        if (tab == 0)
            homePage();
        else if (tab == 1)
            hardwarePage();
        else if (tab == 2)
            shortcutsPage();
        else
            controlsPage();

        if (tab == 0 || tab == 1)
            refreshData();
        else if (tab == 2)
            loadShortcuts();
        for (int i = 0; i < navItems.length; i++) {
            int color = (i == tab) ? ACCENT : MUTED;

            if (navIcons[i] != null)
                navIcons[i].setIconColor(color);

            if (navLabels[i] != null)
                navLabels[i].setTextColor(color);
        }
    }

    // ---------------------------------------------------------
    // HOME / PROCESS TASKBAR
    // ---------------------------------------------------------

    private void homePage() {
        heading("SYSTEM OVERVIEW", "Your PC at a glance");

        LinearLayout connectionCard = card();
        connectionCard.addView(text(
                "Windows companion connection",
                13, TEXT, true));

        connectionCard.addView(text(
                "Phone and PC must be connected to the same local network.",
                10, MUTED, false));

        Button connect = actionButton("CONNECTION SETTINGS", ACCENT);
        connectionCard.addView(connect);
        connect.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSettings();
            }
        });
        content.addView(connectionCard);

        LinearLayout metrics = new LinearLayout(this);
        metrics.setOrientation(LinearLayout.HORIZONTAL);

        cpuValue = text("--", 24, ACCENT, true);
        ramValue = text("--", 24, PURPLE, true);
        gpuValue = text("--", 24, BLUE, true);

        metrics.addView(metric("CPU", cpuValue, "Usage"), metricLp());
        metrics.addView(metric("RAM", ramValue, "Memory"), metricLp());
        metrics.addView(metric("GPU", gpuValue, "Usage"), metricLp());

        content.addView(metrics);

        heading("RUNNING APPS", "Per-process CPU and RAM consumption");

        LinearLayout processCard = card();

        processStatus = text("Waiting for process data...", 10, MUTED, false);
        processCard.addView(processStatus);

        HorizontalScrollView horizontal = new HorizontalScrollView(this);
        horizontal.setHorizontalScrollBarEnabled(true);

        processStrip = new LinearLayout(this);
        processStrip.setOrientation(LinearLayout.HORIZONTAL);
        processStrip.setPadding(0, dp(5), 0, dp(2));

        horizontal.addView(processStrip);
        processCard.addView(horizontal);

        content.addView(processCard);

        heading("CONNECTION", "Automatic reconnection is enabled");
        addInfoCard("Local connection", "Uses your saved PC address and session token.");
    }

    private LinearLayout processCard(String name, double cpu, double ram) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setPadding(dp(10), dp(8), dp(10), dp(8));
        item.setBackgroundDrawable(round(PANEL2, 10));

        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(dp(145), dp(91));
        lp.rightMargin = dp(7);
        item.setLayoutParams(lp);

        String shortName = name;
        if (shortName.length() > 17)
            shortName = shortName.substring(0, 16) + "…";

        item.addView(text(shortName, 11, TEXT, true));
        item.addView(text("CPU  " + format(cpu) + "%", 10, ACCENT, true));
        item.addView(text("RAM  " + format(ram) + " MB", 10, PURPLE, true));

        return item;
    }

    private void updateProcesses(JSONArray processes) {
        if (processStrip == null)
            return;

        processStrip.removeAllViews();

        if (processes == null || processes.length() == 0) {
            processStatus.setText("No process information received.");
            return;
        }

        ArrayList<JSONObject> items = new ArrayList<JSONObject>();

        for (int i = 0; i < processes.length(); i++) {
            JSONObject p = processes.optJSONObject(i);
            if (p != null)
                items.add(p);
        }

        Collections.sort(items, new Comparator<JSONObject>() {
            @Override
            public int compare(JSONObject a, JSONObject b) {
                return Double.compare(
                        b.optDouble("cpuPercent", 0),
                        a.optDouble("cpuPercent", 0));
            }
        });

        int count = Math.min(items.size(), 12);

        for (int i = 0; i < count; i++) {
            JSONObject p = items.get(i);

            String name = p.optString("name", "Process");
            double cpu = p.optDouble("cpuPercent", 0);
            double ram = p.optDouble("ramMb", 0);

            processStrip.addView(processCard(name, cpu, ram));
        }

        processStatus.setText(
                "Showing " + count + " processes · sorted by CPU usage");
    }

    // ---------------------------------------------------------
    // HARDWARE
    // ---------------------------------------------------------

    private void hardwarePage() {
        heading("HARDWARE", "Live overview · actual values from Windows");
        hardwareList = new LinearLayout(this);
        hardwareList.setOrientation(LinearLayout.VERTICAL);
        content.addView(hardwareList);
        addInfoCard("Waiting for telemetry", "Values appear when the Windows companion responds.");
    }

    private void renderHardware(JSONObject result) {
        if (hardwareList == null || currentTab != 1)
            return;

        hardwareList.removeAllViews();
        JSONObject m = result.optJSONObject("metrics");
        JSONObject memory = result.optJSONObject("memory");

        String cpuTemp = metric(m, "cpuTempC", " °C");
        String gpuTemp = metric(m, "gpuTempC", " °C");
        String cpuUse = metric(m, "cpuUsagePercent", "%");
        String gpuUse = metric(m, "gpuUsagePercent", "%");
        String cpuClock = metric(m, "cpuClockMhz", " MHz");
        String gpuClock = metric(m, "gpuClockMhz", " MHz");

        double ramUsed = memory == null ? 0 : memory.optDouble("usedMb", 0);
        double ramTotal = memory == null ? 0 : memory.optDouble("totalMb", 0);
        String ramText = ramTotal > 0
                ? format(ramUsed / 1024.0) + " / " + format(ramTotal / 1024.0) + " GB"
                : "-- / -- GB";

        String vramUsed = metric(m, "vramUsedGb", " GB");
        String vramTotal = metric(m, "vramTotalGb", " GB");
        String vramText = (vramUsed.equals("--") || vramTotal.equals("--"))
                ? "-- / -- GB" : vramUsed + " / " + vramTotal;

        LinearLayout row1 = hardwareRow();
        row1.addView(hardwareMetric("CPU TEMP", cpuTemp, "Usage: " + cpuUse + "   Clock: " + cpuClock, ACCENT), hardwareWeight());
        row1.addView(hardwareMetric("GPU TEMP", gpuTemp, "Usage: " + gpuUse + "   Clock: " + gpuClock, BLUE), hardwareWeight());
        hardwareList.addView(row1);

        LinearLayout row2 = hardwareRow();
        row2.addView(hardwareMetric("RAM", ramText, "Used / Total", PURPLE), hardwareWeight());
        row2.addView(hardwareMetric("VRAM", vramText, "Used / Total", ORANGE), hardwareWeight());
        hardwareList.addView(row2);

        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        stats.setGravity(Gravity.CENTER_VERTICAL);
        stats.setPadding(dp(4), dp(6), dp(4), dp(6));
        stats.setBackgroundDrawable(round(PANEL, 10));

        stats.addView(smallHardwareMetric("CPU PWR", metric(m, "cpuPowerW", "W")), hardwareWeight());
        stats.addView(smallHardwareMetric("GPU PWR", metric(m, "gpuPowerW", "W")), hardwareWeight());
        stats.addView(smallHardwareMetric("FAN", metric(m, "fanRpm", "RPM")), hardwareWeight());
        stats.addView(smallHardwareMetric("GPU FAN", metric(m, "gpuFanRpm", "RPM")), hardwareWeight());
        stats.addView(smallHardwareMetric("FPS", metric(m, "fps", "")), hardwareWeight());

        long uptime = result.optLong("uptimeSeconds", 0);
        stats.addView(smallHardwareMetric("UPTIME", uptime > 0 ? formatUptime(uptime) : "--"), hardwareWeight());
        LinearLayout.LayoutParams statsLp = new LinearLayout.LayoutParams(-1, -2);
        statsLp.topMargin = dp(5);
        hardwareList.addView(stats, statsLp);

        TextView note = text(
                "Only values reported by Windows and supported hardware sensors are shown. Unsupported readings stay blank.",
                10, MUTED, false);
        note.setPadding(dp(3), dp(8), dp(3), dp(4));
        hardwareList.addView(note);
    }

    private LinearLayout hardwareRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        return row;
    }

    private LinearLayout.LayoutParams hardwareWeight() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.setMargins(dp(3), dp(3), dp(3), dp(3));
        return lp;
    }

    private LinearLayout hardwareMetric(String title, String value, String detail, int color) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(7), dp(6), dp(6), dp(6));
        card.setBackgroundDrawable(round(PANEL, 11));
        card.addView(text(title, 10, color, true));
        TextView v = text(value, 19, TEXT, true);
        v.setPadding(0, dp(2), 0, dp(1));
        card.addView(v);
        card.addView(text(detail, 8, MUTED, false));
        return card;
    }

    private LinearLayout smallHardwareMetric(String title, String value) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(1), 0, dp(1), 0);

        TextView t = text(title, 7, MUTED, true);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        box.addView(t, new LinearLayout.LayoutParams(-1, -2));

        TextView v = text(value, 8, TEXT, true);
        v.setGravity(Gravity.CENTER);
        v.setSingleLine(true);
        box.addView(v, new LinearLayout.LayoutParams(-1, -2));
        return box;
    }

    private String metric(JSONObject metrics, String key, String suffix) {
        if (metrics == null || !metrics.has(key) || metrics.isNull(key))
            return "--";
        double value = metrics.optDouble(key, Double.NaN);
        if (Double.isNaN(value) || Double.isInfinite(value))
            return "--";
        return format(value) + suffix;
    }

    private String formatUptime(long seconds) {
        long days = seconds / 86400;
        long hours = (seconds % 86400) / 3600;
        long minutes = (seconds % 3600) / 60;
        if (days > 0)
            return days + "d " + hours + "h";
        if (hours > 0)
            return hours + "h " + minutes + "m";
        return minutes + "m";
    }

    // ---------------------------------------------------------
    // SHORTCUTS
    // ---------------------------------------------------------

    private void shortcutsPage() {
        heading("SHORTCUTS", "Choose only the PC apps you want here");

        Button manage = actionButton("✚  MANAGE SHORTCUTS", BLUE);
        content.addView(manage);
        manage.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (availableShortcuts.length() == 0)
                    loadShortcuts();
                else
                    showShortcutManager();
            }
        });

        Button reload = actionButton("↻  REFRESH WINDOWS APP LIST", PANEL2);
        content.addView(reload);
        reload.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (shortcutsLoading) {
                    toast("The app list is already refreshing");
                    return;
                }
                availableShortcuts = new JSONArray();
                selectedShortcutIds.clear();
                if (shortcutsList != null) {
                    shortcutsList.removeAllViews();
                    shortcutsList.addView(text("Refreshing Windows app list…", 10, MUTED, false));
                }
                loadShortcuts();
            }
        });

        shortcutsList = new LinearLayout(this);
        shortcutsList.setOrientation(LinearLayout.VERTICAL);
        content.addView(shortcutsList);
        // showTab() performs the initial fetch; keeping it here as well caused
        // two concurrent catalog refreshes and could invalidate shortcut IDs.
    }

    private void loadShortcuts() {
        if (shortcutsList == null || shortcutsLoading)
            return;

        shortcutsLoading = true;
        shortcutsList.removeAllViews();
        shortcutsList.addView(text("Loading Windows applications…", 10, MUTED, false));

        apiGet("/api/shortcuts", new ApiCallback() {
            @Override
            public void success(JSONObject result) {
                shortcutsLoading = false;
                if (currentTab != 2 || shortcutsList == null)
                    return;

                JSONArray array = result.optJSONArray("items");
                if (array == null)
                    array = result.optJSONArray("result");

                if (array == null) {
                    addInfoCard("Shortcuts", "Windows did not return an app list.");
                    return;
                }

                availableShortcuts = array;
                loadShortcutPreferences();
                renderSelectedShortcuts();

                if (selectedShortcutIds.size() == 0)
                    addInfoCard("No shortcuts selected", "Tap MANAGE SHORTCUTS to choose the apps you want.");
            }

            @Override
            public void failure(String message) {
                shortcutsLoading = false;
                if (currentTab == 2 && shortcutsList != null) {
                    shortcutsList.removeAllViews();
                    shortcutsList.addView(text("Cannot load shortcuts: " + message, 10, ORANGE, false));
                }
            }
        });
    }

    private void loadShortcutPreferences() {
        selectedShortcutIds.clear();
        String saved = prefs.getString("selected_shortcuts", "");
        if (saved.length() > 0) {
            String[] ids = saved.split("\\n");
            for (String id : ids)
                if (id.trim().length() > 0)
                    selectedShortcutIds.add(id.trim());
        }

        try {
            shortcutAliases = new JSONObject(prefs.getString("shortcut_aliases", "{}"));
        } catch (Exception ex) {
            shortcutAliases = new JSONObject();
        }
    }

    private void saveShortcutPreferences() {
        StringBuilder ids = new StringBuilder();
        for (String id : selectedShortcutIds) {
            if (ids.length() > 0)
                ids.append('\n');
            ids.append(id);
        }
        prefs.edit()
                .putString("selected_shortcuts", ids.toString())
                .putString("shortcut_aliases", shortcutAliases.toString())
                .commit();
    }

    private String shortcutLabel(JSONObject shortcut) {
        String id = shortcut.optString("id", "");
        String alias = shortcutAliases.optString(id, "");
        return alias.length() == 0 ? shortcut.optString("name", "Application") : alias;
    }

    private void renderSelectedShortcuts() {
        if (shortcutsList == null)
            return;
        shortcutsList.removeAllViews();

        for (int i = 0; i < availableShortcuts.length(); i++) {
            final JSONObject shortcut = availableShortcuts.optJSONObject(i);
            if (shortcut == null)
                continue;

            final String id = shortcut.optString("id", "");
            if (!selectedShortcutIds.contains(id))
                continue;

            final String label = shortcutLabel(shortcut);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);

            Button launch = actionButton(label, PANEL2);
            launch.setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
            launch.setCompoundDrawablePadding(dp(9));
            String iconData = shortcut.optString("iconBase64", "");
            if (iconData.length() > 0) {
                try {
                    byte[] iconBytes = Base64.decode(iconData, Base64.DEFAULT);
                    android.graphics.Bitmap bitmap = BitmapFactory.decodeByteArray(iconBytes, 0, iconBytes.length);
                    if (bitmap != null) {
                        BitmapDrawable iconDrawable = new BitmapDrawable(getResources(), bitmap);
                        iconDrawable.setBounds(0, 0, dp(26), dp(26));
                        launch.setCompoundDrawables(iconDrawable, null, null, null);
                    }
                } catch (Exception ignored) {
                    // Keep the shortcut usable even if its optional icon cannot be decoded.
                }
            }
            row.addView(launch, new LinearLayout.LayoutParams(0, dp(42), 1));
            launch.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    try {
                        JSONObject body = new JSONObject();
                        body.put("id", id);
                        apiPost("/api/launch", body, new ApiCallback() {
                            @Override
                            public void success(JSONObject response) {
                                toast(response.optBoolean("success", true)
                                        ? "Launch command sent" : "Windows rejected the launch");
                            }

                            @Override
                            public void failure(String message) {
                                toast(message);
                            }
                        });
                    } catch (Exception ex) {
                        toast(ex.getMessage());
                    }
                }
            });

            Button edit = smallButton("✎");
            row.addView(edit, new LinearLayout.LayoutParams(dp(48), dp(42)));
            edit.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    editShortcutLabel(id, shortcut.optString("name", "Application"));
                }
            });

            shortcutsList.addView(row);
        }
    }

    private void showShortcutManager() {
        final Set<String> temporary = new HashSet<String>(selectedShortcutIds);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(12), dp(6), dp(12), dp(6));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.addView(list);

        for (int i = 0; i < availableShortcuts.length(); i++) {
            final JSONObject shortcut = availableShortcuts.optJSONObject(i);
            if (shortcut == null)
                continue;

            final String id = shortcut.optString("id", "");
            final String originalName = shortcut.optString("name", "Application");

            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            line.setGravity(Gravity.CENTER_VERTICAL);

            CheckBox check = new CheckBox(this);
            check.setText(shortcutLabel(shortcut));
            check.setTextColor(TEXT);
            check.setTextSize(12);
            String managerIcon = shortcut.optString("iconBase64", "");
            if (managerIcon.length() > 0) {
                try {
                    byte[] iconBytes = Base64.decode(managerIcon, Base64.DEFAULT);
                    android.graphics.Bitmap bitmap = BitmapFactory.decodeByteArray(iconBytes, 0, iconBytes.length);
                    if (bitmap != null) {
                        BitmapDrawable drawable = new BitmapDrawable(getResources(), bitmap);
                        drawable.setBounds(0, 0, dp(22), dp(22));
                        check.setCompoundDrawables(drawable, null, null, null);
                        check.setCompoundDrawablePadding(dp(6));
                    }
                } catch (Exception ignored) { }
            }
            check.setChecked(temporary.contains(id));
            line.addView(check, new LinearLayout.LayoutParams(0, dp(46), 1));

            check.setOnCheckedChangeListener((buttonView, checked) -> {
                if (checked)
                    temporary.add(id);
                else
                    temporary.remove(id);
            });

            Button rename = smallButton("✎");
            line.addView(rename, new LinearLayout.LayoutParams(dp(48), dp(40)));
            rename.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    editShortcutLabel(id, originalName);
                    check.setText(shortcutLabel(shortcut));
                }
            });

            list.addView(line);
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Select your shortcuts")
                .setView(scroll)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(new android.content.DialogInterface.OnShowListener() {
            @Override
            public void onShow(android.content.DialogInterface d) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        selectedShortcutIds.clear();
                        selectedShortcutIds.addAll(temporary);
                        saveShortcutPreferences();
                        dialog.dismiss();
                        renderSelectedShortcuts();
                        if (selectedShortcutIds.size() == 0)
                            addInfoCard("No shortcuts selected", "Use MANAGE SHORTCUTS whenever you want to add apps.");
                    }
                });
            }
        });
        dialog.show();
    }

    private void editShortcutLabel(final String id, String currentName) {
        final EditText edit = input("Shortcut display name", shortcutAliases.optString(id, currentName),
                InputType.TYPE_CLASS_TEXT);
        new AlertDialog.Builder(this)
                .setTitle("Edit shortcut name")
                .setView(edit)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {
                    String value = edit.getText().toString().trim();
                    try {
                        if (value.length() == 0)
                            shortcutAliases.remove(id);
                        else
                            shortcutAliases.put(id, value);
                        saveShortcutPreferences();
                        renderSelectedShortcuts();
                    } catch (Exception ex) {
                        toast(ex.getMessage());
                    }
                })
                .show();
    }

    // ---------------------------------------------------------
    // CONTROLS
    // ---------------------------------------------------------

    private void controlsPage() {
        heading("CONTROLS", "Remote controls for your PC");

        addInfoCard("Volume", "Change the PC volume.");
        addButtonAction("VOLUME UP", "/api/volume", "up");
        addButtonAction("VOLUME DOWN", "/api/volume", "down");
        addButtonAction("MUTE / UNMUTE", "/api/volume", "mute");

        heading("MEDIA", "Media player controls");
        addButtonAction("PLAY / PAUSE", "/api/media", "playpause");
        addButtonAction("NEXT TRACK", "/api/media", "next");
        addButtonAction("PREVIOUS TRACK", "/api/media", "previous");

        heading("POWER", "Power actions require confirmation");
        Button lock = actionButton("LOCK WINDOWS", PANEL2);
        content.addView(lock);
        lock.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                apiPost("/api/lock", new JSONObject(), basicCallback());
            }
        });

        addPowerButton("RESTART PC", "restart");
        addPowerButton("SHUT DOWN PC", "shutdown");

        addInfoCard(
                "Power safety",
                "Shutdown and restart are also disabled in Windows unless AllowPowerCommands is enabled in the Windows settings.");
    }

    private void addButtonAction(String title, String endpoint, String action) {
        Button b = actionButton(title, PANEL2);
        content.addView(b);

        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    JSONObject body = new JSONObject();
                    body.put("action", action);
                    apiPost(endpoint, body, basicCallback());
                } catch (Exception ex) {
                    toast(ex.getMessage());
                }
            }
        });
    }

    private void addPowerButton(String title, final String action) {
        Button b = actionButton(title, ORANGE);
        content.addView(b);

        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Confirm " + action)
                        .setMessage("Are you sure you want to " + action +
                                " the Windows PC?")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Confirm", (dialog, which) -> {
                            try {
                                JSONObject body = new JSONObject();
                                body.put("action", action);
                                body.put("confirmed", true);
                                apiPost("/api/power", body, basicCallback());
                            } catch (Exception ex) {
                                toast(ex.getMessage());
                            }
                        })
                        .show();
            }
        });
    }

    private ApiCallback basicCallback() {
        return new ApiCallback() {
            @Override
            public void success(JSONObject result) {
                toast(result.optBoolean("success", true)
                        ? "Command sent"
                        : "Command was not accepted");
            }

            @Override
            public void failure(String message) {
                toast(message);
            }
        };
    }

    // ---------------------------------------------------------
    // AUTOMATIC CONNECTION AND LIVE DATA
    // ---------------------------------------------------------

    private void refreshData() {
        if (requestRunning)
            return;

        String host = prefs.getString("ip", "");
        String port = prefs.getString("port", "8765");
        String token = prefs.getString("token", "");

        if (host.length() == 0 || token.length() == 0) {
            setConnection(false);
            return;
        }

        requestRunning = true;

        new AsyncTask<Void, Void, JSONObject>() {
            private boolean connected = false;

            @Override
            protected JSONObject doInBackground(Void... params) {
                try {
                    JSONObject status = requestJson(
                            "GET",
                            "/api/status",
                            null);

                    connected = status != null;
                    if (!connected)
                        return null;

                    JSONObject processes = requestJson(
                            "GET",
                            "/api/processes",
                            null);

                    if (processes != null) {
                        JSONArray list = processes.optJSONArray("processes");
                        if (list != null)
                            status.put("_processes", list);
                    }

                    return status;
                } catch (Exception ex) {
                    return null;
                }
            }

            @Override
            protected void onPostExecute(JSONObject result) {
                requestRunning = false;

                setConnection(result != null);

                if (result == null)
                    return;

                if (cpuValue != null) {
                    JSONObject metrics = result.optJSONObject("metrics");
                    String cpu = metric(metrics, "cpuUsagePercent", "%");
                    String gpu = metric(metrics, "gpuUsagePercent", "%");

                    cpuValue.setText(cpu);
                    gpuValue.setText(gpu);
                }

                if (ramValue != null) {
                    JSONObject memory = result.optJSONObject("memory");
                    if (memory != null)
                        ramValue.setText(format(
                                memory.optDouble("usagePercent", 0)) + "%");
                }

                JSONArray processes = result.optJSONArray("_processes");
                if (processes != null)
                    updateProcesses(processes);

                if (currentTab == 1)
                    renderHardware(result);
            }
        }.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
    }

    private void setConnection(boolean connected) {
        if (connectionLabel == null)
            return;

        connectionLabel.setText(connected ? "● CONNECTED" : "● OFFLINE");
        connectionLabel.setTextColor(connected ? ACCENT : ORANGE);
    }

    // ---------------------------------------------------------
    // HTTP HELPERS
    // ---------------------------------------------------------

    private interface ApiCallback {
        void success(JSONObject result);
        void failure(String message);
    }

    private JSONObject requestJson(
            String method,
            String path,
            JSONObject body) throws Exception {

        String host = prefs.getString("ip", "");
        String port = prefs.getString("port", "8765");
        String token = prefs.getString("token", "");

        URL url = new URL("http://" + host + ":" + port + path);
        HttpURLConnection connection =
                (HttpURLConnection) url.openConnection();

        connection.setRequestMethod(method);
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(5000);
        connection.setRequestProperty("Authorization", "Bearer " + token);
        connection.setRequestProperty("Accept", "application/json");

        if (body != null) {
            connection.setDoOutput(true);
            connection.setRequestProperty(
                    "Content-Type",
                    "application/json; charset=utf-8");

            OutputStream out = connection.getOutputStream();
            out.write(body.toString().getBytes("UTF-8"));
            out.flush();
            out.close();
        }

        int code = connection.getResponseCode();

        InputStream stream = code >= 200 && code < 300
                ? connection.getInputStream()
                : connection.getErrorStream();

        String response = readStream(stream);
        connection.disconnect();

        if (code < 200 || code >= 300)
            throw new Exception("HTTP " + code + ": " + response);

        if (response.trim().startsWith("["))
            return new JSONObject().put("items", new JSONArray(response));

        return new JSONObject(response);
    }

    private String readStream(InputStream stream) throws Exception {
        if (stream == null)
            return "";

        BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, "UTF-8"));

        StringBuilder builder = new StringBuilder();
        String line;

        while ((line = reader.readLine()) != null)
            builder.append(line);

        reader.close();
        return builder.toString();
    }

    private void apiGet(String path, ApiCallback callback) {
        new AsyncTask<Void, Void, JSONObject>() {
            String error;

            @Override
            protected JSONObject doInBackground(Void... params) {
                try {
                    return requestJson("GET", path, null);
                } catch (Exception ex) {
                    error = ex.getMessage();
                    return null;
                }
            }

            @Override
            protected void onPostExecute(JSONObject result) {
                if (result != null)
                    callback.success(result);
                else
                    callback.failure(error == null ? "Connection failed" : error);
            }
        }.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
    }

    private void apiPost(
            String path,
            JSONObject body,
            ApiCallback callback) {

        new AsyncTask<Void, Void, JSONObject>() {
            String error;

            @Override
            protected JSONObject doInBackground(Void... params) {
                try {
                    return requestJson("POST", path, body);
                } catch (Exception ex) {
                    error = ex.getMessage();
                    return null;
                }
            }

            @Override
            protected void onPostExecute(JSONObject result) {
                if (result != null)
                    callback.success(result);
                else
                    callback.failure(error == null ? "Request failed" : error);
            }
        }.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
    }

    // ---------------------------------------------------------
    // PAIRING AND SETTINGS
    // ---------------------------------------------------------

    private void showSettings() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(15), dp(5), dp(15), 0);
        box.setBackgroundColor(PANEL);

        final EditText ip = input(
                "PC IP address",
                prefs.getString("ip", ""),
                InputType.TYPE_CLASS_TEXT);

        final EditText port = input(
                "Port",
                prefs.getString("port", "8765"),
                InputType.TYPE_CLASS_NUMBER);

        final EditText code = input(
                "8-digit pairing code",
                "",
                InputType.TYPE_CLASS_NUMBER);

        box.addView(text("PC IP ADDRESS", 10, MUTED, true));
        box.addView(ip);
        box.addView(text("PORT", 10, MUTED, true));
        box.addView(port);
        box.addView(text("PAIRING CODE (ONLY NEEDED FOR FIRST PAIRING)", 10, MUTED, true));
        box.addView(code);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Connection settings")
                .setView(box)
                .setPositiveButton("Connect", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(new android.content.DialogInterface.OnShowListener() {
            @Override
            public void onShow(android.content.DialogInterface d) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                String host = ip.getText().toString().trim();
                                String portText = port.getText().toString().trim();
                                String pairingCode = code.getText().toString().trim();

                                if (host.length() == 0 || portText.length() == 0) {
                                    toast("Enter PC address and port");
                                    return;
                                }

                                int portNumber;

                                try {
                                    portNumber = Integer.parseInt(portText);
                                    if (portNumber < 1 || portNumber > 65535)
                                        throw new Exception();
                                } catch (Exception ex) {
                                    toast("Invalid port");
                                    return;
                                }

                                prefs.edit()
                                        .putString("ip", host)
                                        .putString("port", portText)
                                        .commit();

                                if (pairingCode.length() == 0 &&
                                        prefs.getString("token", "").length() > 0) {
                                    dialog.dismiss();
                                    refreshData();
                                    return;
                                }

                                if (!pairingCode.matches("[0-9]{8}")) {
                                    toast("Enter the 8-digit pairing code");
                                    return;
                                }

                                pair(host, portNumber, pairingCode, dialog);
                            }
                        });
            }
        });

        dialog.show();
    }

    private void pair(
            final String host,
            final int port,
            final String code,
            final AlertDialog dialog) {

        new AsyncTask<Void, Void, String>() {
            String newToken;

            @Override
            protected String doInBackground(Void... params) {
                HttpURLConnection connection = null;

                try {
                    URL url = new URL("http://" + host + ":" + port + "/api/pair");
                    connection = (HttpURLConnection) url.openConnection();

                    connection.setRequestMethod("POST");
                    connection.setConnectTimeout(6000);
                    connection.setReadTimeout(6000);
                    connection.setDoOutput(true);
                    connection.setRequestProperty(
                            "Content-Type",
                            "application/json; charset=utf-8");

                    JSONObject body = new JSONObject();
                    body.put("code", code);

                    OutputStream out = connection.getOutputStream();
                    out.write(body.toString().getBytes("UTF-8"));
                    out.flush();
                    out.close();

                    int response = connection.getResponseCode();
                    InputStream stream = response >= 200 && response < 300
                            ? connection.getInputStream()
                            : connection.getErrorStream();

                    String resultText = readStream(stream);
                    connection.disconnect();
                    connection = null;

                    if (response != 200)
                        return "Pairing failed: HTTP " + response;

                    JSONObject result = new JSONObject(resultText);
                    newToken = result.optString("token", "");

                    if (newToken.length() == 0)
                        return "Windows did not return a session token";

                    return null;
                } catch (Exception ex) {
                    return ex.getMessage();
                } finally {
                    if (connection != null)
                        connection.disconnect();
                }
            }

            @Override
            protected void onPostExecute(String error) {
                if (error != null) {
                    toast(error);
                    return;
                }

                prefs.edit().putString("token", newToken).commit();
                dialog.dismiss();
                setConnection(true);
                toast("PhonePanel paired successfully");
                refreshData();
            }
        }.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR);
    }

    // ---------------------------------------------------------
    // UI HELPERS
    // ---------------------------------------------------------

    private void heading(String title, String subtitle) {
        TextView t = text(title, 11, ACCENT, true);
        t.setPadding(0, dp(8), 0, dp(2));
        content.addView(t);

        TextView s = text(subtitle, 17, TEXT, true);
        s.setPadding(0, 0, 0, dp(6));
        content.addView(s);
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(11), dp(9), dp(11), dp(9));
        c.setBackgroundDrawable(round(PANEL, 12));

        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(7);
        c.setLayoutParams(lp);

        return c;
    }

    private void addInfoCard(String title, String detail) {
        LinearLayout c = card();
        c.addView(text(title, 12, TEXT, true));
        c.addView(text(detail, 10, MUTED, false));
        content.addView(c);
    }

    private LinearLayout metric(String title, TextView value, String detail) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(9), dp(8), dp(5), dp(8));
        c.setBackgroundDrawable(round(PANEL, 10));

        c.addView(text(title, 10, MUTED, true));
        c.addView(value);
        c.addView(text(detail, 9, MUTED, false));

        return c;
    }

    private LinearLayout.LayoutParams metricLp() {
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(0, dp(82), 1);
        lp.leftMargin = dp(3);
        lp.rightMargin = dp(3);
        return lp;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setTypeface(Typeface.create("serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold)
            t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private Button actionButton(String title, int color) {
        Button b = new Button(this);
        b.setText(title);
        b.setTextSize(10);
        b.setTextColor(TEXT);
        b.setAllCaps(false);
        b.setBackgroundDrawable(round(color, 9));

        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(-1, dp(38));
        lp.topMargin = dp(4);
        lp.bottomMargin = dp(4);
        b.setLayoutParams(lp);

        return b;
    }

    private Button smallButton(String title) {
        Button b = new Button(this);
        b.setText(title);
        b.setTextSize(10);
        b.setTextColor(TEXT);
        b.setAllCaps(false);
        b.setBackgroundDrawable(round(PANEL2, 8));
        return b;
    }

    private EditText input(String hint, String value, int type) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setText(value);
        e.setHint(hint);
        e.setTextColor(TEXT);
        e.setHintTextColor(MUTED);
        e.setInputType(type);
        e.setTextSize(14);
        return e;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private int dp(int value) {
        return (int) (value *
                getResources().getDisplayMetrics().density + 0.5f);
    }

    private String format(double value) {
        return String.format(java.util.Locale.US, "%.1f", value);
    }

    
       private void toast(String message) {
        Toast.makeText(
                MainActivity.this,
                message == null ? "Unknown error" : message,
                Toast.LENGTH_LONG).show();
    }

    // Draws simple icons compatible with older Android versions.
    private class IconView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String type;
        private int iconColor;
        private final int iconSize;

        public IconView(Activity context, String type, int color, int size) {
            super(context);
            this.type = type;
            this.iconColor = color;
            this.iconSize = size;
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        public void setIconColor(int color) {
            iconColor = color;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float s = dp(1) * 0.8f;

            canvas.save();
            canvas.translate(cx, cy);
            canvas.scale(s, s);

            paint.setColor(iconColor);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2.2f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);

            if ("HOME".equals(type)) {
                Path p = new Path();
                p.moveTo(-10, 0);
                p.lineTo(0, -10);
                p.lineTo(10, 0);
                canvas.drawPath(p, paint);
                canvas.drawRect(-7, 0, 7, 10, paint);
                canvas.drawRect(-2, 4, 2, 10, paint);
            } else if ("CHIP".equals(type)) {
                canvas.drawRoundRect(
                        new RectF(-7, -7, 7, 7), 2, 2, paint);
                for (int i = -5; i <= 5; i += 5) {
                    canvas.drawLine(i, -11, i, -7, paint);
                    canvas.drawLine(i, 7, i, 11, paint);
                    canvas.drawLine(-11, i, -7, i, paint);
                    canvas.drawLine(7, i, 11, i, paint);
                }
            } else if ("BOLT".equals(type)) {
                Path p = new Path();
                p.moveTo(2, -12);
                p.lineTo(-7, 1);
                p.lineTo(-1, 1);
                p.lineTo(-3, 12);
                p.lineTo(8, -3);
                p.lineTo(2, -3);
                p.close();
                canvas.drawPath(p, paint);
            } else if ("SLIDERS".equals(type)) {
                canvas.drawLine(-10, -7, 10, -7, paint);
                canvas.drawLine(-10, 0, 10, 0, paint);
                canvas.drawLine(-10, 7, 10, 7, paint);

                paint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(-3, -7, 2.5f, paint);
                canvas.drawCircle(5, 0, 2.5f, paint);
                canvas.drawCircle(-5, 7, 2.5f, paint);
            } else if ("GEAR".equals(type)) {
                canvas.drawCircle(0, 0, 7, paint);
                canvas.drawCircle(0, 0, 2.5f, paint);

                for (int i = 0; i < 8; i++) {
                    canvas.save();
                    canvas.rotate(i * 45);
                    canvas.drawLine(0, -7, 0, -11, paint);
                    canvas.restore();
                }
            }

            canvas.restore();
        }
    }
}