package com.manw.shadowcontrol;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int REQUEST_MEDIA = 4101;
    private static final int REQUEST_NOTIFICATIONS = 4102;
    private final ExecutorService network = Executors.newSingleThreadExecutor();
    private TextView status;
    private EditText apiUrl;
    private EditText pairingCode;
    private EditText deviceName;
    private EditText botToken;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildScreen();
        showFirstRunSetup();
    }

    private void showFirstRunSetup() {
        android.content.SharedPreferences prefs = getPreferences(MODE_PRIVATE);
        if (prefs.getBoolean("first_run_setup_shown", false)) return;

        new AlertDialog.Builder(this)
                .setTitle("إعداد MANW لأول مرة")
                .setMessage("سنطلب إذن الإشعارات فقط الآن إذا كان إصدار أندرويد يحتاجه. اختيار الصور والفيديوهات يتم من منتقي ملفات النظام ولا يحتاج إذن الوصول الكامل للملفات. أذونات الكاميرا والميكروفون وأي صلاحيات خاصة لن تُطلب إلا عند إضافة ميزة واضحة تحتاجها.")
                .setPositiveButton("متابعة وطلب إذن الإشعارات", (dialog, which) -> {
                    prefs.edit().putBoolean("first_run_setup_shown", true).apply();
                    requestNotifications();
                })
                .setNegativeButton("ليس الآن", (dialog, which) -> {
                    prefs.edit().putBoolean("first_run_setup_shown", true).apply();
                    status.setText("يمكنك تفعيل الإشعارات لاحقًا من زر الأذونات.");
                })
                .setCancelable(false)
                .show();
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(28, 36, 28, 28);
        root.setBackgroundColor(0xFF090909);

        TextView brand = new TextView(this);
        brand.setText("🦅 MANW\nSHADOW CONTROL");
        brand.setTextColor(0xFFFF3030);
        brand.setTextSize(28);
        brand.setGravity(Gravity.CENTER);
        brand.setPadding(0, 18, 0, 10);
        root.addView(brand, matchWrap());

        TextView intro = new TextView(this);
        intro.setText("إدارة أجهزتك الشخصية بموافقتك");
        intro.setTextColor(0xFFE8E8E8);
        intro.setTextSize(16);
        intro.setGravity(Gravity.CENTER);
        intro.setPadding(0, 8, 0, 18);
        root.addView(intro);

        apiUrl = field("رابط الخادم (HTTPS)");
        apiUrl.setText(getPreferences(MODE_PRIVATE).getString("api_url", ""));
        root.addView(apiUrl, matchWrap());

        deviceName = field("اسم هذا الهاتف");
        deviceName.setText(Build.MANUFACTURER + " " + Build.MODEL);
        root.addView(deviceName, matchWrap());

        botToken = field("توكن بوت Telegram");
        botToken.setInputType(129);
        try {
            String saved = DeviceCredentialStore.loadBotToken(this);
            if (saved != null) botToken.setText(saved);
        } catch (Exception ignored) { }
        root.addView(botToken, matchWrap());

        Button saveToken = makeButton("حفظ واختبار التوكن");
        saveToken.setOnClickListener(v -> saveAndTestBotToken());
        root.addView(saveToken, buttonParams());

        pairingCode = field("رمز الربط المكوّن من 6 أرقام");
        pairingCode.setInputType(2);
        root.addView(pairingCode, matchWrap());

        Button pair = makeButton("ربط هذا الهاتف");
        pair.setOnClickListener(v -> pairDevice());
        root.addView(pair, buttonParams());

        Button heartbeat = makeButton("اختبار الاتصال بالخادم");
        heartbeat.setOnClickListener(v -> sendHeartbeat());
        root.addView(heartbeat, buttonParams());

        Button media = makeButton("اختيار صور أو فيديوهات");
        media.setOnClickListener(v -> openMediaPicker());
        root.addView(media, buttonParams());

        Button notifications = makeButton("تفعيل إشعارات التطبيق");
        notifications.setOnClickListener(v -> requestNotifications());
        root.addView(notifications, buttonParams());

        status = new TextView(this);
        status.setText("الحالة: غير مرتبط بأي خادم");
        status.setTextColor(0xFFBDBDBD);
        status.setTextSize(14);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 20, 0, 0);
        root.addView(status, matchWrap());

        setContentView(root);
        if (DeviceCredentialStore.deviceId(this) != null) {
            status.setText("الجهاز مرتبط — المعرّف: " + DeviceCredentialStore.deviceId(this));
        }
    }

    private EditText field(String hint) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setHint(hint);
        input.setHintTextColor(0xFF999999);
        input.setTextColor(0xFFFFFFFF);
        input.setTextSize(14);
        input.setPadding(14, 8, 14, 8);
        return input;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private Button makeButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextColor(0xFFFFFFFF);
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFB71C1C));
        return button;
    }

    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams params = matchWrap();
        params.setMargins(0, 6, 0, 6);
        return params;
    }

    private String baseUrl() {
        String value = apiUrl.getText().toString().trim().replaceAll("/+$", "");
        if (!value.startsWith("https://")) {
            throw new IllegalArgumentException("استخدم رابط خادم يبدأ بـ https://");
        }
        getPreferences(MODE_PRIVATE).edit().putString("api_url", value).apply();
        return value;
    }

    private void saveAndTestBotToken() {
        String token = botToken.getText().toString().trim();
        if (!token.matches("[0-9]{5,}:[A-Za-z0-9_-]{20,}")) {
            status.setText("صيغة التوكن غير صحيحة. انسخه من BotFather.");
            return;
        }
        try {
            DeviceCredentialStore.saveBotToken(this, token);
        } catch (Exception e) {
            status.setText("تعذر حفظ التوكن: " + safeMessage(e));
            return;
        }
        status.setText("تم حفظ التوكن مشفرًا. جارٍ اختباره...");
        network.execute(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(
                        "https://api.telegram.org/bot" + token + "/getMe").openConnection();
                connection.setConnectTimeout(12000);
                connection.setReadTimeout(12000);
                int code = connection.getResponseCode();
                InputStream stream = code >= 200 && code < 300
                        ? connection.getInputStream() : connection.getErrorStream();
                StringBuilder responseText = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) responseText.append(line);
                }
                JSONObject response = new JSONObject(responseText.toString());
                if (code >= 200 && code < 300 && response.optBoolean("ok")) {
                    JSONObject bot = response.optJSONObject("result");
                    String username = bot == null ? "" : bot.optString("username", "");
                    runOnUiThread(() -> status.setText(
                            "التوكن صحيح ✓\nالبوت: @" + username
                            + "\nتم حفظه مشفرًا على هذا الهاتف."));
                } else {
                    runOnUiThread(() -> status.setText("Telegram رفض التوكن؛ راجعه من BotFather."));
                }
            } catch (Exception e) {
                runOnUiThread(() -> status.setText("تعذر اختبار التوكن: " + safeMessage(e)));
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private void pairDevice() {
        final String code = pairingCode.getText().toString().trim();
        final String name = deviceName.getText().toString().trim();
        if (!code.matches("\\d{6}") || name.isEmpty()) {
            status.setText("أدخل رمز الربط الصحيح واسم الهاتف");
            return;
        }
        final String base;
        try { base = baseUrl(); }
        catch (Exception e) { status.setText(e.getMessage()); return; }
        status.setText("جارٍ طلب الربط...");
        network.execute(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("code", code);
                body.put("deviceName", name);
                JSONObject response = requestJson(base + "/v1/pair", "POST", body, null);
                String token = response.getString("deviceToken");
                String id = response.getString("deviceId");
                DeviceCredentialStore.save(this, token);
                DeviceCredentialStore.saveDeviceId(this, id);
                runOnUiThread(() -> {
                    pairingCode.setText("");
                    status.setText("تم ربط الهاتف بنجاح\nDevice ID: " + id);
                });
            } catch (Exception e) {
                runOnUiThread(() -> status.setText("فشل الربط: " + safeMessage(e)));
            }
        });
    }

    private void sendHeartbeat() {
        final String base;
        final String token;
        try {
            base = baseUrl();
            token = DeviceCredentialStore.load(this);
        } catch (Exception e) {
            status.setText("تعذر قراءة بيانات الربط: " + safeMessage(e));
            return;
        }
        if (token == null) {
            status.setText("اربط الهاتف أولًا باستخدام رمز من بوت Telegram");
            return;
        }
        status.setText("جارٍ اختبار الاتصال...");
        network.execute(() -> {
            try {
                JSONObject response = requestJson(base + "/v1/device/heartbeat", "POST",
                        new JSONObject(), token);
                runOnUiThread(() -> status.setText("الاتصال يعمل ✓\nDevice ID: "
                        + response.optString("deviceId")));
            } catch (Exception e) {
                runOnUiThread(() -> status.setText("فشل الاتصال: " + safeMessage(e)));
            }
        });
    }

    private JSONObject requestJson(String address, String method, JSONObject body, String bearer)
            throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setRequestMethod(method);
        connection.setConnectTimeout(12000);
        connection.setReadTimeout(12000);
        connection.setRequestProperty("Accept", "application/json");
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        if (bearer != null) connection.setRequestProperty("Authorization", "Bearer " + bearer);
        if (body != null) {
            connection.setDoOutput(true);
            byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream output = connection.getOutputStream()) { output.write(bytes); }
        }
        int statusCode = connection.getResponseCode();
        InputStream stream = statusCode >= 200 && statusCode < 300
                ? connection.getInputStream() : connection.getErrorStream();
        StringBuilder text = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) text.append(line);
        } finally {
            connection.disconnect();
        }
        JSONObject result = new JSONObject(text.toString());
        if (statusCode < 200 || statusCode >= 300) {
            throw new IllegalStateException(result.optString("error", "HTTP " + statusCode));
        }
        return result;
    }

    private String safeMessage(Exception error) {
        String message = error.getMessage();
        return message == null ? "خطأ غير معروف" : message;
    }

    private void openMediaPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "video/*"});
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        startActivityForResult(intent, REQUEST_MEDIA);
    }

    private void requestNotifications() {
        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFICATIONS);
        } else {
            status.setText("إذن الإشعارات متاح بالفعل أو غير مطلوب على هذا الإصدار");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_MEDIA && resultCode == RESULT_OK && data != null) {
            ArrayList<Uri> selected = new ArrayList<>();
            if (data.getClipData() != null) {
                for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                    selected.add(data.getClipData().getItemAt(i).getUri());
                }
            } else if (data.getData() != null) {
                selected.add(data.getData());
            }
            int persisted = 0;
            for (Uri uri : selected) {
                try {
                    getContentResolver().takePersistableUriPermission(
                            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    persisted++;
                } catch (SecurityException ignored) {
                    // Some document providers do not offer persistable grants.
                }
            }
            status.setText("تم اختيار " + selected.size() + " ملف. صلاحية قراءة محفوظة لـ "
                    + persisted + " ملف — لم يتم رفع أو مشاركة أي ملف.");
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_NOTIFICATIONS) {
            boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            status.setText(granted ? "تم السماح بإشعارات التطبيق" : "لم يتم السماح بإشعارات التطبيق");
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        network.shutdown();
    }
}
