/*
 * Copyright (C) 2015 The CyanogenMod Project
 *               2017-2022 The LineageOS Project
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
 * limitations under the License.
 */

package org.lineageos.settings;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.provider.Settings;

import org.lineageos.settings.appopt.AppOptimizationUtils;
import org.lineageos.settings.cpu.CpuOcUtils;
import org.lineageos.settings.doze.DozeUtils;
import org.lineageos.settings.preferences.FileUtils;
import org.lineageos.settings.torch.TorchSettings;
import org.lineageos.settings.vibration.VibratorStrengthPreference;

public class BootCompletedReceiver extends BroadcastReceiver {

    private static final boolean DEBUG = false;
    private static final String TAG = "LenovoParts";

    @Override
    public void onReceive(final Context context, Intent intent) {

        if (DozeUtils.isDozeEnabled(context) && DozeUtils.sensorsEnabled(context)) {
            if (DEBUG) Log.d(TAG, "Starting Doze service");
            DozeUtils.startService(context);
        }

        VibratorStrengthPreference.restore(context);

        // init.parts.rc pins the ceiling to the stock 2016 MHz step at boot, so
        // lift it back to the overclocked step if the switch was left on.
        CpuOcUtils.apply(context);

        AppOptimizationUtils.registerUpdateReceiver(context);

        // SettingsProvider has no default for the animator scale, so match the
        // 0.8x window/transition defaults once without overriding user changes
        if (Settings.Global.getString(context.getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE) == null) {
            Settings.Global.putFloat(context.getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE, 0.8f);
        }

        // max_brightness is not persistent, re-apply the user's cap on every boot
        FileUtils.setValue(TorchSettings.TORCH_BRIGHTNESS_PATH,
                Settings.Secure.getInt(context.getContentResolver(),
                        TorchSettings.KEY_TORCH_BRIGHTNESS,
                        TorchSettings.TORCH_DEFAULT_CURRENT));

    }
}
