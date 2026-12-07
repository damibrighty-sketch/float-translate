package com.floattranslate.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Floating bubble that sits over every app.
 * Tap it -> panel opens with whatever text you copied, translated.
 * Drag it to move it around the screen.
 */
public class FloatingService extends Service {

    private static boolean running = false;
    public static boolean isRunning() { return running; }

    private WindowManager wm;
    private TextView bubble;
    private WindowManager.LayoutParams bubbleParams;
    private LinearLayout panel;
    private EditText panelInput;
    private TextView panelResult;
    private Spinner panelTarget;
    private boolean panelShown = false;

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        running = true;
        wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
        startForegroundWithNotification();
        showBubble();
        buildPanel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        try {
            if (bubble != null) wm.removeView(bubble);
            if (panel != null && panelShown) wm.removeView(panel);
        } catch (Exception ignored) {}
        super.onDestroy();
    }

    // ---------- notification ----------
    private void startForegroundWithNotification() {
        String channelId = "float_translate";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    channelId, "Float Translate", NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(this, channelId)
                .setContentTitle("Float Translate is on")
                .setContentText("Tap the bubble to translate copied text. Tap here to open the app.")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentIntent(pi)
                .build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(1, n);
        }
    }

    // ---------- bubble ----------
    private void showBubble() {
        bubble = new TextView(this);
        bubble.setText("\uD83C\uDF10"); // globe emoji
        bubble.setTextSize(26);
        bubble.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(Color.rgb(51, 85, 125)); // steel blue, matches Nexora Lab
        bg.setStroke(3, Color.WHITE);
        bubble.setBackground(bg);

        int size = dp(58);
        bubbleParams = new WindowManager.LayoutParams(
                size, size,
                overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        bubbleParams.gravity = Gravity.TOP | Gravity.START;
        bubbleParams.x = dp(8);
        bubbleParams.y = dp(220);

        bubble.setOnTouchListener(new View.OnTouchListener() {
            private int startX, startY;
            private float touchX, touchY;
            private long downTime;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = bubbleParams.x;
                        startY = bubbleParams.y;
                        touchX = e.getRawX();
                        touchY = e.getRawY();
                        downTime = System.currentTimeMillis();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        bubbleParams.x = startX + (int) (e.getRawX() - touchX);
                        bubbleParams.y = startY + (int) (e.getRawY() - touchY);
                        wm.updateViewLayout(bubble, bubbleParams);
                        return true;
                    case MotionEvent.ACTION_UP:
                        float dx = Math.abs(e.getRawX() - touchX);
                        float dy = Math.abs(e.getRawY() - touchY);
                        if (dx < 12 && dy < 12 && System.currentTimeMillis() - downTime < 350) {
                            togglePanel();
                        }
                        return true;
                }
                return false;
            }
        });

        wm.addView(bubble, bubbleParams);
    }

    // ---------- panel ----------
    private void buildPanel() {
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16), dp(12), dp(16), dp(12));
        GradientDrawable card = new GradientDrawable();
        card.setColor(Color.WHITE);
        card.setCornerRadius(dp(16));
        card.setStroke(2, Color.rgb(203, 213, 225));
        panel.setBackground(card);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("Float Translate");
        title.setTextSize(16);
        title.setTextColor(Color.rgb(15, 23, 42));
        title.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(title);
        TextView close = new TextView(this);
        close.setText("\u2715");
        close.setTextSize(18);
        close.setPadding(dp(10), dp(2), dp(4), dp(2));
        close.setOnClickListener(v -> hidePanel());
        header.addView(close);
        panel.addView(header);

        panelInput = new EditText(this);
        panelInput.setHint("Copy text in any app, or type/paste here\u2026");
        panelInput.setTextSize(15);
        panelInput.setMinLines(2);
        panelInput.setGravity(Gravity.TOP);
        panel.addView(panelInput);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView toLabel = new TextView(this);
        toLabel.setText("To: ");
        row.addView(toLabel);
        panelTarget = new Spinner(this);
        panelTarget.setAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, Languages.names()));
        int tgt = Languages.indexOfCode(Prefs.targetLang(this));
        panelTarget.setSelection(tgt >= 0 ? tgt : Languages.indexOfCode("en"));
        row.addView(panelTarget);
        Button go = new Button(this);
        go.setText("Translate");
        go.setOnClickListener(v -> translatePanel());
        row.addView(go);
        panel.addView(row);

        panelResult = new TextView(this);
        panelResult.setTextSize(16);
        panelResult.setTextColor(Color.rgb(15, 23, 42));
        panelResult.setTextIsSelectable(true);
        panelResult.setPadding(0, dp(8), 0, dp(4));
        ScrollView sv = new ScrollView(this);
        sv.addView(panelResult);
        LinearLayout.LayoutParams svp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(130));
        panel.addView(sv, svp);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button paste = new Button(this);
        paste.setText("Paste");
        paste.setOnClickListener(v -> {
            String clip = readClipboard();
            if (clip != null && !clip.isEmpty()) {
                panelInput.setText(clip);
                translatePanel();
            } else {
                Toast.makeText(this, "Clipboard is empty \u2014 copy some text first",
                        Toast.LENGTH_SHORT).show();
            }
        });
        actions.addView(paste);
        Button copy = new Button(this);
        copy.setText("Copy result");
        copy.setOnClickListener(v -> {
            if (panelResult.getText().length() == 0) return;
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("translation", panelResult.getText()));
            Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show();
        });
        actions.addView(copy);
        panel.addView(actions);
    }

    private void togglePanel() {
        if (panelShown) hidePanel(); else showPanel();
    }

    private void showPanel() {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                dp(330), WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType(),
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.START;
        p.x = dp(10);
        p.y = Math.max(dp(60), bubbleParams.y - dp(10));
        p.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
        try {
            wm.addView(panel, p);
            panelShown = true;
        } catch (Exception e) {
            Toast.makeText(this, "Could not open panel", Toast.LENGTH_SHORT).show();
            return;
        }
        String clip = readClipboard();
        if (clip != null && !clip.trim().isEmpty()
                && !clip.equals(panelInput.getText().toString())) {
            panelInput.setText(clip);
            translatePanel();
        }
    }

    private void hidePanel() {
        try { wm.removeView(panel); } catch (Exception ignored) {}
        panelShown = false;
    }

    private void translatePanel() {
        String text = panelInput.getText().toString().trim();
        if (text.isEmpty()) {
            Toast.makeText(this, "Nothing to translate yet", Toast.LENGTH_SHORT).show();
            return;
        }
        String target = Languages.codeAt(panelTarget.getSelectedItemPosition());
        Prefs.setTargetLang(this, target);
        panelResult.setText("Translating\u2026");
        Translator.translate(text, "auto", target, new Translator.Callback() {
            @Override public void onResult(String translated, String detected) {
                panelResult.setText(translated);
            }
            @Override public void onError(String message) {
                panelResult.setText("Could not translate. Check your internet connection.");
            }
        });
    }

    private String readClipboard() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip()) {
                ClipData cd = cm.getPrimaryClip();
                if (cd != null && cd.getItemCount() > 0) {
                    CharSequence t = cd.getItemAt(0).coerceToText(this);
                    return t == null ? null : t.toString();
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    private int overlayType() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }
}
