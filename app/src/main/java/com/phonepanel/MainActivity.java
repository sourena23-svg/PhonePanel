package com.phonepanel;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.content.SharedPreferences;
import android.widget.Toast;
import android.text.InputType;

public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private EditText ipInput, portInput, tokenInput;
    private TextView result;

    private TextView label(String value, int size) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextColor(Color.WHITE);
        t.setTextSize(size);
        t.setPadding(4, 10, 4, 6);
        return t;
    }

    private EditText field(String hint, String value, int type) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setHint(hint);
        e.setText(value);
        e.setTextColor(Color.WHITE);
        e.setHintTextColor(Color.LTGRAY);
        e.setInputType(type);
        e.setPadding(10, 6, 10, 6);
        return e;
    }

    private LinearLayout.LayoutParams lp() {
        return new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("phonepanel", MODE_PRIVATE);

        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(16, 16, 16, 24);
        page.setBackgroundColor(Color.rgb(25, 32, 44));
        scroll.addView(page);

        TextView title = label("PhonePanel", 28);
        title.setGravity(Gravity.CENTER);
        page.addView(title, lp());

        TextView subtitle = label("پنل همراه کامپیوتر - نسخه آزمایشی", 16);
        subtitle.setGravity(Gravity.CENTER);
        page.addView(subtitle, lp());

        page.addView(label("این نسخه برای آزمایش نصب و اجرای برنامه روی Android 4.0.4 ساخته شده است.", 14), lp());
        page.addView(label("وضعیت برنامه: اجرا شد", 18), lp());

        page.addView(label("IP کامپیوتر", 15), lp());
        ipInput = field("مثلاً 192.168.1.10",
            prefs.getString("ip", ""), InputType.TYPE_CLASS_TEXT);
        page.addView(ipInput, lp());

        page.addView(label("پورت", 15), lp());
        portInput = field("8765", prefs.getString("port", "8765"),
            InputType.TYPE_CLASS_NUMBER);
        page.addView(portInput, lp());

        page.addView(label("توکن اتصال", 15), lp());
        tokenInput = field("اختیاری", prefs.getString("token", ""),
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        page.addView(tokenInput, lp());

        Button save = new Button(this);
        save.setText("ذخیره تنظیمات");
        page.addView(save, lp());
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                prefs.edit()
                    .putString("ip", ipInput.getText().toString().trim())
                    .putString("port", portInput.getText().toString().trim())
                    .putString("token", tokenInput.getText().toString())
                    .commit();
                Toast.makeText(MainActivity.this, "تنظیمات ذخیره شد", Toast.LENGTH_SHORT).show();
            }
        });

        Button check = new Button(this);
        check.setText("آزمایش ظاهر و دکمه‌ها");
        page.addView(check, lp());
        result = label("آماده آزمایش", 16);
        page.addView(result, lp());
        check.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                result.setText("موفق! صفحه، ورودی‌ها و دکمه‌ها کار می‌کنند.");
            }
        });

        setContentView(scroll);
    }
}
