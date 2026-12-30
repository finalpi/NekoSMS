package com.crossbowffs.nekosms.utils;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArraySet;

import io.github.libxposed.service.HookedTarget;
import io.github.libxposed.service.XposedService;
import io.github.libxposed.service.XposedServiceHelper;

public final class XposedUtils {
    public interface ServiceStateListener {
        void onServiceStateChanged();
    }

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static final CopyOnWriteArraySet<ServiceStateListener> LISTENERS = new CopyOnWriteArraySet<>();

    private static volatile boolean sInitialized = false;
    private static volatile XposedService sService = null;

    private XposedUtils() { }

    public static void init() {
        if (sInitialized) {
            return;
        }
        synchronized (XposedUtils.class) {
            if (sInitialized) {
                return;
            }
            sInitialized = true;
            try {
                XposedServiceHelper.registerListener(new XposedServiceHelper.OnServiceListener() {
                    @Override
                    public void onServiceBind(@NonNull XposedService service) {
                        sService = service;
                        Xlog.i("Connected to Xposed service: %s %s (API %d)",
                            service.getFrameworkName(),
                            service.getFrameworkVersion(),
                            service.getApiVersion());
                        notifyListeners();
                    }

                    @Override
                    public void onServiceDied(@NonNull XposedService service) {
                        if (sService == service) {
                            sService = null;
                        }
                        Xlog.w("Xposed service connection died");
                        notifyListeners();
                    }
                });
            } catch (Throwable t) {
                Xlog.e("Failed to register XposedServiceHelper listener", t);
            }
        }
    }

    private static void notifyListeners() {
        MAIN_HANDLER.post(() -> {
            for (ServiceStateListener listener : LISTENERS) {
                listener.onServiceStateChanged();
            }
        });
    }

    public static void addListener(@NonNull ServiceStateListener listener) {
        LISTENERS.add(listener);
    }

    public static void removeListener(@NonNull ServiceStateListener listener) {
        LISTENERS.remove(listener);
    }

    public static boolean isModuleEnabled() {
        return sService != null;
    }

    public static boolean isModuleUpdated() {
        XposedService service = sService;
        if (service == null) {
            return false;
        }
        try {
            if (service.getApiVersion() >= XposedService.API_102) {
                List<HookedTarget> targets = service.getRunningTargets();
                for (HookedTarget target : targets) {
                    if (target.getState() == HookedTarget.State.STALE) {
                        return true;
                    }
                }
            }
        } catch (Throwable t) {
            Xlog.w("Failed to query Xposed running targets", t);
        }
        return false;
    }

    @Nullable
    public static String getFrameworkSummary() {
        XposedService service = sService;
        if (service == null) {
            return null;
        }
        try {
            return service.getFrameworkName() + " " + service.getFrameworkVersion()
                + " (API " + service.getApiVersion() + ")";
        } catch (Throwable t) {
            Xlog.w("Failed to read Xposed framework summary", t);
            return null;
        }
    }
}
