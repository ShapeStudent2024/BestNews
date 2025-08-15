package com.example.bestnews;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

public class MainActivity extends AppCompatActivity {

    private Button btnHome, btnPodcast, btnSetting;
    private FragmentManager fragmentManager;
    private HomeFragment homeFragment;

    private SettingFragment settingFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize controls
        btnHome = findViewById(R.id.btn_home);
        btnSetting = findViewById(R.id.btn_setting);

        // Initialize Fragment manager
        fragmentManager = getSupportFragmentManager();
        homeFragment = new HomeFragment();

        settingFragment = new SettingFragment();

        // Default show HomeFragment
        showFragment(homeFragment);

        // Set bottom navigation button click events
        btnHome.setOnClickListener(v -> {
            showFragment(homeFragment);
            updateButtonState("home");
        });

        btnSetting.setOnClickListener(v -> {
            showFragment(settingFragment);
            updateButtonState("setting");
        });

        // Initialize button state
        updateButtonState("home");
    }

    private void showFragment(Fragment fragment) {
        FragmentTransaction transaction = fragmentManager.beginTransaction();
        transaction.replace(R.id.fragment_container, fragment);
        transaction.commit();
    }

    private void updateButtonState(String selectedTab) {
        // Reset all buttons
        resetButtonStyle(btnHome);
        resetButtonStyle(btnSetting);

        // Highlight selected button
        switch (selectedTab) {
            case "home":
                setActiveButtonStyle(btnHome);
                break;

            case "setting":
                setActiveButtonStyle(btnSetting);
                break;
        }
    }

    private void resetButtonStyle(Button button) {
        button.setBackgroundColor(getResources().getColor(android.R.color.darker_gray));
        button.setTextColor(getResources().getColor(android.R.color.white));
    }

    private void setActiveButtonStyle(Button button) {
        button.setBackgroundColor(getResources().getColor(android.R.color.holo_orange_light));
        button.setTextColor(getResources().getColor(android.R.color.white));
    }
}