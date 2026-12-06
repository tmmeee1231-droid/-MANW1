package com.manw.shadowcontrol;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;

public class MainActivity extends Activity {
    private static final int REQUEST_MEDIA = 4101;
    private static final int REQUEST_NOTIFICATIONS = 4102;
    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildScreen();
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(28, 48, 28, 28);
        root.setBackgroundColor(0xFF090909);

        TextView brand = new TextView(this);
        brand.setText("🦅 MANW\nSHADOW CONTROL");
        brand.setTextColor(0xFFFF3030);
        brand.setTextSize(28);
        brand.setGravity(Gravity.CENTER);
        brand.setPadding(0, 24, 0, 12);
        root.addView(brand, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView intro = new TextView(this);
        intro.setText("إدارة أجهزتك الشخصية بموافقتك\nاختر الميزة التي تريد استخدامها");
        intro.setTextColor(0xFFE8E8E8);
        intro.setTextSize(16);
        intro.setGravity(Gravity.CENTER);
        intro.setPadding(0, 12, 0, 32);
        root.addView(intro);

        Button media = makeButton("اختيار صور أو فيديوهات");
        media.setOnClickListener(v -> openMediaPicker());
        root.addView(media, buttonParams());

        Button notifications = makeButton("تفعيل إشعارات التطبيق");
        notifications.setOnClickListener(v -> requestNotifications());
        root.addView(notifications, buttonParams());

        status = new TextView(this);
        status.setText("الحالة: التطبيق جاهز — لم يتم ربط أي جهاز بعد");
        status.setTextColor(0xFFBDBDBD);
        status.setTextSize(14);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 28, 0, 0);
        root.addView(status);

        setContentView(root);
    }

    private Button makeButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextColor(0xFFFFFFFF);
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFB71C1C));
        return button;
    }

    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 10, 0, 10);
        return params;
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
}
