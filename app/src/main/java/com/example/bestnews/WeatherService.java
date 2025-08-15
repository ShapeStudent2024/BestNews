package com.example.bestnews;

import android.content.Context;
import android.location.Location;
import android.location.LocationManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WeatherService {

    private static final String TAG = "WeatherService";

    // OpenWeatherMap API配置
    private static final String API_KEY = "cb0881184d567088b036edc0b532380a";
    private static final String BASE_URL = "https://api.openweathermap.org/data/2.5/weather";

    // 默认城市（香港）
    private static final String DEFAULT_CITY = "Hong Kong";
    private static final double DEFAULT_LAT = 22.3193;
    private static final double DEFAULT_LON = 114.1694;

    private ExecutorService executorService;
    private Handler mainHandler;
    private Context context;

    public WeatherService(Context context) {
        this.context = context;
        this.executorService = Executors.newFixedThreadPool(2);
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    public interface WeatherCallback {
        void onSuccess(WeatherData weather);
        void onError(String error);
    }

    // 获取天气信息
    public void getCurrentWeather(WeatherCallback callback) {
        executorService.execute(() -> {
            try {
                // 使用默认城市（香港）
                String weatherJson = fetchWeatherByCity(DEFAULT_CITY);
                WeatherData weather = parseWeatherData(weatherJson);

                mainHandler.post(() -> callback.onSuccess(weather));

            } catch (Exception e) {
                Log.e(TAG, "获取天气失败", e);
                mainHandler.post(() -> callback.onError("获取天气失败: " + e.getMessage()));
            }
        });
    }

    // 根据城市名获取天气
    public void getWeatherByCity(String cityName, WeatherCallback callback) {
        executorService.execute(() -> {
            try {
                String weatherJson = fetchWeatherByCity(cityName);
                WeatherData weather = parseWeatherData(weatherJson);

                mainHandler.post(() -> callback.onSuccess(weather));

            } catch (Exception e) {
                Log.e(TAG, "获取城市天气失败", e);
                mainHandler.post(() -> callback.onError("获取天气失败: " + e.getMessage()));
            }
        });
    }

    private String fetchWeatherByCity(String cityName) throws IOException {
        String urlString = String.format("%s?q=%s&appid=%s&units=metric&lang=zh_cn",
                BASE_URL, cityName, API_KEY);
        return fetchWeatherData(urlString);
    }

    private String fetchWeatherByCoordinates(double lat, double lon) throws IOException {
        String urlString = String.format("%s?lat=%f&lon=%f&appid=%s&units=metric&lang=zh_cn",
                BASE_URL, lat, lon, API_KEY);
        return fetchWeatherData(urlString);
    }

    private String fetchWeatherData(String urlString) throws IOException {
        URL url = new URL(urlString);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();

        connection.setRequestMethod("GET");
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(10000);

        int responseCode = connection.getResponseCode();
        Log.d(TAG, "天气API响应码: " + responseCode);

        if (responseCode == HttpURLConnection.HTTP_OK) {
            BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            StringBuilder response = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();

            return response.toString();

        } else {
            throw new IOException("天气API请求失败，响应码: " + responseCode);
        }
    }

    private WeatherData parseWeatherData(String jsonResponse) throws JSONException {
        JSONObject json = new JSONObject(jsonResponse);

        WeatherData weather = new WeatherData();

        // 基本信息
        weather.setCityName(json.getString("name"));

        // 主要天气信息
        JSONObject main = json.getJSONObject("main");
        weather.setTemperature(main.getDouble("temp"));
        weather.setFeelsLike(main.getDouble("feels_like"));
        weather.setHumidity(main.getInt("humidity"));
        weather.setPressure(main.getDouble("pressure"));
        weather.setTempMin(main.getDouble("temp_min"));
        weather.setTempMax(main.getDouble("temp_max"));

        // 天气描述
        JSONObject weatherObj = json.getJSONArray("weather").getJSONObject(0);
        weather.setMainWeather(weatherObj.getString("main"));
        weather.setDescription(weatherObj.getString("description"));
        weather.setIcon(weatherObj.getString("icon"));

        // 风力信息
        if (json.has("wind")) {
            JSONObject wind = json.getJSONObject("wind");
            weather.setWindSpeed(wind.getDouble("speed"));
            if (wind.has("deg")) {
                weather.setWindDirection(wind.getInt("deg"));
            }
        }

        // 能见度
        if (json.has("visibility")) {
            weather.setVisibility(json.getInt("visibility"));
        }

        // 国家代码
        JSONObject sys = json.getJSONObject("sys");
        weather.setCountry(sys.getString("country"));

        return weather;
    }

    public void shutdown() {
        if (executorService != null) {
            executorService.shutdown();
        }
    }
}