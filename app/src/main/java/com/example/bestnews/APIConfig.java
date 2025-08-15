package com.example.bestnews;

import android.content.Context;
import android.content.SharedPreferences;

public class APIConfig {

    private static final String PREF_NAME = "api_config";
    private static final String KEY_PLATFORM = "platform";
    private static final String KEY_CUSTOM_URL = "custom_url";
    private static final String KEY_CUSTOM_TOKEN = "custom_token";

    // API平台类型
    public static final int PLATFORM_GOOGLE = 0;
    public static final int PLATFORM_THIRD_PARTY = 1;

    // Google AI Studio 配置
    private static final String GOOGLE_API_KEY = "key";
    private static final String GOOGLE_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash-exp:generateContent";

    // 第三方API配置（默认值）
    private static final String DEFAULT_THIRD_PARTY_URL = "url";
    private static final String DEFAULT_THIRD_PARTY_TOKEN = "789";
    private static final String THIRD_PARTY_MODEL = "gemini-2.0-flash-exp";

    private SharedPreferences preferences;
    private Context context;

    public APIConfig(Context context) {
        this.context = context;
        this.preferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    // 获取当前选择的平台
    public int getCurrentPlatform() {
        return preferences.getInt(KEY_PLATFORM, PLATFORM_GOOGLE);
    }

    // 设置API平台
    public void setPlatform(int platform) {
        preferences.edit().putInt(KEY_PLATFORM, platform).apply();
    }

    // 获取第三方API基础URL
    public String getThirdPartyUrl() {
        return preferences.getString(KEY_CUSTOM_URL, DEFAULT_THIRD_PARTY_URL);
    }

    // 设置第三方API基础URL
    public void setThirdPartyUrl(String url) {
        preferences.edit().putString(KEY_CUSTOM_URL, url).apply();
    }

    // 获取第三方API认证令牌
    public String getThirdPartyToken() {
        return preferences.getString(KEY_CUSTOM_TOKEN, DEFAULT_THIRD_PARTY_TOKEN);
    }

    // 设置第三方API认证令牌
    public void setThirdPartyToken(String token) {
        preferences.edit().putString(KEY_CUSTOM_TOKEN, token).apply();
    }

    // 获取当前API端点URL
    public String getCurrentApiUrl() {
        int platform = getCurrentPlatform();

        if (platform == PLATFORM_GOOGLE) {
            return GOOGLE_BASE_URL + "?key=" + GOOGLE_API_KEY;
        } else {
            String baseUrl = getThirdPartyUrl();
            if (!baseUrl.endsWith("/")) {
                baseUrl += "/";
            }
            return baseUrl + "v1beta/models/" + THIRD_PARTY_MODEL + ":generateContent";
        }
    }

    // 获取当前认证密钥（用于x-goog-api-key头）
    public String getCurrentApiKey() {
        int platform = getCurrentPlatform();

        if (platform == PLATFORM_GOOGLE) {
            return GOOGLE_API_KEY;
        } else {
            return getThirdPartyToken(); // 第三方API的token作为API key使用
        }
    }

    // 检查是否使用URL参数认证
    public boolean useUrlKeyAuthentication() {
        return getCurrentPlatform() == PLATFORM_GOOGLE;
    }

    // 检查是否使用Header认证
    public boolean useHeaderKeyAuthentication() {
        return getCurrentPlatform() == PLATFORM_THIRD_PARTY;
    }

    // 获取平台名称
    public String getPlatformName(Context context) {
        int platform = getCurrentPlatform();
        return platform == PLATFORM_GOOGLE ?
                context.getString(R.string.api_platform_google) :
                context.getString(R.string.api_platform_third_party);
    }

    // 检查配置是否有效
    public boolean isConfigValid() {
        int platform = getCurrentPlatform();

        if (platform == PLATFORM_GOOGLE) {
            return GOOGLE_API_KEY != null && !GOOGLE_API_KEY.isEmpty();
        } else {
            String url = getThirdPartyUrl();
            String token = getThirdPartyToken();
            return url != null && !url.trim().isEmpty() &&
                    token != null && !token.trim().isEmpty();
        }
    }

    // 重置为默认配置
    public void resetToDefault() {
        preferences.edit().clear().apply();
    }
}