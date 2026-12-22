package com.nexora.launcher;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;

/**
 * Boots the optional VirtualApp engine when the engine library is packaged.
 * Reflection keeps the ordinary launcher build compilable when the engine
 * source is not present; in that case the app records an explicit unavailable
 * state instead of pretending that virtualization is active.
 */
public final class NexoraApplication extends Application {
    private static final String TAG = "NEXORA-Engine";
    private static final String CORE = "com.lody.virtual.client.core.VirtualCore";
    private static final String INITIALIZER =
            "com.nexora.virtual.NexoraVirtualInitializer";
    private static final String PREFS = "nexora_virtual_engine";

    private Object virtualCore;
    private Class<?> virtualCoreClass;
    private boolean startupSucceeded;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        try {
            virtualCoreClass = Class.forName(CORE);
            virtualCore = virtualCoreClass.getMethod("get").invoke(null);
            configureEngineDefaults();
            virtualCoreClass.getMethod("startup", Context.class)
                    .invoke(virtualCore, base);
            startupSucceeded = true;
            state(base).edit()
                    .putBoolean("startup_succeeded", true)
                    .remove("startup_error")
                    .apply();
            Log.i(TAG, "VirtualApp startup completed");
        } catch (Throwable error) {
            Throwable cause = unwrap(error);
            startupSucceeded = false;
            state(base).edit()
                    .putBoolean("startup_succeeded", false)
                    .putBoolean("initialized", false)
                    .putString("startup_error", cause.toString())
                    .apply();
            Log.e(TAG, "VirtualApp startup failed; launcher remains available", cause);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        if (!startupSucceeded || virtualCore == null || virtualCoreClass == null) {
            return;
        }
        try {
            Class<?> initializerType = Class.forName(
                    "com.lody.virtual.client.core.VirtualCore$VirtualInitializer");
            Class<?> nexoraInitializer = Class.forName(INITIALIZER);
            Constructor<?> constructor = nexoraInitializer.getConstructor(
                    Application.class, virtualCoreClass);
            Object initializer = constructor.newInstance(this, virtualCore);
            virtualCoreClass.getMethod("initialize", initializerType)
                    .invoke(virtualCore, initializer);
            state(this).edit()
                    .putBoolean("initialized", true)
                    .remove("initialize_error")
                    .apply();
            Log.i(TAG, "VirtualApp initializer completed");
        } catch (Throwable error) {
            Throwable cause = unwrap(error);
            state(this).edit()
                    .putBoolean("initialized", false)
                    .putString("initialize_error", cause.toString())
                    .apply();
            Log.e(TAG, "VirtualApp initialization failed", cause);
        }
    }

    private static void configureEngineDefaults() {
        try {
            Class<?> settings = Class.forName("com.lody.virtual.client.stub.VASettings");
            settings.getField("ENABLE_IO_REDIRECT").setBoolean(null, true);
            settings.getField("ENABLE_INNER_SHORTCUT").setBoolean(null, false);
            Log.i(TAG, "VirtualApp default settings applied");
        } catch (Throwable error) {
            Log.w(TAG, "Could not apply optional VirtualApp defaults", error);
        }
    }

    private static SharedPreferences state(Context context) {
        return context.getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    private static Throwable unwrap(Throwable error) {
        Throwable current = error;
        while (current instanceof InvocationTargetException
                && ((InvocationTargetException) current).getTargetException() != null) {
            current = ((InvocationTargetException) current).getTargetException();
        }
        return current;
    }
}
