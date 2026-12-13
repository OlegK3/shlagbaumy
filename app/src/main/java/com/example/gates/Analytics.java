package com.example.gates;

import io.appmetrica.analytics.AppMetrica;

/**
 * Отправка событий в AppMetrica. Только имена событий, без параметров:
 * ни номера, ни названия, ни адреса шлагбаумов никуда не передаются.
 * События складываются в очередь SDK и отправляются в фоне, поэтому звонок
 * и виджеты не ждут сети; без интернета события отправятся позже.
 */
final class Analytics {
    private Analytics() {}

    static void event(String name) {
        try {
            AppMetrica.reportEvent(name);
        } catch (Throwable ignored) {
            // Аналитика не должна ломать основной сценарий.
        }
    }
}
