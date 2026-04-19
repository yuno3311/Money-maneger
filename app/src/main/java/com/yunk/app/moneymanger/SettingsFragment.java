package com.yunk.app.moneymanger;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.fragment.app.Fragment;
import android.content.Context;
import android.content.SharedPreferences;
import androidx.appcompat.widget.SwitchCompat;

public class SettingsFragment extends Fragment {
    private SwitchCompat switchNotifications;
    private SharedPreferences sharedPreferences;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_settings, container, false);
        
        switchNotifications = view.findViewById(R.id.switch_notifications);
        sharedPreferences = getActivity().getSharedPreferences("Settings", Context.MODE_PRIVATE);
        
        boolean isNotifyEnabled = sharedPreferences.getBoolean("goal_notifications", true);
        switchNotifications.setChecked(isNotifyEnabled);
        
        switchNotifications.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sharedPreferences.edit().putBoolean("goal_notifications", isChecked).apply();
        });
        
        return view;
    }
}