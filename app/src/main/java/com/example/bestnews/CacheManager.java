package com.example.bestnews;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.concurrent.TimeUnit;

public class CacheManager {

    private static final String PREF_NAME = "ai_cache";
    private static final String SUMMARY_PREFIX = "summary_";
    private static final String TRANSLATION_PREFIX = "translation_";
    private static final String TIMESTAMP_PREFIX = "timestamp_";

    // 缓存有效期：7天
    private static final long CACHE_VALIDITY_HOURS = 7 * 24;
    private static final long CACHE_VALIDITY_MS = TimeUnit.HOURS.toMillis(CACHE_VALIDITY_HOURS);

    private SharedPreferences preferences;

    public CacheManager(Context context) {
        this.preferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    // ============================================================================
    // 摘要缓存
    // ============================================================================

    public void cacheSummary(int newsId, String summary) {
        SharedPreferences.Editor editor = preferences.edit();
        editor.putString(SUMMARY_PREFIX + newsId, summary);
        editor.putLong(TIMESTAMP_PREFIX + SUMMARY_PREFIX + newsId, System.currentTimeMillis());
        editor.apply();
    }

    public String getCachedSummary(int newsId) {
        String timestampKey = TIMESTAMP_PREFIX + SUMMARY_PREFIX + newsId;
        String summaryKey = SUMMARY_PREFIX + newsId;

        return getCachedContent(summaryKey, timestampKey);
    }

    // ============================================================================
    // 翻译缓存
    // ============================================================================

    public void cacheTranslation(String cacheKey, String translation) {
        SharedPreferences.Editor editor = preferences.edit();
        editor.putString(TRANSLATION_PREFIX + cacheKey, translation);
        editor.putLong(TIMESTAMP_PREFIX + TRANSLATION_PREFIX + cacheKey, System.currentTimeMillis());
        editor.apply();
    }

    public String getCachedTranslation(String cacheKey) {
        String timestampKey = TIMESTAMP_PREFIX + TRANSLATION_PREFIX + cacheKey;
        String translationKey = TRANSLATION_PREFIX + cacheKey;

        return getCachedContent(translationKey, timestampKey);
    }

    // ============================================================================
    // 通用缓存方法
    // ============================================================================

    private String getCachedContent(String contentKey, String timestampKey) {
        // 检查是否存在缓存
        if (!preferences.contains(contentKey) || !preferences.contains(timestampKey)) {
            return null;
        }

        // 检查缓存是否过期
        long timestamp = preferences.getLong(timestampKey, 0);
        long currentTime = System.currentTimeMillis();

        if (currentTime - timestamp > CACHE_VALIDITY_MS) {
            // 缓存过期，删除
            SharedPreferences.Editor editor = preferences.edit();
            editor.remove(contentKey);
            editor.remove(timestampKey);
            editor.apply();
            return null;
        }

        return preferences.getString(contentKey, null);
    }

    public void clearCache() {
        SharedPreferences.Editor editor = preferences.edit();
        editor.clear();
        editor.apply();
    }

    public void clearSummaryCache() {
        SharedPreferences.Editor editor = preferences.edit();
        for (String key : preferences.getAll().keySet()) {
            if (key.startsWith(SUMMARY_PREFIX) ||
                    key.startsWith(TIMESTAMP_PREFIX + SUMMARY_PREFIX)) {
                editor.remove(key);
            }
        }
        editor.apply();
    }

    public void clearTranslationCache() {
        SharedPreferences.Editor editor = preferences.edit();
        for (String key : preferences.getAll().keySet()) {
            if (key.startsWith(TRANSLATION_PREFIX) ||
                    key.startsWith(TIMESTAMP_PREFIX + TRANSLATION_PREFIX)) {
                editor.remove(key);
            }
        }
        editor.apply();
    }

    public long getCacheSize() {
        return preferences.getAll().size() / 2; // 每个缓存项有两个键值对
    }

    public long getSummaryCacheCount() {
        long count = 0;
        for (String key : preferences.getAll().keySet()) {
            if (key.startsWith(SUMMARY_PREFIX)) {
                count++;
            }
        }
        return count;
    }

    public long getTranslationCacheCount() {
        long count = 0;
        for (String key : preferences.getAll().keySet()) {
            if (key.startsWith(TRANSLATION_PREFIX)) {
                count++;
            }
        }
        return count;
    }
}