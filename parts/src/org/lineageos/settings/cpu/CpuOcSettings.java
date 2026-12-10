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

import android.os.Bundle;
import android.widget.Toast;

import androidx.preference.Preference;
import androidx.preference.SwitchPreference;

import com.android.settingslib.widget.SettingsBasePreferenceFragment;

import org.lineageos.settings.R;

public class CpuOcSettings extends SettingsBasePreferenceFragment
        implements Preference.OnPreferenceChangeListener {

    private static final String KEY_CPU_OC = "cpu_oc";

    private SwitchPreference mCpuOc;

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.cpu_oc_settings, rootKey);

        mCpuOc = findPreference(KEY_CPU_OC);
        if (mCpuOc == null) {
            return;
        }
        mCpuOc.setChecked(CpuOcUtils.isEnabled(requireContext()));
        mCpuOc.setOnPreferenceChangeListener(this);
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        if (!KEY_CPU_OC.equals(preference.getKey())) {
            return false;
        }
        boolean enabled = (Boolean) newValue;
        if (CpuOcUtils.setEnabled(requireContext(), enabled)) {
            return true;
        }
        // Returning false keeps the switch where it was, so the user never sees
        // an "on" state that the kernel silently refused.
        int message = CpuOcUtils.isOcStepAvailable()
                ? R.string.cpu_oc_write_failed
                : R.string.cpu_oc_unsupported;
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
        return false;
    }
}
