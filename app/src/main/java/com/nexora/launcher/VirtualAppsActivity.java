package com.nexora.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** A real package-management screen backed by the VirtualApp engine. */
public final class VirtualAppsActivity extends Activity {
    private static final int REQUEST_APK = 4102;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private LinearLayout appList;
    private TextView status;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(7, 11, 18));
        getWindow().setNavigationBarColor(Color.rgb(7, 11, 18));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(22, 22, 22, 18);
        root.setBackgroundColor(Color.rgb(7, 11, 18));

        TextView title = new TextView(this);
        title.setText("NEXORA  /  البيئة الافتراضية");
        title.setTextColor(Color.rgb(234, 247, 255));
        title.setTextSize(21);
        title.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(title);

        status = new TextView(this);
        status.setTextColor(Color.rgb(140, 165, 184));
        status.setTextSize(13);
        status.setPadding(0, 12, 0, 14);
        root.addView(status);

        Button importButton = button("استيراد ملف APK");
        importButton.setOnClickListener(v -> chooseApk());
        root.addView(importButton);

        Button refreshButton = button("تحديث التطبيقات الافتراضية");
        refreshButton.setOnClickListener(v -> refreshApps());
        root.addView(refreshButton);

        ScrollView scroll = new ScrollView(this);
        appList = new LinearLayout(this);
        appList.setOrientation(LinearLayout.VERTICAL);
        appList.setPadding(0, 14, 0, 0);
        scroll.addView(appList);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        setContentView(root);
        refreshApps();
    }

    private Button button(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextColor(Color.rgb(53, 215, 255));
        button.setAllCaps(false);
        return button;
    }

    private void chooseApk() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/vnd.android.package-archive");
        startActivityForResult(intent, REQUEST_APK);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_APK || resultCode != RESULT_OK || data == null
                || data.getData() == null) return;
        Uri uri = data.getData();
        status.setText("جارٍ تثبيت التطبيق داخل البيئة...");
        worker.execute(() -> {
            try {
                String packageName = VirtualAppManager.installApk(this, uri);
                runOnUiThread(() -> {
                    status.setText("اكتمل طلب التثبيت: " + packageName);
                    Toast.makeText(this, "تم تثبيت التطبيق داخل البيئة", Toast.LENGTH_LONG).show();
                    refreshApps();
                });
            } catch (Throwable error) {
                runOnUiThread(() -> status.setText("تعذر التثبيت: " + message(error)));
            }
        });
    }

    private void refreshApps() {
        status.setText("جارٍ قراءة التطبيقات المثبتة داخل البيئة...");
        worker.execute(() -> {
            try {
                List<VirtualAppManager.VirtualApp> apps =
                        VirtualAppManager.getInstalledApps(this);
                runOnUiThread(() -> {
                    appList.removeAllViews();
                    status.setText(apps.size() + " تطبيق داخل البيئة الافتراضية");
                    if (apps.isEmpty()) {
                        TextView empty = new TextView(this);
                        empty.setText("لا توجد تطبيقات افتراضية مثبتة بعد. استورد ملف APK للبدء.");
                        empty.setTextColor(Color.rgb(140, 165, 184));
                        empty.setPadding(4, 18, 4, 18);
                        appList.addView(empty);
                    }
                    for (VirtualAppManager.VirtualApp app : apps) {
                        TextView item = new TextView(this);
                        item.setText(app.label + "\n" + app.packageName + "\nاضغط للتشغيل");
                        item.setTextColor(Color.rgb(234, 247, 255));
                        item.setTextSize(14);
                        item.setPadding(16, 15, 16, 15);
                        item.setBackgroundColor(Color.rgb(16, 25, 39));
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                        lp.bottomMargin = 10;
                        appList.addView(item, lp);
                        item.setOnClickListener(v -> launch(app.packageName));
                    }
                });
            } catch (Throwable error) {
                runOnUiThread(() -> status.setText(
                        "محرك البيئة غير جاهز أو تعذر الوصول إليه: " + message(error)));
            }
        });
    }

    private void launch(String packageName) {
        status.setText("جارٍ تشغيل " + packageName + " داخل البيئة...");
        worker.execute(() -> {
            try {
                VirtualAppManager.launch(this, packageName);
                runOnUiThread(() -> status.setText("تم إرسال طلب تشغيل التطبيق."));
            } catch (Throwable error) {
                runOnUiThread(() -> status.setText("تعذر التشغيل: " + message(error)));
            }
        });
    }

    private static String message(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null && cause.getCause() != cause) cause = cause.getCause();
        return cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
    }

    @Override protected void onDestroy() {
        worker.shutdown();
        super.onDestroy();
    }
}
