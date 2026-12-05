package com.phonepanel;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.SharedPreferences;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** PhonePanel UI refresh. Kept on platform widgets for Android 4.0.4 compatibility. */
public class MainActivity extends Activity {
    private static final int BG = Color.rgb(10, 14, 22);
    private static final int PANEL = Color.rgb(23, 30, 43);
    private static final int PANEL_2 = Color.rgb(30, 39, 54);
    private static final int TEXT = Color.rgb(239, 244, 250);
    private static final int MUTED = Color.rgb(145, 159, 178);
    private static final int ACCENT = Color.rgb(38, 207, 190);
    private static final int BLUE = Color.rgb(83, 153, 255);

    private SharedPreferences prefs;
    private LinearLayout root, content, nav;
    private TextView statusText;
    private int currentTab = 0;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("phonepanel", MODE_PRIVATE);
        buildShell();
        showTab(0);
    }

    private void buildShell() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(18), dp(14), dp(14), dp(10));
        TextView brand = text("PHONEPANEL", 20, TEXT, true);
        header.addView(brand, new LinearLayout.LayoutParams(0, dp(42), 1));
        Button settings = smallButton("⚙");
        header.addView(settings, new LinearLayout.LayoutParams(dp(46), dp(42)));
        settings.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showSettings(); }
        });
        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(4), dp(16), dp(18));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setPadding(dp(5), dp(7), dp(5), dp(8));
        nav.setBackgroundColor(Color.rgb(16, 22, 32));
        String[] labels = {"Home", "Hardware", "Shortcuts", "Controls"};
        final String[] icons = {"⌂", "▦", "⚡", "◉"};
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            TextView icon = text(icons[i], 19, MUTED, true);
            TextView label = text(labels[i], 10, MUTED, true);
            item.addView(icon);
            item.addView(label);
            nav.addView(item, new LinearLayout.LayoutParams(0, dp(54), 1));
            item.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { showTab(index); }
            });
        }
        root.addView(nav);
        setContentView(root);
    }

    private void showTab(int tab) {
        currentTab = tab;
        content.removeAllViews();
        if (tab == 0) homePage();
        else if (tab == 1) hardwarePage();
        else if (tab == 2) shortcutsPage();
        else controlsPage();
        refreshNav();
    }

    private void refreshNav() {
        for (int i = 0; i < nav.getChildCount(); i++) {
            LinearLayout item = (LinearLayout) nav.getChildAt(i);
            int color = i == currentTab ? ACCENT : MUTED;
            ((TextView)item.getChildAt(0)).setTextColor(color);
            ((TextView)item.getChildAt(1)).setTextColor(color);
        }
    }

    private void homePage() {
        addText("SYSTEM OVERVIEW", 12, MUTED, true, 0, 8);
        LinearLayout hero = card();
        TextView welcome = text("Your PC at a glance", 22, TEXT, true);
        hero.addView(welcome);
        TextView desc = text("Connect to the PhonePanel Windows companion to see live system stats.", 13, MUTED, false);
        desc.setPadding(0, dp(7), 0, dp(12));
        hero.addView(desc);
        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView dot = text("●", 13, Color.rgb(255, 183, 77), true);
        statusRow.addView(dot);
        statusText = text("  NOT CONNECTED", 12, Color.rgb(255, 195, 105), true);
        statusRow.addView(statusText);
        hero.addView(statusRow);
        Button connect = actionButton("CONNECTION SETTINGS", ACCENT, Color.rgb(7, 20, 25));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, dp(46));
        cp.topMargin = dp(14);
        hero.addView(connect, cp);
        connect.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showSettings(); }
        });
        content.addView(hero);

        addText("LIVE METRICS", 12, MUTED, true, 0, 9);
        LinearLayout row1 = new LinearLayout(this);
        row1.addView(metricCard("CPU", "--", "Usage", ACCENT), weightLp());
        row1.addView(metricCard("GPU", "--", "Usage", BLUE), weightLp());
        content.addView(row1);
        LinearLayout row2 = new LinearLayout(this);
        row2.addView(metricCard("MEMORY", "--", "RAM usage", Color.rgb(174, 133, 255)), weightLp());
        row2.addView(metricCard("GRAPHICS", "--", "VRAM usage", Color.rgb(255, 174, 93)), weightLp());
        content.addView(row2);
        addText("No live data yet. Start the Windows companion and connect on the same local network.", 12, MUTED, false, 3, 10);
    }

    private void hardwarePage() {
        pageHeading("Hardware", "Detailed system telemetry");
        addInfoCard("PROCESSOR", "CPU temperature", "-- °C", "Usage and clock", "-- %  ·  -- GHz", ACCENT);
        addInfoCard("GRAPHICS", "GPU temperature", "-- °C", "Usage and clock", "-- %  ·  -- MHz", BLUE);
        addInfoCard("MEMORY", "System RAM", "-- / -- GB", "Graphics memory", "-- / -- GB", Color.rgb(174, 133, 255));
        addText("Sensor availability depends on the Windows companion and hardware support.", 12, MUTED, false, 3, 8);
    }

    private void shortcutsPage() {
        pageHeading("Shortcuts", "Launch your favorite PC apps");
        LinearLayout c = card();
        c.addView(text("Your shortcuts will appear here", 17, TEXT, true));
        c.addView(text("Add and manage shortcuts from the Windows companion. They will be sent to your PC over your local Wi-Fi network.", 13, MUTED, false));
        content.addView(c);
        addActionRow("＋", "Add shortcut", "Configure shortcuts on your PC", false);
        addActionRow("▣", "Games", "Your game launcher shortcuts", true);
        addActionRow("▤", "Applications", "Your desktop applications", true);
    }

    private void controlsPage() {
        pageHeading("Controls", "Remote actions for your PC");
        addActionRow("◖", "Volume & media", "Playback and volume controls", true);
        addActionRow("▣", "Lock computer", "Lock your Windows session", true);
        addActionRow("↻", "Restart computer", "Requires confirmation", true);
        addActionRow("⏻", "Shut down computer", "Requires confirmation", true);
        addText("Controls become available after connecting to the Windows companion.", 12, MUTED, false, 3, 8);
    }

    private void pageHeading(String title, String subtitle) {
        addText(title.toUpperCase(), 12, ACCENT, true, 0, 4);
        addText(title, 25, TEXT, true, 0, 2);
        addText(subtitle, 13, MUTED, false, 0, 14);
    }

    private void addInfoCard(String tag, String leftTitle, String leftValue, String rightTitle, String rightValue, int accent) {
        LinearLayout c = card();
        c.addView(text(tag, 11, accent, true));
        LinearLayout r = new LinearLayout(this);
        r.setPadding(0, dp(9), 0, dp(3));
        LinearLayout a = new LinearLayout(this); a.setOrientation(LinearLayout.VERTICAL);
        a.addView(text(leftTitle, 12, MUTED, false)); a.addView(text(leftValue, 21, TEXT, true));
        LinearLayout b = new LinearLayout(this); b.setOrientation(LinearLayout.VERTICAL); b.setGravity(Gravity.RIGHT);
        b.addView(text(rightTitle, 12, MUTED, false)); b.addView(text(rightValue, 17, TEXT, true));
        r.addView(a, new LinearLayout.LayoutParams(0, -2, 1)); r.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
        c.addView(r); content.addView(c);
    }

    private void addActionRow(String icon, String title, String subtitle, boolean disabled) {
        LinearLayout c = card();
        c.setOrientation(LinearLayout.HORIZONTAL);
        c.setGravity(Gravity.CENTER_VERTICAL);
        TextView badge = text(icon, 22, disabled ? MUTED : ACCENT, true);
        badge.setGravity(Gravity.CENTER);
        badge.setBackgroundDrawable(round(PANEL_2, 14));
        c.addView(badge, new LinearLayout.LayoutParams(dp(44), dp(44)));
        LinearLayout words = new LinearLayout(this); words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(dp(12), 0, 0, 0);
        words.addView(text(title, 15, disabled ? MUTED : TEXT, true));
        words.addView(text(subtitle, 11, MUTED, false));
        c.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        TextView arrow = text("›", 25, MUTED, true); c.addView(arrow);
        content.addView(c);
    }

    private LinearLayout metricCard(String title, String value, String caption, int accent) {
        LinearLayout c = card();
        c.setLayoutParams(new LinearLayout.LayoutParams(0, dp(112), 1));
        c.addView(text(title, 11, accent, true));
        TextView val = text(value, 27, TEXT, true); val.setPadding(0, dp(7), 0, 0); c.addView(val);
        c.addView(text(caption, 11, MUTED, false));
        return c;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(15), dp(14), dp(15), dp(14));
        c.setBackgroundDrawable(round(PANEL, 16));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(10);
        c.setLayoutParams(p);
        return c;
    }

    private void addText(String value, int size, int color, boolean bold, int top, int bottom) {
        TextView t = text(value, size, color, bold);
        t.setPadding(dp(2), dp(top), dp(2), dp(bottom));
        content.addView(t);
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private Button actionButton(String title, int bg, int fg) {
        Button b = new Button(this); b.setText(title); b.setTextSize(12); b.setTextColor(fg);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD); b.setAllCaps(false); b.setBackgroundDrawable(round(bg, 12));
        return b;
    }

    private Button smallButton(String title) {
        Button b = new Button(this); b.setText(title); b.setTextSize(20); b.setTextColor(TEXT); b.setBackgroundDrawable(round(PANEL_2, 12));
        return b;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }

    private LinearLayout.LayoutParams weightLp() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(112), 1); p.rightMargin = dp(5); p.leftMargin = dp(5); return p;
    }

    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }

    private EditText input(String hint, String value, int type) {
        EditText e = new EditText(this); e.setSingleLine(true); e.setText(value); e.setHint(hint);
        e.setTextColor(TEXT); e.setHintTextColor(MUTED); e.setInputType(type); e.setTextSize(15);
        return e;
    }

    private void showSettings() {
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(dp(20), dp(8), dp(20), 0); box.setBackgroundColor(PANEL);
        final EditText ip = input("192.168.1.10", prefs.getString("ip", ""), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        final EditText port = input("8765", prefs.getString("port", "8765"), InputType.TYPE_CLASS_NUMBER);
        final EditText token = input("Connection token (optional)", prefs.getString("token", ""), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        box.addView(text("PC IP ADDRESS", 11, MUTED, true)); box.addView(ip);
        box.addView(text("PORT", 11, MUTED, true)); box.addView(port);
        box.addView(text("ACCESS TOKEN", 11, MUTED, true)); box.addView(token);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Connection settings").setView(box)
            .setPositiveButton("Save", null).setNegativeButton("Cancel", null).create();
        dialog.setOnShowListener(new android.content.DialogInterface.OnShowListener() {
            @Override public void onShow(final android.content.DialogInterface d) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        prefs.edit().putString("ip", ip.getText().toString().trim()).putString("port", port.getText().toString().trim()).putString("token", token.getText().toString()).commit();
                        Toast.makeText(MainActivity.this, "Settings saved", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                    }
                });
            }
        });
        dialog.show();
    }
}
