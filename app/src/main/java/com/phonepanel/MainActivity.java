package com.phonepanel;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.AsyncTask;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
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

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

import org.json.JSONObject;

/** PhonePanel responsive UI. Uses platform widgets for Android 4.0.4 compatibility. */
public class MainActivity extends Activity {

    private static final int BG = Color.rgb(10, 14, 22);
    private static final int PANEL = Color.rgb(23, 30, 43);
    private static final int PANEL_2 = Color.rgb(30, 39, 54);
    private static final int TEXT = Color.rgb(239, 244, 250);
    private static final int MUTED = Color.rgb(145, 159, 178);
    private static final int ACCENT = Color.rgb(38, 207, 190);
    private static final int BLUE = Color.rgb(83, 153, 255);

    private SharedPreferences prefs;

    private LinearLayout root;
    private LinearLayout content;
    private LinearLayout nav;

    private TextView statusText;

    private int currentTab = 0;
    private boolean compactLayout;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        prefs = getSharedPreferences("phonepanel", MODE_PRIVATE);

        int widthDp = (int)(
            getResources().getDisplayMetrics().widthPixels /
            getResources().getDisplayMetrics().density
        );

        int heightDp = (int)(
            getResources().getDisplayMetrics().heightPixels /
            getResources().getDisplayMetrics().density
        );

        compactLayout =
            widthDp > heightDp || heightDp <= 400;

        buildShell();
        showTab(0);

