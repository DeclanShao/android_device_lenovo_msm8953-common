/*
 * Copyright (C) 2026 The LineageOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License
 */

package org.lineageos.settings.cpu;

import android.content.Context;
import android.content.SharedPreferences;

import org.lineageos.settings.preferences.FileUtils;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;

public final class CpuOcUtils {

    public static final String PREFS_NAME = "cpu_oc";
    public static final String KEY_ENABLED = "enabled";
    public static final String KEY_STOCK = "stock_khz";

    /*
     * qcom,cpufreq-table in msm8953.dtsi tops out at 2208000 kHz, one step above
     * the 2016000 kHz Snapdragon 625 ceiling. The kernel comes up with the whole
     * table enabled, so this switch never lowers anything by itself: turning it
     * off writes back whatever ceiling was in effect when it was turned on.
     */
    public static final int OC_MAX_KHZ = 2208000;

    private static final String MAX_FREQ_NODE =
            "/sys/devices/system/cpu/cpu%d/cpufreq/scaling_max_freq";
    private static final int CPU_COUNT = 8;

    private CpuOcUtils() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static boolean isEnabled(Context context) {
        return prefs(context).getBoolean(KEY_ENABLED, false);
    }

    /** Ceiling currently in effect, or 0 when no cpufreq node can be read. */
    public static int readCurrentKhz() {
        for (int cpu = 0; cpu < CPU_COUNT; cpu++) {
            File node = new File(String.format(MAX_FREQ_NODE, cpu));
            if (!node.exists()) {
                continue;
            }
            try (BufferedReader reader = new BufferedReader(new FileReader(node))) {
                String line = reader.readLine();
                if (line != null) {
                    return Integer.parseInt(line.trim());
                }
            } catch (IOException | NumberFormatException e) {
                // try the next core
            }
        }
        return 0;
    }

    private static void writeKhz(int khz) {
        for (int cpu = 0; cpu < CPU_COUNT; cpu++) {
            FileUtils.setValue(String.format(MAX_FREQ_NODE, cpu), khz);
        }
    }

    /** Re-applies the user's choice at boot; nothing happens when it is off. */
    public static void apply(Context context) {
        if (isEnabled(context)) {
            writeKhz(OC_MAX_KHZ);
        }
    }

    public static boolean setEnabled(Context context, boolean enabled) {
        SharedPreferences prefs = prefs(context);
        if (enabled) {
            int stock = readCurrentKhz();
            if (stock > 0 && stock != OC_MAX_KHZ) {
                prefs.edit().putInt(KEY_STOCK, stock).apply();
            }
            writeKhz(OC_MAX_KHZ);
        } else {
            int stock = prefs.getInt(KEY_STOCK, 0);
            if (stock > 0) {
                writeKhz(stock);
            }
        }
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply();
        return true;
    }
}
