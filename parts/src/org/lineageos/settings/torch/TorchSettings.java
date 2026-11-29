/*
 * Copyright (C) 2018 The Asus-SDM660 Project
 * Copyright (C) 2017-2021 The LineageOS Project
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

package org.lineageos.settings.torch;

import android.os.Bundle;
import androidx.preference.Preference;

import com.android.settingslib.widget.SettingsBasePreferenceFragment;

import org.lineageos.settings.preferences.CustomSeekBarPreference;
import org.lineageos.settings.preferences.FileUtils;

import org.lineageos.settings.R;

public class TorchSettings extends SettingsBasePreferenceFragment implements
        Preference.OnPreferenceChangeListener {

    public static final String KEY_TORCH_BRIGHTNESS = "torch_brightness";

    /*
     * TB8703N only has one flash LED, wired to PMI8950 channel 0 (the rear
     * imx219 uses pmi8950_flash0 + pmi8950_torch0 in the device tree).
     * Channel 1 is unused, so there is exactly one node to control.
     *
     * max_brightness is the per-channel current limit in mA: the driver
     * (drivers/leds/leds-qpnp-flash.c) sets cdev.max_brightness from
     * "qcom,max-current" and clamps every brightness request to it.
     */
    public static final String TORCH_BRIGHTNESS_PATH =
            "/sys/devices/platform/soc/200f000.qcom,spmi/spmi-0/spmi0-03"
            + "/200f000.qcom,spmi:qcom,pmi8950@3:qcom,leds@d300/leds/led:torch_0/max_brightness";

    /* qcom,max-current / qcom,current of pmi8950_torch0 in the device tree. */
    public static final int TORCH_MAX_CURRENT = 200;
    public static final int TORCH_DEFAULT_CURRENT = 120;

    private CustomSeekBarPreference mTorchBrightness;

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.torch_settings, rootKey);

        mTorchBrightness = (CustomSeekBarPreference) findPreference(KEY_TORCH_BRIGHTNESS);
        if (mTorchBrightness == null) {
            return;
        }
        // Grey the slider out instead of silently failing when init has not
        // handed the node over to the system group (or a build has no such LED).
        mTorchBrightness.setEnabled(FileUtils.fileWritable(TORCH_BRIGHTNESS_PATH));
        mTorchBrightness.setOnPreferenceChangeListener(this);
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object value) {
        if (KEY_TORCH_BRIGHTNESS.equals(preference.getKey())) {
            FileUtils.setValue(TORCH_BRIGHTNESS_PATH, (int) value);
        }
        return true;
    }
}
