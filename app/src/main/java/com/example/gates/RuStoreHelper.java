package com.example.gates;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.lang.ref.WeakReference;

import ru.rustore.sdk.appupdate.manager.factory.RuStoreAppUpdateManagerFactory;
import ru.rustore.sdk.appupdate.model.AppUpdateOptions;
import ru.rustore.sdk.appupdate.model.AppUpdateType;
import ru.rustore.sdk.appupdate.model.InstallStatus;
import ru.rustore.sdk.appupdate.model.UpdateAvailability;
import ru.rustore.sdk.review.RuStoreReviewManagerFactory;

/**
 * Обновление и отзывы через RuStore.
 * Если RuStore на телефоне нет (приложение поставлено не из магазина),
 * всё молча пропускается: пользователь ничего не замечает.
 */
final class RuStoreHelper {
    private static final String TAG = "RuStoreHelper";

    // После скольких успешных звонков один раз попросить оценку.
    private static final int REVIEW_AFTER_CALLS = 10;
    // Как часто проверять обновление (раз в сутки).
    private static final long UPDATE_CHECK_INTERVAL_MS = 24L * 60 * 60 * 1000;

    private static final Handler UI = new Handler(Looper.getMainLooper());
    private static WeakReference<Activity> current = new WeakReference<>(null);

    private RuStoreHelper() {}

    // ---------- счётчик звонков ----------

    static void countCall(Context c) {
        SharedPreferences p = GateStore.prefs(c);
        p.edit().putInt("calls_ok", p.getInt("calls_ok", 0) + 1).apply();
    }

    // ---------- обновление ----------

    static void checkUpdate(Activity a) {
        current = new WeakReference<>(a);
        SharedPreferences p = GateStore.prefs(a);
        long now = System.currentTimeMillis();
        if (now - p.getLong("upd_check", 0) < UPDATE_CHECK_INTERVAL_MS) return;
        try {
            var m = RuStoreAppUpdateManagerFactory.INSTANCE.create(a.getApplicationContext());

            // Когда обновление скачано — спросить, ставить ли сейчас.
            m.registerListener(state -> {
                if (state.getInstallStatus() != InstallStatus.DOWNLOADED) return;
                UI.post(() -> {
                    Activity act = current.get();
                    if (act == null || act.isFinishing()) return;
                    new AlertDialog.Builder(act)
                            .setTitle("Обновление загружено")
                            .setMessage("Установить новую версию сейчас? Приложение перезапустится.")
                            .setPositiveButton("Установить", (d, w) ->
                                    m.completeUpdate(new AppUpdateOptions.Builder()
                                                    .appUpdateType(AppUpdateType.FLEXIBLE).build())
                                            .addOnFailureListener(t -> Log.w(TAG, "completeUpdate", t)))
                            .setNegativeButton("Позже", null)
                            .show();
                });
            });

            m.getAppUpdateInfo()
                    .addOnSuccessListener(info -> {
                        p.edit().putLong("upd_check", now).apply();
                        if (info.getUpdateAvailability() == UpdateAvailability.UPDATE_AVAILABLE) {
                            m.startUpdateFlow(info, new AppUpdateOptions.Builder().build())
                                    .addOnFailureListener(t -> Log.w(TAG, "startUpdateFlow", t));
                        }
                    })
                    .addOnFailureListener(t -> Log.w(TAG, "getAppUpdateInfo", t));
        } catch (Throwable t) {
            Log.w(TAG, "update check failed", t);
        }
    }

    // ---------- оценка ----------

    static void maybeAskReview(Activity a) {
        if (a.isFinishing()) return;
        SharedPreferences p = GateStore.prefs(a);
        if (p.getBoolean("review_asked", false)) return;
        if (p.getInt("calls_ok", 0) < REVIEW_AFTER_CALLS) return;
        try {
            var m = RuStoreReviewManagerFactory.INSTANCE.create(a.getApplicationContext());
            m.requestReviewFlow()
                    .addOnSuccessListener(info -> {
                        p.edit().putBoolean("review_asked", true).apply();
                        m.launchReviewFlow(info)
                                .addOnFailureListener(t -> Log.w(TAG, "launchReviewFlow", t));
                    })
                    .addOnFailureListener(t -> Log.w(TAG, "requestReviewFlow", t));
        } catch (Throwable t) {
            Log.w(TAG, "review failed", t);
        }
    }
}
