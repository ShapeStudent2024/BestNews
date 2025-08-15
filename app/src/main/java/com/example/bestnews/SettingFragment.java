package com.example.bestnews;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class SettingFragment extends Fragment {

    // API配置相关控件
    private RadioGroup platformRadioGroup;
    private RadioButton radioGoogle, radioThirdParty;
    private LinearLayout thirdPartyConfigLayout;
    private EditText editThirdPartyUrl, editThirdPartyToken;
    private TextView textConfigStatus;
    private Button btnSaveConfig, btnResetConfig, btnTestConnection;

    // 其他设置控件
    private TextView textVersionInfo;
    private Button btnClearCache, btnAbout;

    private APIConfig apiConfig;
    private CacheManager cacheManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_setting, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // 初始化服务
        apiConfig = new APIConfig(getContext());
        cacheManager = new CacheManager(getContext());

        // 初始化控件
        initViews(view);

        // 设置监听器
        setupListeners();

        // 加载当前配置
        loadCurrentConfig();

        // 更新状态显示
        updateConfigStatus();
    }

    private void initViews(View view) {
        // API配置控件
        platformRadioGroup = view.findViewById(R.id.radio_group_platform);
        radioGoogle = view.findViewById(R.id.radio_google);
        radioThirdParty = view.findViewById(R.id.radio_third_party);
        thirdPartyConfigLayout = view.findViewById(R.id.layout_third_party_config);
        editThirdPartyUrl = view.findViewById(R.id.edit_third_party_url);
        editThirdPartyToken = view.findViewById(R.id.edit_third_party_token);
        textConfigStatus = view.findViewById(R.id.text_config_status);
        btnSaveConfig = view.findViewById(R.id.btn_save_config);
        btnResetConfig = view.findViewById(R.id.btn_reset_config);
        btnTestConnection = view.findViewById(R.id.btn_test_connection);

        // 其他设置控件
        textVersionInfo = view.findViewById(R.id.text_version_info);
        btnClearCache = view.findViewById(R.id.btn_clear_cache);
        btnAbout = view.findViewById(R.id.btn_about);

        // 设置版本信息
        textVersionInfo.setText(getString(R.string.app_version_info));
    }

    private void setupListeners() {
        // 平台选择监听器
        platformRadioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            updateThirdPartyConfigVisibility();
        });

        // 保存配置按钮
        btnSaveConfig.setOnClickListener(v -> saveConfig());

        // 重置配置按钮
        btnResetConfig.setOnClickListener(v -> resetConfig());

        // 测试连接按钮
        btnTestConnection.setOnClickListener(v -> testConnection());

        // 清除缓存按钮
        btnClearCache.setOnClickListener(v -> clearCache());

        // 关于按钮
        btnAbout.setOnClickListener(v -> showAbout());
    }

    private void loadCurrentConfig() {
        // 加载平台选择
        int currentPlatform = apiConfig.getCurrentPlatform();
        if (currentPlatform == APIConfig.PLATFORM_GOOGLE) {
            radioGoogle.setChecked(true);
        } else {
            radioThirdParty.setChecked(true);
        }

        // 加载第三方API配置
        editThirdPartyUrl.setText(apiConfig.getThirdPartyUrl());
        editThirdPartyToken.setText(apiConfig.getThirdPartyToken());

        // 更新第三方配置可见性
        updateThirdPartyConfigVisibility();
    }

    private void updateThirdPartyConfigVisibility() {
        if (radioThirdParty.isChecked()) {
            thirdPartyConfigLayout.setVisibility(View.VISIBLE);
        } else {
            thirdPartyConfigLayout.setVisibility(View.GONE);
        }
    }

    private void saveConfig() {
        try {
            // 保存平台选择
            int selectedPlatform = radioGoogle.isChecked() ?
                    APIConfig.PLATFORM_GOOGLE : APIConfig.PLATFORM_THIRD_PARTY;
            apiConfig.setPlatform(selectedPlatform);

            // 如果选择了第三方API，保存配置
            if (selectedPlatform == APIConfig.PLATFORM_THIRD_PARTY) {
                String url = editThirdPartyUrl.getText().toString().trim();
                String token = editThirdPartyToken.getText().toString().trim();

                if (TextUtils.isEmpty(url)) {
                    editThirdPartyUrl.setError(getString(R.string.api_url_required));
                    return;
                }

                if (TextUtils.isEmpty(token)) {
                    editThirdPartyToken.setError(getString(R.string.api_key_required));
                    return;
                }

                apiConfig.setThirdPartyUrl(url);
                apiConfig.setThirdPartyToken(token);
            }

            updateConfigStatus();
            Toast.makeText(getContext(), getString(R.string.api_config_saved), Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            Toast.makeText(getContext(), getString(R.string.api_config_save_failed, e.getMessage()),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void resetConfig() {
        apiConfig.resetToDefault();
        loadCurrentConfig();
        updateConfigStatus();
        Toast.makeText(getContext(), getString(R.string.api_config_reset), Toast.LENGTH_SHORT).show();
    }

    private void testConnection() {
        btnTestConnection.setEnabled(false);
        btnTestConnection.setText(getString(R.string.btn_testing));

        // 创建一个简单的测试新闻对象
        News testNews = new News();
        testNews.setId(0);
        testNews.setTitle("Test Title");
        testNews.setText("This is a test content to verify if the API connection is working properly. The test content is long enough to trigger AI summary generation.");

        // 使用当前配置测试AI服务
        AIService aiService = new AIService(getContext());
        aiService.generateSummary(testNews, new AIService.SummaryCallback() {
            @Override
            public void onSuccess(String summary) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        btnTestConnection.setEnabled(true);
                        btnTestConnection.setText(getString(R.string.btn_test_connection));
                        Toast.makeText(getContext(), getString(R.string.api_test_success), Toast.LENGTH_SHORT).show();
                        updateConfigStatus();
                    });
                }
            }

            @Override
            public void onError(String error) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        btnTestConnection.setEnabled(true);
                        btnTestConnection.setText(getString(R.string.btn_test_connection));
                        Toast.makeText(getContext(), getString(R.string.api_test_failed, error),
                                Toast.LENGTH_LONG).show();
                        updateConfigStatus();
                    });
                }
            }
        });
    }

    private void updateConfigStatus() {
        String platformName = apiConfig.getPlatformName(getContext());
        boolean isValid = apiConfig.isConfigValid();

        if (isValid) {
            String status = getString(R.string.api_config_valid, platformName);
            textConfigStatus.setText(status);
            textConfigStatus.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
        } else {
            String status = getString(R.string.api_config_invalid, platformName);
            textConfigStatus.setText(status);
            textConfigStatus.setTextColor(getResources().getColor(android.R.color.holo_red_light));
        }
    }

    private void clearCache() {
        try {
            long summaryCount = cacheManager.getSummaryCacheCount();
            long translationCount = cacheManager.getTranslationCacheCount();

            cacheManager.clearCache();

            String message = getString(R.string.cache_cleared_success, summaryCount, translationCount);
            Toast.makeText(getContext(), message, Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            Toast.makeText(getContext(), getString(R.string.cache_clear_failed, e.getMessage()),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void showAbout() {
        String aboutText = getString(R.string.about_content);

        // 这里可以显示一个对话框或跳转到关于页面
        Toast.makeText(getContext(), aboutText, Toast.LENGTH_LONG).show();
    }
}