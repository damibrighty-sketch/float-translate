package com.floattranslate.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Handles "select text in any app -> Float Translate" (ACTION_PROCESS_TEXT).
 * Shows a small popup with the translation in the user's saved target language.
 */
public class TranslateSelectionActivity extends Activity {

    private String original = "";
    private TextView resultView;
    private Spinner targetSpinner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        CharSequence cs = getIntent().getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT);
        if (cs == null || cs.toString().trim().isEmpty()) {
            finish();
            return;
        }
        original = cs.toString();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(44, 36, 44, 28);

        TextView title = new TextView(this);
        title.setText("Float Translate");
        title.setTextSize(18);
        title.setTextColor(Color.rgb(15, 23, 42));
        root.addView(title);

        TextView orig = new TextView(this);
        orig.setText(original);
        orig.setTextSize(14);
        orig.setTextColor(Color.rgb(100, 116, 139));
        orig.setPadding(0, 14, 0, 6);
        root.addView(orig);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView toLabel = new TextView(this);
        toLabel.setText("To:  ");
        row.addView(toLabel);

        targetSpinner = new Spinner(this);
        targetSpinner.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, Languages.names()));
        int tgt = Languages.indexOfCode(Prefs.targetLang(this));
        targetSpinner.setSelection(tgt >= 0 ? tgt : Languages.indexOfCode("en"));
        row.addView(targetSpinner);
        root.addView(row);

        resultView = new TextView(this);
        resultView.setTextSize(18);
        resultView.setTextColor(Color.rgb(15, 23, 42));
        resultView.setTextIsSelectable(true);
        resultView.setPadding(0, 18, 0, 10);
        root.addView(resultView);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);

        Button again = new Button(this);
        again.setText("Translate");
        again.setOnClickListener(v -> run());
        buttons.addView(again);

        Button copy = new Button(this);
        copy.setText("Copy");
        copy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("translation", resultView.getText()));
            Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show();
        });
        buttons.addView(copy);

        Button close = new Button(this);
        close.setText("Close");
        close.setOnClickListener(v -> finish());
        buttons.addView(close);
        root.addView(buttons);

        setContentView(root);
        run();
    }

    private void run() {
        String target = Languages.codeAt(targetSpinner.getSelectedItemPosition());
        Prefs.setTargetLang(this, target);
        resultView.setText("Translating\u2026");
        Translator.translate(original, "auto", target, new Translator.Callback() {
            @Override public void onResult(String translated, String detected) {
                resultView.setText(translated);
            }
            @Override public void onError(String message) {
                resultView.setText("Could not translate. Check your internet connection.");
            }
        });
    }
}