        if (!prefs.getString("token", "").equals("")) {
            testSavedConnection();
        }
    }

    private void buildShell() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);

        header.setPadding(
            dp(compactLayout ? 12 : 18),
            dp(compactLayout ? 3 : 14),
            dp(12),
            dp(compactLayout ? 3 : 10)
        );

        TextView brand = text(
            "PHONEPANEL",
            compactLayout ? 16 : 20,
            TEXT,
            true
        );

        header.addView(
            brand,
            new LinearLayout.LayoutParams(
                0,
                dp(compactLayout ? 34 : 42),
                1
            )
        );

        IconView settings = new IconView(
            this,
            "settings",
            TEXT
        );

        settings.setPadding(
            dp(9),
            dp(7),
            dp(9),
            dp(7)
        );

        settings.setBackgroundDrawable(
            round(PANEL_2, 11)
        );

        settings.setContentDescription("Settings");

        header.addView(
            settings,
            new LinearLayout.LayoutParams(
                dp(compactLayout ? 40 : 46),
                dp(compactLayout ? 34 : 42)
            )
        );

        settings.setOnClickListener(
            new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showSettings();
                }
            }
        );

        root.addView(header);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(true);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        content.setPadding(
            dp(compactLayout ? 10 : 16),
            dp(compactLayout ? 2 : 4),
            dp(compactLayout ? 10 : 16),
            dp(compactLayout ? 8 : 18)
        );

        scroll.addView(content);

        root.addView(
            scroll,
            new LinearLayout.LayoutParams(
                -1,
                0,
                1
            )
        );

        nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);

        nav.setPadding(
            dp(4),
            dp(compactLayout ? 2 : 7),
            dp(4),
            dp(compactLayout ? 2 : 8)
        );

        nav.setBackgroundColor(
            Color.rgb(16, 22, 32)
        );

        String[] labels = {
            "Home",
            "Hardware",
            "Shortcuts",
            "Controls"
        };

        final String[] icons = {
            "home",
            "hardware",
            "shortcuts",
            "controls"
        };

        for (int i = 0; i < labels.length; i++) {
            final int index = i;

            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);

            IconView icon = new IconView(
                this,
                icons[i],
                MUTED
            );

            int iconSize = dp(
                compactLayout ? 19 : 22
            );

            item.addView(
                icon,
                new LinearLayout.LayoutParams(
                    iconSize,
                    iconSize
                )
            );

            TextView label = text(
                labels[i],
                compactLayout ? 9 : 10,
                MUTED,
                true
            );

            item.addView(label);

            nav.addView(
                item,
                new LinearLayout.LayoutParams(
                    0,
                    dp(compactLayout ? 40 : 54),
                    1
                )
            );

            item.setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showTab(index);
                    }
                }
            );
        }

        root.addView(nav);

        setContentView(root);
    }

    private void showTab(int tab) {
        currentTab = tab;

        content.removeAllViews();

        if (tab == 0) {
            homePage();
        } else if (tab == 1) {
            hardwarePage();
        } else if (tab == 2) {
            shortcutsPage();
        } else {
            controlsPage();
        }

        refreshNav();
    }

    private void refreshNav() {
        for (int i = 0; i < nav.getChildCount(); i++) {
            LinearLayout item =
                (LinearLayout) nav.getChildAt(i);

            int color =
                i == currentTab ? ACCENT : MUTED;

            ((IconView) item.getChildAt(0))
                .setIconColor(color);

            ((TextView) item.getChildAt(1))
                .setTextColor(color);
        }
    }

    private void homePage() {
        addText(
            "SYSTEM OVERVIEW",
            compactLayout ? 10 : 12,
            MUTED,
            true,
            0,
            compactLayout ? 3 : 8
        );

        LinearLayout hero = card();

        TextView welcome = text(
            "Your PC at a glance",
            compactLayout ? 17 : 22,
            TEXT,
            true
        );

        hero.addView(welcome);

        TextView desc = text(
            "Connect to the PhonePanel Windows companion to see live system stats.",
            compactLayout ? 11 : 13,
            MUTED,
            false
        );

        desc.setPadding(
            0,
            dp(compactLayout ? 3 : 7),
            0,
            dp(compactLayout ? 5 : 12)
        );

        hero.addView(desc);

        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setGravity(Gravity.CENTER_VERTICAL);

        IconView dot = new IconView(
            this,
            "status",
            Color.rgb(255, 183, 77)
        );

        statusRow.addView(
            dot,
            new LinearLayout.LayoutParams(
                dp(10),
                dp(10)
            )
        );

        statusText = text(
            "  NOT CONNECTED",
            11,
            Color.rgb(255, 195, 105),
            true
        );

        statusRow.addView(statusText);
        hero.addView(statusRow);

        Button connect = actionButton(
            "CONNECTION SETTINGS",
            ACCENT,
            Color.rgb(7, 20, 25)
        );

        LinearLayout.LayoutParams cp =
            new LinearLayout.LayoutParams(
                -1,
                dp(compactLayout ? 36 : 46)
            );

        cp.topMargin = dp(
            compactLayout ? 6 : 14
        );

        hero.addView(connect, cp);

        connect.setOnClickListener(
            new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showSettings();
                }
            }
        );

        content.addView(hero);

        addText(
            "LIVE METRICS",
            11,
            MUTED,
            true,
            0,
            5
        );

        LinearLayout row1 = new LinearLayout(this);

        row1.addView(
            metricCard("CPU", "--", "Usage", ACCENT),
            weightLp()
        );

        row1.addView(
            metricCard("GPU", "--", "Usage", BLUE),
            weightLp()
        );

        content.addView(row1);

        LinearLayout row2 = new LinearLayout(this);

        row2.addView(
            metricCard(
                "MEMORY",
                "--",
                "RAM usage",
                Color.rgb(174, 133, 255)
            ),
            weightLp()
        );

        row2.addView(
            metricCard(
                "GRAPHICS",
                "--",
                "VRAM usage",
                Color.rgb(255, 174, 93)
            ),
            weightLp()
        );

        content.addView(row2);

        addText(
            "No live data yet. Start the Windows companion and connect on the same local network.",
            11,
            MUTED,
            false,
            2,
            6
        );
    }

    private void hardwarePage() {
        addText(
            "HARDWARE MONITOR",
            compactLayout ? 11 : 12,
            ACCENT,
            true,
            0,
            compactLayout ? 5 : 8
        );

        addText(
            "Live system sensors",
            compactLayout ? 17 : 24,
            TEXT,
            true,
            0,
            compactLayout ? 1 : 3
        );

        addText(
            "Detailed system telemetry",
            compactLayout ? 10 : 13,
            MUTED,
            false,
            0,
            compactLayout ? 7 : 12
        );

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);

        row1.addView(
            hardwareTile(
                "CPU TEMP",
                "-- °C",
                "Usage: --%   Clock: -- GHz",
                ACCENT
            ),
            tileLp()
        );

        row1.addView(
            hardwareTile(
                "GPU TEMP",
                "-- °C",
                "Usage: --%   Clock: -- MHz",
                BLUE
            ),
            tileLp()
        );

        content.addView(row1);

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);

        row2.addView(
            hardwareTile(
                "RAM",
                "-- GB",
                "Used / Total",
                Color.rgb(174, 133, 255)
            ),
            tileLp()
        );

        row2.addView(
            hardwareTile(
                "VRAM",
                "-- GB",
                "Used / Total",
                Color.rgb(255, 174, 93)
            ),
            tileLp()
        );

        content.addView(row2);

        LinearLayout extra = card();
        extra.setOrientation(LinearLayout.HORIZONTAL);

        extra.setPadding(
            dp(10),
            dp(8),
            dp(10),
            dp(8)
        );

        addMiniStat(extra, "CPU POWER", "-- W");
        addMiniStat(extra, "GPU POWER", "-- W");
        addMiniStat(extra, "FAN SPEED", "-- RPM");
        addMiniStat(extra, "UPTIME", "--");

        content.addView(extra);

        addText(
            "Sensor availability depends on the Windows companion and hardware support. Values are placeholders until telemetry is connected.",
            10,
            MUTED,
            false,
            2,
            5
        );
    }

    private LinearLayout hardwareTile(
        String title,
        String value,
        String detail,
        int accent
    ) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);

        c.setPadding(
            dp(compactLayout ? 10 : 13),
            dp(compactLayout ? 8 : 12),
            dp(compactLayout ? 10 : 13),
            dp(compactLayout ? 8 : 12)
        );

        c.setBackgroundDrawable(round(PANEL, 13));

        c.addView(
            text(
                title,
                compactLayout ? 10 : 11,
                accent,
                true
            )
        );

        TextView v = text(
            value,
            compactLayout ? 21 : 25,
            TEXT,
            true
        );

        v.setPadding(
            0,
            dp(compactLayout ? 2 : 5),
            0,
            dp(1)
        );

        c.addView(v);

        c.addView(
            text(
                detail,
                compactLayout ? 9 : 11,
                MUTED,
                false
            )
        );

        return c;
    }

    private void addMiniStat(
        LinearLayout parent,
        String title,
        String value
    ) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);

        item.addView(
            text(
                title,
                compactLayout ? 8 : 9,
                MUTED,
                true
            )
        );

        item.addView(
            text(
                value,
                compactLayout ? 11 : 13,
                TEXT,
                true
            )
        );

        parent.addView(
            item,
            new LinearLayout.LayoutParams(
                0,
                -2,
                1
            )
        );
    }

    private LinearLayout.LayoutParams tileLp() {
        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(
                0,
                -2,
                1
            );

        p.leftMargin = dp(3);
        p.rightMargin = dp(3);
        p.bottomMargin = dp(
            compactLayout ? 6 : 9
        );

        return p;
    }

    private void shortcutsPage() {
        pageHeading(
            "Shortcuts",
            "Launch your favorite PC apps"
        );

        LinearLayout c = card();

        c.addView(
            text(
                "Your shortcuts will appear here",
                compactLayout ? 14 : 17,
                TEXT,
                true
            )
        );

        c.addView(
            text(
                "Add and manage shortcuts from the Windows companion. They will be sent to your PC over your local Wi-Fi network.",
                compactLayout ? 11 : 13,
                MUTED,
                false
            )
        );

        content.addView(c);

        addActionRow(
            "Add shortcut",
            "Configure shortcuts on your PC",
            false
        );

        addActionRow(
            "Games",
            "Your game launcher shortcuts",
            true
        );

        addActionRow(
            "Applications",
            "Your desktop applications",
            true
        );
    }

    private void controlsPage() {
        pageHeading(
            "Controls",
            "Remote actions for your PC"
        );

        addActionRow(
            "Volume & media",
            "Playback and volume controls",
            true
        );

        addActionRow(
            "Lock computer",
            "Lock your Windows session",
            true
        );

        addActionRow(
            "Restart computer",
            "Requires confirmation",
            true
        );

        addActionRow(
            "Shut down computer",
            "Requires confirmation",
            true
        );

        addText(
            "Controls become available after connecting to the Windows companion.",
            11,
            MUTED,
            false,
            2,
            6
        );
    }

    private void pageHeading(
        String title,
        String subtitle
    ) {
        addText(
            title.toUpperCase(),
            11,
            ACCENT,
            true,
            0,
            3
        );

        addText(
            title,
            compactLayout ? 20 : 25,
            TEXT,
            true,
            0,
            1
        );

        addText(
            subtitle,
            compactLayout ? 11 : 13,
            MUTED,
            false,
            0,
            compactLayout ? 7 : 12
        );
    }

    private void addActionRow(
        String title,
        String subtitle,
        boolean disabled
    ) {
        LinearLayout c = card();

        c.setOrientation(LinearLayout.HORIZONTAL);
        c.setGravity(Gravity.CENTER_VERTICAL);

        IconView badge = new IconView(
            this,
            actionIconFor(title),
            disabled ? MUTED : ACCENT
        );

        badge.setPadding(
            dp(8),
            dp(8),
            dp(8),
            dp(8)
        );

        badge.setBackgroundDrawable(
            round(PANEL_2, 12)
        );

        c.addView(
            badge,
            new LinearLayout.LayoutParams(
                dp(compactLayout ? 36 : 44),
                dp(compactLayout ? 36 : 44)
            )
        );

        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPadding(dp(10), 0, 0, 0);

        words.addView(
            text(
                title,
                compactLayout ? 13 : 15,
                disabled ? MUTED : TEXT,
                true
            )
        );

        words.addView(
            text(
                subtitle,
                compactLayout ? 10 : 11,
                MUTED,
                false
            )
        );

        c.addView(
            words,
            new LinearLayout.LayoutParams(
                0,
                -2,
                1
            )
        );

        IconView arrow = new IconView(
            this,
            "chevron",
            MUTED
        );

        c.addView(
            arrow,
            new LinearLayout.LayoutParams(
                dp(18),
                dp(24)
            )
        );

        content.addView(c);
    }

    private LinearLayout metricCard(
        String title,
        String value,
        String caption,
        int accent
    ) {
        LinearLayout c = card();

        c.setLayoutParams(
            new LinearLayout.LayoutParams(
                0,
                dp(compactLayout ? 82 : 112),
                1
            )
        );

        c.addView(
            text(title, 10, accent, true)
        );

        TextView val = text(
            value,
            compactLayout ? 22 : 27,
            TEXT,
            true
        );

        val.setPadding(
            0,
            dp(compactLayout ? 2 : 7),
            0,
            0
        );

        c.addView(val);

        c.addView(
            text(caption, 10, MUTED, false)
        );

        return c;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);

        c.setPadding(
            dp(compactLayout ? 10 : 15),
            dp(compactLayout ? 8 : 14),
            dp(compactLayout ? 10 : 15),
            dp(compactLayout ? 8 : 14)
        );

        c.setBackgroundDrawable(
            round(PANEL, 14)
        );

        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(
                -1,
                -2
            );

        p.bottomMargin = dp(
            compactLayout ? 6 : 10
        );

        c.setLayoutParams(p);

        return c;
    }

    private void addText(
        String value,
        int size,
        int color,
        boolean bold,
        int top,
        int bottom
    ) {
        TextView t = text(
            value,
            size,
            color,
            bold
        );

        t.setPadding(
            dp(2),
            dp(top),
            dp(2),
            dp(bottom)
        );

        content.addView(t);
    }

    private TextView text(
        String value,
        int size,
        int color,
        boolean bold
    ) {
        TextView t = new TextView(this);

        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);

        if (bold) {
            t.setTypeface(
                Typeface.DEFAULT,
                Typeface.BOLD
            );
        }

        return t;
    }

    private Button actionButton(
        String title,
        int bg,
        int fg
    ) {
        Button b = new Button(this);

        b.setText(title);
        b.setTextSize(compactLayout ? 10 : 12);
        b.setTextColor(fg);

        b.setTypeface(
            Typeface.DEFAULT,
            Typeface.BOLD
        );

        b.setAllCaps(false);
        b.setBackgroundDrawable(
            round(bg, 12)
        );

        return b;
    }

    private String actionIconFor(String title) {
        if (title.equals("Add shortcut")) return "plus";
        if (title.equals("Games")) return "gamepad";
        if (title.equals("Applications")) return "apps";
        if (title.equals("Volume & media")) return "volume";
        if (title.equals("Lock computer")) return "lock";
        if (title.equals("Restart computer")) return "restart";
        if (title.equals("Shut down computer")) return "power";

        return "hardware";
    }

    /** Small vector-style icons drawn locally. */
    private class IconView extends View {
        private final Paint paint =
            new Paint(Paint.ANTI_ALIAS_FLAG);

        private final String kind;

        private int iconColor;

        IconView(
            Activity context,
            String iconKind,
            int color
        ) {
            super(context);

            kind = iconKind;
            iconColor = color;

            setWillNotDraw(false);
        }

        void setIconColor(int color) {
            iconColor = color;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            if (getWidth() <= 0 ||
                getHeight() <= 0) {
                return;
            }

            int save = canvas.save();

            float scale =
                Math.min(getWidth(), getHeight()) / 24.0f;

            canvas.translate(
                (getWidth() - 24 * scale) / 2.0f,
                (getHeight() - 24 * scale) / 2.0f
            );

            canvas.scale(scale, scale);

            paint.setColor(iconColor);
            paint.setStrokeWidth(2.0f);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);

            if (kind.equals("status")) {
                paint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(12, 12, 5, paint);

            } else if (kind.equals("home")) {
                Path path = new Path();

                path.moveTo(3, 11);
                path.lineTo(12, 3);
                path.lineTo(21, 11);

                canvas.drawPath(path, paint);
                canvas.drawRect(6, 10, 18, 21, paint);
                canvas.drawRect(10, 15, 14, 21, paint);

            } else if (kind.equals("hardware")) {
                canvas.drawRoundRect(
                    new RectF(6, 6, 18, 18),
                    2,
                    2,
                    paint
                );

                for (int i = 0; i < 4; i++) {
                    float v = 8 + i * 2.7f;

                    canvas.drawLine(v, 3, v, 6, paint);
                    canvas.drawLine(v, 18, v, 21, paint);
                    canvas.drawLine(3, v, 6, v, paint);
                    canvas.drawLine(18, v, 21, v, paint);
                }

                canvas.drawRect(10, 10, 14, 14, paint);

            } else if (kind.equals("shortcuts")) {
                Path path = new Path();

                path.moveTo(13, 2);
                path.lineTo(5, 13);
                path.lineTo(11, 13);
                path.lineTo(9, 22);
                path.lineTo(19, 9);
                path.lineTo(13, 9);
                path.close();

                canvas.drawPath(path, paint);

            } else if (kind.equals("controls")) {
                canvas.drawLine(4, 6, 20, 6, paint);
                canvas.drawLine(4, 12, 20, 12, paint);
                canvas.drawLine(4, 18, 20, 18, paint);

                paint.setStyle(Paint.Style.FILL);

                canvas.drawCircle(9, 6, 2.4f, paint);
                canvas.drawCircle(15, 12, 2.4f, paint);
                canvas.drawCircle(11, 18, 2.4f, paint);

            } else if (kind.equals("settings")) {
                canvas.drawCircle(12, 12, 4, paint);
                canvas.drawCircle(12, 12, 8, paint);

                for (int i = 0; i < 8; i++) {
                    canvas.save();
                    canvas.rotate(i * 45, 12, 12);

                    canvas.drawLine(12, 1.5f, 12, 4, paint);
                    canvas.drawLine(12, 20, 12, 22.5f, paint);

                    canvas.restore();
                }

            } else if (kind.equals("plus")) {
                canvas.drawLine(12, 4, 12, 20, paint);
                canvas.drawLine(4, 12, 20, 12, paint);

            } else if (kind.equals("gamepad")) {
                canvas.drawRoundRect(
                    new RectF(3, 7, 21, 18),
                    5,
                    5,
                    paint
                );

                canvas.drawLine(7, 12, 12, 12, paint);
                canvas.drawLine(9.5f, 9.5f, 9.5f, 14.5f, paint);

                paint.setStyle(Paint.Style.FILL);

                canvas.drawCircle(16, 11, 1.2f, paint);
                canvas.drawCircle(18.5f, 14, 1.2f, paint);

            } else if (kind.equals("apps")) {
                canvas.drawRoundRect(
                    new RectF(3, 3, 10, 10),
                    1.5f,
                    1.5f,
                    paint
                );

                canvas.drawRoundRect(
                    new RectF(14, 3, 21, 10),
                    1.5f,
                    1.5f,
                    paint
                );

                canvas.drawRoundRect(
                    new RectF(3, 14, 10, 21),
                    1.5f,
                    1.5f,
                    paint
                );

                canvas.drawRoundRect(
                    new RectF(14, 14, 21, 21),
                    1.5f,
                    1.5f,
                    paint
                );

            } else if (kind.equals("volume")) {
                Path path = new Path();

                path.moveTo(3, 9);
                path.lineTo(7, 9);
                path.lineTo(12, 5);
                path.lineTo(12, 19);
                path.lineTo(7, 15);
                path.lineTo(3, 15);
                path.close();

                canvas.drawPath(path, paint);

                canvas.drawArc(
                    new RectF(10, 5, 21, 19),
                    -55,
                    110,
                    false,
                    paint
                );

                canvas.drawArc(
                    new RectF(10, 2, 24, 22),
                    -55,
                    110,
                    false,
                    paint
                );

            } else if (kind.equals("lock")) {
                canvas.drawRoundRect(
                    new RectF(4, 10, 20, 21),
                    2,
                    2,
                    paint
                );

                canvas.drawArc(
                    new RectF(7, 3, 17, 15),
                    180,
                    180,
                    false,
                    paint
                );

                canvas.drawCircle(12, 15, 1.2f, paint);

            } else if (kind.equals("restart")) {
                canvas.drawArc(
                    new RectF(4, 4, 20, 20),
                    -55,
                    285,
                    false,
                    paint
                );

                Path path = new Path();

                path.moveTo(16, 3);
                path.lineTo(21, 4);
                path.lineTo(20, 9);

                canvas.drawPath(path, paint);

            } else if (kind.equals("power")) {
                canvas.drawArc(
                    new RectF(4, 5, 20, 21),
                    -50,
                    280,
                    false,
                    paint
                );

                canvas.drawLine(12, 2, 12, 13, paint);

            } else if (kind.equals("chevron")) {
                canvas.drawLine(8, 4, 16, 12, paint);
                canvas.drawLine(16, 12, 8, 20, paint);
            }

            canvas.restoreToCount(save);
        }
    }

    private GradientDrawable round(
        int color,
        int radius
    ) {
        GradientDrawable d = new GradientDrawable();

        d.setColor(color);
        d.setCornerRadius(dp(radius));

        return d;
    }

    private LinearLayout.LayoutParams weightLp() {
        LinearLayout.LayoutParams p =
            new LinearLayout.LayoutParams(
                0,
                dp(compactLayout ? 82 : 112),
                1
            );

        p.rightMargin = dp(4);
        p.leftMargin = dp(4);

        return p;
    }

    private int dp(int value) {
        return (int)(
            value *
            getResources().getDisplayMetrics().density +
            0.5f
        );
    }

    private EditText input(
        String hint,
        String value,
        int type
    ) {
        EditText e = new EditText(this);

        e.setSingleLine(true);
        e.setText(value);
        e.setHint(hint);
        e.setTextColor(TEXT);
        e.setHintTextColor(MUTED);
        e.setInputType(type);
        e.setTextSize(15);

        return e;
    }

    // Pairing screen and connection settings
    private void showSettings() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);

        box.setPadding(
            dp(20),
            dp(8),
            dp(20),
            0
        );

        box.setBackgroundColor(PANEL);

        final EditText ip = input(
            "192.168.1.10",
            prefs.getString("ip", ""),
            InputType.TYPE_CLASS_TEXT |
                InputType.TYPE_TEXT_VARIATION_URI
        );

        final EditText port = input(
            "8765",
            prefs.getString("port", "8765"),
            InputType.TYPE_CLASS_NUMBER
        );

        final EditText code = input(
            "8-digit pairing code",
            "",
            InputType.TYPE_CLASS_NUMBER
        );

        code.setInputType(
            InputType.TYPE_CLASS_NUMBER |
                InputType.TYPE_NUMBER_VARIATION_PASSWORD
        );

        box.addView(
            text("PC IP ADDRESS", 11, MUTED, true)
        );

        box.addView(ip);

        box.addView(
            text("PORT", 11, MUTED, true)
        );

        box.addView(port);

        box.addView(
            text(
                "8-DIGIT CODE FROM WINDOWS",
                11,
                MUTED,
                true
            )
        );

        box.addView(code);

        final AlertDialog dialog =
            new AlertDialog.Builder(this)
                .setTitle("Pair PhonePanel")
                .setView(box)
                .setPositiveButton("Pair & Connect", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(
            new android.content.DialogInterface.OnShowListener() {
                @Override
                public void onShow(
                    android.content.DialogInterface d
                ) {
                    dialog.getButton(
                        AlertDialog.BUTTON_POSITIVE
                    ).setOnClickListener(
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                String host =
                                    ip.getText().toString().trim();

                                String portText =
                                    port.getText().toString().trim();

                                String pairingCode =
                                    code.getText().toString().trim();

                                if (host.length() == 0 ||
                                    pairingCode.length() != 8 ||
                                    !pairingCode.matches("[0-9]{8}")) {

                                    Toast.makeText(
                                        MainActivity.this,
                                        "Enter PC IP and the 8-digit code",
                                        Toast.LENGTH_LONG
                                    ).show();

                                    return;
                                }

                                int portNumber;

                                try {
                                    portNumber =
                                        Integer.parseInt(portText);

                                    if (portNumber < 1 ||
                                        portNumber > 65535) {
                                        throw new Exception();
                                    }
                                } catch (Exception ex) {
                                    Toast.makeText(
                                        MainActivity.this,
                                        "Invalid port",
                                        Toast.LENGTH_SHORT
                                    ).show();

                                    return;
                                }

                                prefs.edit()
                                    .putString("ip", host)
                                    .putString("port", portText)
                                    .commit();

                                new PairTask(
                                    dialog,
                                    host,
                                    portNumber,
                                    pairingCode
                                ).execute();
                            }
                        }
                    );
                }
            }
        );

        dialog.show();
    }

    // Test an already paired connection
    private void testSavedConnection() {
        final String host =
            prefs.getString("ip", "");

        final String portText =
            prefs.getString("port", "8765");

        final String token =
            prefs.getString("token", "");

        if (host.length() == 0 || token.length() == 0)
            return;

        int portNumber;

        try {
            portNumber = Integer.parseInt(portText);
        } catch (Exception ex) {
            return;
        }

        new AsyncTask<Void, Void, Boolean>() {
            @Override
            protected Boolean doInBackground(Void... params) {
                HttpURLConnection connection = null;

                try {
                    URL url = new URL(
                        "http://" + host + ":" +
                        portText + "/api/status"
                    );

                    connection =
                        (HttpURLConnection) url.openConnection();

                    connection.setRequestMethod("GET");
                    connection.setConnectTimeout(5000);
                    connection.setReadTimeout(5000);

                    connection.setRequestProperty(
                        "Authorization",
                        "Bearer " + token
                    );

                    return connection.getResponseCode() == 200;

                } catch (Exception ex) {
                    return false;
                } finally {
                    if (connection != null)
                        connection.disconnect();
                }
            }

            @Override
            protected void onPostExecute(Boolean connected) {
                if (statusText != null) {
                    if (connected) {
                        statusText.setText("  CONNECTED");
                        statusText.setTextColor(ACCENT);
                    } else {
                        statusText.setText("  NOT CONNECTED");
                        statusText.setTextColor(
                            Color.rgb(255, 195, 105)
                        );
                    }
                }
            }
        }.execute();
    }

    // Initial pairing and session token retrieval
    private class PairTask
        extends AsyncTask<Void, Void, String> {

        private final AlertDialog dialog;
        private final String host;
        private final int port;
        private final String code;

        private String sessionToken;

        PairTask(
            AlertDialog dialog,
            String host,
            int port,
            String code
        ) {
            this.dialog = dialog;
            this.host = host;
            this.port = port;
            this.code = code;
        }

        @Override
        protected String doInBackground(Void... params) {
            HttpURLConnection connection = null;

            try {
                URL pairUrl = new URL(
                    "http://" + host + ":" +
                    port + "/api/pair"
                );

                connection =
                    (HttpURLConnection) pairUrl.openConnection();

                connection.setRequestMethod("POST");
                connection.setConnectTimeout(6000);
                connection.setReadTimeout(6000);
                connection.setDoOutput(true);

                connection.setRequestProperty(
                    "Content-Type",
                    "application/json; charset=utf-8"
                );

                JSONObject request = new JSONObject();
                request.put("code", code);

                byte[] data =
                    request.toString().getBytes("UTF-8");

                OutputStream output =
                    connection.getOutputStream();

                output.write(data);
                output.flush();
                output.close();

                int response =
                    connection.getResponseCode();

                InputStream stream =
                    response >= 200 && response < 300
                        ? connection.getInputStream()
                        : connection.getErrorStream();

                String responseText =
                    readStream(stream);

                connection.disconnect();
                connection = null;

                if (response != 200) {
                    return "Pairing failed (HTTP " +
                        response + ")";
                }

                JSONObject result =
                    new JSONObject(responseText);

                sessionToken =
                    result.optString("token", "");

                if (sessionToken.length() == 0) {
                    return "Windows did not return a session token";
                }

                // Verify the received session token
                URL testUrl = new URL(
                    "http://" + host + ":" +
                    port + "/api/status"
                );

                connection =
                    (HttpURLConnection) testUrl.openConnection();

                connection.setRequestMethod("GET");
                connection.setConnectTimeout(6000);
                connection.setReadTimeout(6000);

                connection.setRequestProperty(
                    "Authorization",
                    "Bearer " + sessionToken
                );

                int testResponse =
                    connection.getResponseCode();

                if (testResponse != 200) {
                    return "Pairing succeeded, but connection test failed (HTTP " +
                        testResponse + ")";
                }

                return null;

            } catch (Exception ex) {
                return "Connection error: " +
                    ex.getMessage();

            } finally {
                if (connection != null)
                    connection.disconnect();
            }
        }

        private String readStream(InputStream stream)
            throws Exception {

            if (stream == null)
                return "";

            BufferedReader reader =
                new BufferedReader(
                    new InputStreamReader(
                        stream,
                        "UTF-8"
                    )
                );

            StringBuilder result =
                new StringBuilder();

            String line;

            while ((line = reader.readLine()) != null) {
                result.append(line);
            }

            reader.close();

            return result.toString();
        }

        @Override
        protected void onPostExecute(String error) {
            if (error == null) {
                prefs.edit()
                    .putString("token", sessionToken)
                    .commit();

                if (statusText != null) {
                    statusText.setText("  CONNECTED");
                    statusText.setTextColor(ACCENT);
                }

                Toast.makeText(
                    MainActivity.this,
                    "PhonePanel connected successfully",
                    Toast.LENGTH_LONG
                ).show();

                dialog.dismiss();

            } else {
                Toast.makeText(
                    MainActivity.this,
                    error,
                    Toast.LENGTH_LONG
                ).show();
            }
        }
    }
}