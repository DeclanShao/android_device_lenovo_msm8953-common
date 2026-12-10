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

    /*
     * The 625 ships as a speed0/speed2 part: qcom,speed0-bin-v0-cl in
     * msm8953.dtsi stops at 2016000 kHz, and that is the ceiling the silicon was
     * binned for. qcom,cpufreq-table carries one more step, 2208000, which the
     * speed7 part owns; asking cpufreq for it is the overclock.
     *
     * Stock therefore means 2016000, not "whatever the kernel came up with":
     * cpufreq-platdev programs policy->max with the last entry of the table, so
     * without help the ceiling sits on the 2208 step from the first second.
     */
    public static final int STOCK_MAX_KHZ = 2016000;
    public static final int OC_MAX_KHZ = 2208000;

    /*
     * msm8953 exposes two cluster policies, so both have to be written. The
     * per-CPU paths are written as well because a policy directory disappears
     * once every core in its cluster is offline, and the ceiling would then be
     * left behind at the overclocked value for the next time it comes up.
     */
    private static final String POLICY_MAX_FREQ =
            "/sys/devices/system/cpu/cpufreq/policy%d/scaling_max_freq";
    private static final String POLICY_AVAILABLE =
            "/sys/devices/system/cpu/cpufreq/policy%d/scaling_available_frequencies";
    private static final String CPU_MAX_FREQ =
            "/sys/devices/system/cpu/cpu%d/cpufreq/scaling_max_freq";
    private static final int POLICY_COUNT = 2;
    private static final int CPU_COUNT = 8;

    private CpuOcUtils() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static boolean isEnabled(Context context) {
        return prefs(context).getBoolean(KEY_ENABLED, false);
    }

    private static String readString(String path) {
        File node = new File(path);
        if (!node.exists()) {
            return null;
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(node))) {
            return reader.readLine();
        } catch (IOException e) {
            return null;
        }
    }

    private static int readInt(String path) {
        String line = readString(path);
        if (line == null) {
            return 0;
        }
        try {
            return Integer.parseInt(line.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Ceiling currently in effect, or 0 when no cpufreq node can be read. */
    public static int readCurrentKhz() {
        for (int policy = 0; policy < POLICY_COUNT; policy++) {
            int khz = readInt(String.format(POLICY_MAX_FREQ, policy));
            if (khz > 0) {
                return khz;
            }
        }
        return readInt(String.format(CPU_MAX_FREQ, 0));
    }

    /** Whether the kernel's frequency table actually carries the 2208 step. */
    public static boolean isOcStepAvailable() {
        String step = String.valueOf(OC_MAX_KHZ);
        for (int policy = 0; policy < POLICY_COUNT; policy++) {
            String list = readString(String.format(POLICY_AVAILABLE, policy));
            if (list != null && list.contains(step)) {
                return true;
            }
        }
        return false;
    }

    private static void writeKhz(int khz) {
        for (int policy = 0; policy < POLICY_COUNT; policy++) {
            FileUtils.setValue(String.format(POLICY_MAX_FREQ, policy), khz);
        }
        for (int cpu = 0; cpu < CPU_COUNT; cpu++) {
            FileUtils.setValue(String.format(CPU_MAX_FREQ, cpu), khz);
        }
    }

    /** Applies the stored choice; turning it off restores the stock ceiling. */
    public static void apply(Context context) {
        writeKhz(isEnabled(context) ? OC_MAX_KHZ : STOCK_MAX_KHZ);
    }

    public static boolean setEnabled(Context context, boolean enabled) {
        int target = enabled ? OC_MAX_KHZ : STOCK_MAX_KHZ;
        if (enabled && !isOcStepAvailable()) {
            return false;
        }
        writeKhz(target);
        if (readCurrentKhz() != target) {
            writeKhz(STOCK_MAX_KHZ);
            prefs(context).edit().putBoolean(KEY_ENABLED, false).apply();
            return false;
        }
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply();
        return true;
    }
}
