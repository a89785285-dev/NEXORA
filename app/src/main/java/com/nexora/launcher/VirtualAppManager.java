package com.nexora.launcher;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Reflection-based bridge to the optional VirtualApp engine.
 * Reflection keeps the normal host-only build independent from the engine module.
 */
public final class VirtualAppManager {
    private static final String CORE = "com.lody.virtual.client.core.VirtualCore";

    private VirtualAppManager() {}

    public static final class VirtualApp {
        public final String packageName;
        public final String label;

        VirtualApp(String packageName, String label) {
            this.packageName = packageName;
            this.label = label;
        }
    }

    private static Object core() throws Exception {
        Class<?> type = Class.forName(CORE);
        return type.getMethod("get").invoke(null);
    }

    public static List<VirtualApp> getInstalledApps(Context context) throws Exception {
        Object core = core();
        Method listMethod = core.getClass().getMethod("getInstalledApps", int.class);
        Object value = listMethod.invoke(core, 0);
        if (!(value instanceof List)) return Collections.emptyList();

        List<VirtualApp> result = new ArrayList<>();
        for (Object installed : (List<?>) value) {
            try {
                String packageName = (String) installed.getClass()
                        .getField("packageName").get(installed);
                ApplicationInfo info = (ApplicationInfo) installed.getClass()
                        .getMethod("getApplicationInfo", int.class).invoke(installed, 0);
                if (info == null) continue;
                CharSequence label = info.loadLabel(context.getPackageManager());
                result.add(new VirtualApp(packageName,
                        label == null ? packageName : label.toString()));
            } catch (Throwable ignored) {
                // Skip malformed or unavailable package records, not the entire list.
            }
        }
        return result;
    }

    public static String installApk(Context context, Uri apkUri) throws Exception {
        File target = new File(context.getCacheDir(),
                "nexora-import-" + System.currentTimeMillis() + ".apk");
        try (InputStream input = context.getContentResolver().openInputStream(apkUri);
             FileOutputStream output = new FileOutputStream(target)) {
            if (input == null) throw new IllegalStateException("تعذر فتح ملف APK المحدد.");
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = input.read(buffer)) != -1) output.write(buffer, 0, read);
        }

        try {
            Object core = core();
            Object installResult = core.getClass()
                    .getMethod("installPackage", String.class, int.class)
                    .invoke(core, target.getAbsolutePath(), 0);
            boolean success = installResult.getClass().getField("isSuccess")
                    .getBoolean(installResult);
            if (!success) {
                Object error = installResult.getClass().getField("error").get(installResult);
                throw new IllegalStateException(error == null
                        ? "رفض محرك البيئة تثبيت ملف APK." : error.toString());
            }
            Object packageName = installResult.getClass().getField("packageName")
                    .get(installResult);
            return packageName == null ? "" : packageName.toString();
        } finally {
            // VirtualApp copies the APK into its private package storage during install.
            // Delete only the temporary import copy.
            //noinspection ResultOfMethodCallIgnored
            target.delete();
        }
    }

    public static void launch(Context context, String packageName) throws Exception {
        Object core = core();
        Intent intent = (Intent) core.getClass()
                .getMethod("getLaunchIntent", String.class, int.class)
                .invoke(core, packageName, 0);
        if (intent == null) {
            throw new IllegalStateException("لا يوجد نشاط تشغيل لهذا التطبيق داخل البيئة.");
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }
}
