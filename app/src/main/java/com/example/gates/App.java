package com.example.gates;

import android.app.Application;

import io.appmetrica.analytics.AppMetrica;
import io.appmetrica.analytics.AppMetricaConfig;

/**
 * Запускается при любом старте приложения, в том числе когда пользователь
 * нажимает кнопку на виджете и главный экран не открывается.
 */
public class App extends Application {

    // Ключ AppMetrica (публичный: он вшивается в любое приложение и не даёт доступа к данным).
    private static final String APPMETRICA_API_KEY = "5fdf787c-d529-4093-9806-4d001cf6e26f";

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            AppMetricaConfig config = AppMetricaConfig.newConfigBuilder(APPMETRICA_API_KEY)
                    .withLocationTracking(false)
                    .build();
            AppMetrica.activate(this, config);
            AppMetrica.enableActivityAutoTracking(this);
        } catch (Throwable ignored) {
            // Аналитика не должна мешать работе приложения.
        }
    }
}
