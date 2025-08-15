package com.example.bestnews;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AIService {

    private static final String TAG = "AIService";

    // 最小内容长度阈值
    private static final int MIN_CONTENT_LENGTH = 100;

    private ExecutorService executorService;
    private Handler mainHandler;
    private Context context;
    private CacheManager cacheManager;
    private APIConfig apiConfig;

    public AIService(Context context) {
        this.context = context;
        this.executorService = Executors.newFixedThreadPool(3);
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.cacheManager = new CacheManager(context);
        this.apiConfig = new APIConfig(context);
    }

    public interface SummaryCallback {
        void onSuccess(String summary);
        void onError(String error);
    }

    public interface TranslationCallback {
        void onSuccess(String translatedText, String targetLanguage);
        void onError(String error);
    }

    // ============================================================================
    // 摘要功能
    // ============================================================================

    public void generateSummary(News news, SummaryCallback callback) {
        // 检查API配置
        if (!apiConfig.isConfigValid()) {
            mainHandler.post(() -> callback.onError(context.getString(R.string.api_config_check_settings)));
            return;
        }

        // 检查内容长度
        if (news.getText() == null || news.getText().length() < MIN_CONTENT_LENGTH) {
            mainHandler.post(() -> callback.onError(context.getString(R.string.error_content_short_no_summary)));
            return;
        }

        // 检查缓存
        String cachedSummary = cacheManager.getCachedSummary(news.getId());
        if (cachedSummary != null) {
            mainHandler.post(() -> callback.onSuccess(cachedSummary));
            return;
        }

        // 异步生成摘要
        executorService.execute(() -> {
            try {
                String summary = generateSummaryFromAPI(news);
                // 缓存结果
                cacheManager.cacheSummary(news.getId(), summary);

                mainHandler.post(() -> callback.onSuccess(summary));

            } catch (Exception e) {
                Log.e(TAG, "Summary generation failed", e);
                mainHandler.post(() -> callback.onError(context.getString(R.string.error_summary_failed, e.getMessage())));
            }
        });
    }

    private String generateSummaryFromAPI(News news) throws IOException, JSONException {
        String apiUrl;
        if (apiConfig.useUrlKeyAuthentication()) {
            // Google AI Studio - 使用URL参数认证
            apiUrl = apiConfig.getCurrentApiUrl();
        } else {
            // 第三方API - 使用Header认证，URL不包含key参数
            apiUrl = apiConfig.getCurrentApiUrl();
        }

        URL url = new URL(apiUrl);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();

        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        connection.setDoOutput(true);
        connection.setConnectTimeout(30000);
        connection.setReadTimeout(30000);

        // 添加认证头
        if (apiConfig.useHeaderKeyAuthentication()) {
            // 第三方API使用x-goog-api-key头
            String apiKey = apiConfig.getCurrentApiKey();
            if (apiKey != null && !apiKey.trim().isEmpty()) {
                connection.setRequestProperty("x-goog-api-key", apiKey);
            }
        }
        // Google AI Studio使用URL参数认证，无需额外头部

        // 构建请求body
        JSONObject requestBody = buildSummaryRequestBody(news);

        Log.d(TAG, "Sending summary API request to: " + apiConfig.getPlatformName(context));

        // 发送请求
        try (OutputStream os = connection.getOutputStream()) {
            byte[] input = requestBody.toString().getBytes("utf-8");
            os.write(input, 0, input.length);
        }

        int responseCode = connection.getResponseCode();
        Log.d(TAG, "Summary API response code: " + responseCode);

        if (responseCode == HttpURLConnection.HTTP_OK) {
            BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), "utf-8"));
            StringBuilder response = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();

            return parseGeminiResponse(response.toString());

        } else {
            BufferedReader errorReader = new BufferedReader(new InputStreamReader(connection.getErrorStream(), "utf-8"));
            StringBuilder errorResponse = new StringBuilder();
            String line;

            while ((line = errorReader.readLine()) != null) {
                errorResponse.append(line);
            }
            errorReader.close();

            throw new IOException("Summary API request failed, response code: " + responseCode +
                    ", platform: " + apiConfig.getPlatformName(context) +
                    ", error: " + errorResponse.toString());
        }
    }

    // ============================================================================
    // 翻译功能
    // ============================================================================

    public void translateText(String text, String targetLanguage, int newsId, TranslationCallback callback) {
        // 检查API配置
        if (!apiConfig.isConfigValid()) {
            mainHandler.post(() -> callback.onError(context.getString(R.string.api_config_check_settings)));
            return;
        }

        if (text == null || text.trim().isEmpty()) {
            mainHandler.post(() -> callback.onError(context.getString(R.string.translation_empty)));
            return;
        }

        // 检查缓存
        String cacheKey = newsId + "_" + targetLanguage;
        String cachedTranslation = cacheManager.getCachedTranslation(cacheKey);
        if (cachedTranslation != null) {
            mainHandler.post(() -> callback.onSuccess(cachedTranslation, targetLanguage));
            return;
        }

        // 异步翻译
        executorService.execute(() -> {
            try {
                String translatedText = translateTextFromAPI(text, targetLanguage);
                // 缓存结果
                cacheManager.cacheTranslation(cacheKey, translatedText);

                mainHandler.post(() -> callback.onSuccess(translatedText, targetLanguage));

            } catch (Exception e) {
                Log.e(TAG, "Translation failed", e);
                mainHandler.post(() -> callback.onError(context.getString(R.string.translation_failed, e.getMessage())));
            }
        });
    }

    private String translateTextFromAPI(String text, String targetLanguage) throws IOException, JSONException {
        String apiUrl;
        if (apiConfig.useUrlKeyAuthentication()) {
            // Google AI Studio - 使用URL参数认证
            apiUrl = apiConfig.getCurrentApiUrl();
        } else {
            // 第三方API - 使用Header认证，URL不包含key参数
            apiUrl = apiConfig.getCurrentApiUrl();
        }

        URL url = new URL(apiUrl);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();

        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        connection.setDoOutput(true);
        connection.setConnectTimeout(30000);
        connection.setReadTimeout(30000);

        // 添加认证头
        if (apiConfig.useHeaderKeyAuthentication()) {
            // 第三方API使用x-goog-api-key头
            String apiKey = apiConfig.getCurrentApiKey();
            if (apiKey != null && !apiKey.trim().isEmpty()) {
                connection.setRequestProperty("x-goog-api-key", apiKey);
            }
        }
        // Google AI Studio使用URL参数认证，无需额外头部

        // 构建翻译请求body
        JSONObject requestBody = buildTranslationRequestBody(text, targetLanguage);

        Log.d(TAG, "Sending translation API request, target language: " + targetLanguage + ", platform: " + apiConfig.getPlatformName(context));

        // 发送请求
        try (OutputStream os = connection.getOutputStream()) {
            byte[] input = requestBody.toString().getBytes("utf-8");
            os.write(input, 0, input.length);
        }

        int responseCode = connection.getResponseCode();
        Log.d(TAG, "Translation API response code: " + responseCode);

        if (responseCode == HttpURLConnection.HTTP_OK) {
            BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), "utf-8"));
            StringBuilder response = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();

            return parseGeminiResponse(response.toString());

        } else {
            BufferedReader errorReader = new BufferedReader(new InputStreamReader(connection.getErrorStream(), "utf-8"));
            StringBuilder errorResponse = new StringBuilder();
            String line;

            while ((line = errorReader.readLine()) != null) {
                errorResponse.append(line);
            }
            errorReader.close();

            throw new IOException("Translation API request failed, response code: " + responseCode +
                    ", platform: " + apiConfig.getPlatformName(context) +
                    ", error: " + errorResponse.toString());
        }
    }

    private JSONObject buildTranslationRequestBody(String text, String targetLanguage) throws JSONException {
        JSONObject requestBody = new JSONObject();

        // 构建翻译prompt
        String prompt;
        if ("en".equals(targetLanguage)) {
            prompt = String.format(
                    "Please translate the following Chinese content into English. Requirements：\n" +
                            "1. Accurate and natural translation\n" +
                            "2. Maintain the tone and style of the original text\n" +
                            "3. Return only the translation results, without any additional explanations\n\n" +
                            "Content to be translated：\n%s", text
            );
        } else {
            prompt = String.format(
                    "Please translate the following English content into Chinese. Requirements：\n" +
                            "1. Accurate and natural translation\n" +
                            "2. Maintain the tone and style of the original text\n" +
                            "3. Return only the translation results, without any additional explanations\n\n" +
                            "Content to be translated：\n%s", text
            );
        }

        JSONArray contents = new JSONArray();
        JSONObject content = new JSONObject();
        JSONArray parts = new JSONArray();
        JSONObject part = new JSONObject();

        part.put("text", prompt);
        parts.put(part);
        content.put("parts", parts);
        contents.put(content);

        requestBody.put("contents", contents);

        // 生成配置
        JSONObject generationConfig = new JSONObject();
        generationConfig.put("temperature", 0.1); // 低温度确保翻译准确性
        generationConfig.put("maxOutputTokens", 1000); // 适应长文本翻译
        generationConfig.put("topP", 0.8);
        generationConfig.put("topK", 40);

        requestBody.put("generationConfig", generationConfig);

        return requestBody;
    }

    // ============================================================================
    // 工具方法
    // ============================================================================

    private JSONObject buildSummaryRequestBody(News news) throws JSONException {
        JSONObject requestBody = new JSONObject();

        String prompt = String.format(
                "Please generate a concise Chinese summary for the following news content.：\n" +
                        "1. Extract 3-4 key points\n" +
                        "2. Each point should not exceed 30 words\n" +
                        "3. Use bullet points (•) to separate\n" +
                        "4. Keep the language clear and concise\n\n" +
                        "News headlines：%s\n\n" +
                        "News content：%s",
                news.getTitle(), news.getText()
        );

        JSONArray contents = new JSONArray();
        JSONObject content = new JSONObject();
        JSONArray parts = new JSONArray();
        JSONObject part = new JSONObject();

        part.put("text", prompt);
        parts.put(part);
        content.put("parts", parts);
        contents.put(content);

        requestBody.put("contents", contents);

        // 生成配置
        JSONObject generationConfig = new JSONObject();
        generationConfig.put("temperature", 0.3);
        generationConfig.put("maxOutputTokens", 200);
        generationConfig.put("topP", 0.8);
        generationConfig.put("topK", 40);

        requestBody.put("generationConfig", generationConfig);

        return requestBody;
    }

    private String parseGeminiResponse(String responseJson) throws JSONException {
        JSONObject response = new JSONObject(responseJson);

        if (response.has("candidates")) {
            JSONArray candidates = response.getJSONArray("candidates");
            if (candidates.length() > 0) {
                JSONObject candidate = candidates.getJSONObject(0);
                if (candidate.has("content")) {
                    JSONObject content = candidate.getJSONObject("content");
                    if (content.has("parts")) {
                        JSONArray parts = content.getJSONArray("parts");
                        if (parts.length() > 0) {
                            JSONObject part = parts.getJSONObject(0);
                            if (part.has("text")) {
                                return part.getString("text").trim();
                            }
                        }
                    }
                }
            }
        }

        throw new JSONException(context.getString(R.string.error_api_response_parse) + ": " + responseJson);
    }

    // 获取当前API配置信息（用于调试）
    public String getCurrentApiInfo() {
        return "Platform: " + apiConfig.getPlatformName(context) +
                ", URL: " + apiConfig.getCurrentApiUrl() +
                ", Auth: " + (apiConfig.useUrlKeyAuthentication() ? "URL param" : "x-goog-api-key header") +
                ", Valid: " + apiConfig.isConfigValid();
    }

    public void shutdown() {
        if (executorService != null) {
            executorService.shutdown();
        }
    }
}