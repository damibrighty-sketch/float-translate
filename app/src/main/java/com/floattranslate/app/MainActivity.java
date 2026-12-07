package com.floattranslate.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private Spinner sourceSpinner;
    private Spinner targetSpinner;
    private EditText input;
    private TextView result;
    private Button bubbleToggle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(40, 48, 40, 40);
        root.setBackgroundColor(Color.rgb(248, 250, 252));

        TextView title = new TextView(this);
        title.setText("Float Translate");
        title.setTextSize(26);
        title.setTextColor(Color.rgb(15, 23, 42));
        title.setPadding(0, 0, 0, 8);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Translate in any app: select text and tap \u201cFloat Translate\u201d, "
                + "or use the floating bubble \u2014 copy text anywhere, tap the bubble, done.");
        sub.setTextSize(14);
        sub.setTextColor(Color.rgb(71, 85, 105));
        sub.setPadding(0, 0, 0, 24);
        root.addView(sub);

        sourceSpinner = new Spinner(this);
        sourceSpinner.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, Languages.namesWithAuto()));
        root.addView(label("From"));
        root.addView(sourceSpinner);

        targetSpinner = new Spinner(this);
        targetSpinner.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, Languages.names()));
        root.addView(label("To"));
        root.addView(targetSpinner);

        // restore saved languages
        String src = Prefs.sourceLang(this);
        sourceSpinner.setSelection("auto".equals(src) ? 0 : Languages.indexOfCode(src) + 1);
        int tgt = Languages.indexOfCode(Prefs.targetLang(this));
        targetSpinner.setSelection(tgt >= 0 ? tgt : Languages.indexOfCode("en"));

        input = new EditText(this);
        input.setHint("Type or paste text to translate\u2026");
        input.setMinLines(3);
        input.setGravity(Gravity.TOP);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ip.topMargin = 24;
        root.addView(input, ip);

        Button translateBtn = new Button(this);
        translateBtn.setText("Translate");
        translateBtn.setOnClickListener(v -> doTranslate());
        root.addView(translateBtn);

        result = new TextView(this);
        result.setTextSize(17);
        result.setTextColor(Color.rgb(15, 23, 42));
        result.setTextIsSelectable(true);
        result.setPadding(0, 24, 0, 8);
        root.addView(result);

        Button copyBtn = new Button(this);
        copyBtn.setText("Copy translation");
        copyBtn.setOnClickListener(v -> {
            if (result.getText().length() == 0) return;
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("translation", result.getText()));
            Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show();
        });
        root.addView(copyBtn);

        bubbleToggle = new Button(this);
        bubbleToggle.setOnClickListener(v -> toggleBubble());
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bp.topMargin = 32;
        root.addView(bubbleToggle, bp);

        TextView hint = new TextView(this);
        hint.setText("Tip: in WhatsApp, Chrome, anywhere \u2014 long-press text to select it, "
                + "then tap \u201cFloat Translate\u201d in the small menu that pops up.");
        hint.setTextSize(13);
        hint.setTextColor(Color.rgb(100, 116, 139));
        hint.setPadding(0, 16, 0, 0);
        root.addView(hint);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
        refreshBubbleButton();
    }

    private TextView label(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(13);
        t.setTextColor(Color.rgb(100, 116, 139));
        t.setPadding(0, 12, 0, 0);
        return t;
    }

    private String sourceCode() {
        return Languages.sourceCodeAt(sourceSpinner.getSelectedItemPosition());
    }

    private String targetCode() {
        return Languages.codeAt(targetSpinner.getSelectedItemPosition());
    }

    private void doTranslate() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) {
            Toast.makeText(this, "Enter some text first", Toast.LENGTH_SHORT).show();
            return;
        }
        Prefs.setSourceLang(this, sourceCode());
        Prefs.setTargetLang(this, targetCode());
        result.setText("Translating\u2026");
        Translator.translate(text, sourceCode(), targetCode(), new Translator.Callback() {
            @Override public void onResult(String translated, String detected) {
                result.setText(translated);
            }
            @Override public void onError(String message) {
                result.setText("Could not translate. Check your internet connection.");
            }
        });
    }

    private void toggleBubble() {
        if (FloatingService.isRunning()) {
            stopService(new Intent(this, FloatingService.class));
            refreshBubbleButton();
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
            Toast.makeText(this, "Allow \u201cDisplay over other apps\u201d, then come back and tap again",
                    Toast.LENGTH_LONG).show();
            return;
        }
        startService(new Intent(this, FloatingService.class));
        refreshBubbleButton();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshBubbleButton();
    }

    private void refreshBubbleButton() {
        if (bubbleToggle != null) {
            bubbleToggle.setText(FloatingService.isRunning()
                    ? "Stop floating bubble" : "Start floating bubble");
        }
    }
}
