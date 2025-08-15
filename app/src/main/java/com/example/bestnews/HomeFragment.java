package com.example.bestnews;

import android.os.Bundle;
import android.os.Handler;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import com.google.android.material.tabs.TabLayout;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeFragment extends Fragment {

    private RecyclerView newsRecyclerView;
    private SwipeRefreshLayout swipeRefreshLayout;
    private TabLayout tabLayout;
    private NewsAdapter newsAdapter;
    private List<News> newsList;
    private List<News> allNewsList;
    private ExecutorService executorService;
    private Handler mainHandler;
    private String currentCategory = "all";

    // Weather functionality controls
    private TextView weatherCityTextView;
    private TextView weatherTempTextView;
    private TextView weatherDescTextView;
    private TextView weatherDetailsTextView;
    private WeatherService weatherService;

    private static final String NEWS_API_URL = "https://opulent-carnival-5595qvx4p5rf5pr-5000.app.github.dev/api/news";

    private static final String[] CATEGORIES = {
            "all", "local", "greater-china", "world-news", "finance", "sport"
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initViews(view);

        executorService = Executors.newFixedThreadPool(4);
        mainHandler = new Handler();
        weatherService = new WeatherService(getContext());

        newsList = new ArrayList<>();
        allNewsList = new ArrayList<>();

        setupTabLayout();
        setupRecyclerView();
        setupSwipeRefresh();
        setupWeatherClickListener();

        loadNewsData();
        loadWeatherData();
    }

    private void initViews(View view) {
        newsRecyclerView = view.findViewById(R.id.recycler_news);
        swipeRefreshLayout = view.findViewById(R.id.refresh_layout);
        tabLayout = view.findViewById(R.id.tab_layout);

        weatherCityTextView = view.findViewById(R.id.text_weather_city);
        weatherTempTextView = view.findViewById(R.id.text_weather_temp);
        weatherDescTextView = view.findViewById(R.id.text_weather_desc);
        weatherDetailsTextView = view.findViewById(R.id.text_weather_details);
    }

    private void setupWeatherClickListener() {
        View weatherContainer = getView().findViewById(R.id.weather_container);
        if (weatherContainer != null) {
            weatherContainer.setOnClickListener(v -> {
                Toast.makeText(getContext(), getString(R.string.weather_updating), Toast.LENGTH_SHORT).show();
                loadWeatherData();
            });
        }
    }

    private void loadWeatherData() {
        weatherCityTextView.setText(getString(R.string.weather_loading_location));
        weatherTempTextView.setText(getString(R.string.weather_loading_temp));
        weatherDescTextView.setText(getString(R.string.weather_loading_desc));
        weatherDetailsTextView.setText(getString(R.string.weather_loading_details));

        weatherService.getCurrentWeather(new WeatherService.WeatherCallback() {
            @Override
            public void onSuccess(WeatherData weather) {
                updateWeatherDisplay(weather);
            }

            @Override
            public void onError(String error) {
                showWeatherError(error);
            }
        });
    }

    private void updateWeatherDisplay(WeatherData weather) {
        if (weather != null) {
            weatherCityTextView.setText(getString(R.string.weather_location_format,
                    weather.getCityName(), weather.getCountry()));

            weatherTempTextView.setText(weather.getTemperatureString());

            String desc = weather.getWeatherEmoji() + " " + weather.getDescription();
            weatherDescTextView.setText(desc);

            String details = getString(R.string.weather_details_format,
                    weather.getFeelsLikeString(),
                    weather.getHumidityString(),
                    weather.getWindString(),
                    weather.getWindDirectionString()
            );
            weatherDetailsTextView.setText(details);

            Toast.makeText(getContext(), getString(R.string.weather_updated), Toast.LENGTH_SHORT).show();
        }
    }

    private void showWeatherError(String error) {
        weatherCityTextView.setText(getString(R.string.weather_error_title));
        weatherTempTextView.setText(getString(R.string.weather_loading_temp));
        weatherDescTextView.setText(getString(R.string.weather_error_desc));
        weatherDetailsTextView.setText(getString(R.string.weather_error_details, error));

        Toast.makeText(getContext(), getString(R.string.weather_failed, error), Toast.LENGTH_LONG).show();
    }

    private void setupTabLayout() {
        String[] categoryNames = {
                getString(R.string.category_all),
                getString(R.string.category_local),
                getString(R.string.category_greater_china),
                getString(R.string.category_world_news),
                getString(R.string.category_finance),
                getString(R.string.category_sport)
        };

        for (int i = 0; i < categoryNames.length; i++) {
            TabLayout.Tab tab = tabLayout.newTab();
            tab.setText(categoryNames[i]);
            tab.setTag(CATEGORIES[i]);
            tabLayout.addTab(tab);
        }

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentCategory = (String) tab.getTag();
                filterNewsByCategory(currentCategory);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void filterNewsByCategory(String category) {
        List<News> filteredNews = new ArrayList<>();

        if ("all".equals(category)) {
            filteredNews.addAll(allNewsList);
        } else {
            for (News news : allNewsList) {
                if (category.equals(news.getCategory())) {
                    filteredNews.add(news);
                }
            }
        }

        newsList.clear();
        newsList.addAll(filteredNews);
        newsAdapter.notifyDataSetChanged();

        String categoryName = getCategoryDisplayName(category);
        Toast.makeText(getContext(), getString(R.string.news_category_count, categoryName, filteredNews.size()),
                Toast.LENGTH_SHORT).show();
    }

    private String getCategoryDisplayName(String category) {
        switch (category) {
            case "all": return getString(R.string.category_all);
            case "local": return getString(R.string.category_local);
            case "greater-china": return getString(R.string.category_greater_china);
            case "world-news": return getString(R.string.category_world_news);
            case "finance": return getString(R.string.category_finance);
            case "sport": return getString(R.string.category_sport);
            default: return category;
        }
    }

    private void setupRecyclerView() {
        newsAdapter = new NewsAdapter(getContext(), newsList);
        newsRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        newsRecyclerView.setAdapter(newsAdapter);
    }

    private void setupSwipeRefresh() {
        swipeRefreshLayout.setColorSchemeColors(
                getResources().getColor(android.R.color.holo_orange_light),
                getResources().getColor(android.R.color.holo_blue_light),
                getResources().getColor(android.R.color.holo_green_light)
        );

        swipeRefreshLayout.setOnRefreshListener(() -> {
            loadNewsData();
            loadWeatherData();
        });
    }

    private void loadNewsData() {
        executorService.execute(() -> {
            try {
                String jsonResponse = fetchNewsFromAPI();
                List<News> fetchedNews = parseNewsData(jsonResponse);

                mainHandler.post(() -> updateNewsDisplay(fetchedNews));

            } catch (Exception e) {
                mainHandler.post(() -> handleError(getString(R.string.news_load_failed, e.getMessage())));
            }
        });
    }

    private String fetchNewsFromAPI() throws IOException {
        URL url = new URL(NEWS_API_URL);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("GET");
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(10000);

        InputStream inputStream = connection.getInputStream();
        BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
        StringBuilder response = new StringBuilder();
        String line;

        while ((line = reader.readLine()) != null) {
            response.append(line);
        }

        reader.close();
        connection.disconnect();

        return response.toString();
    }

    private List<News> parseNewsData(String jsonResponse) throws JSONException {
        List<News> parsedNews = new ArrayList<>();
        JSONArray jsonArray = new JSONArray(jsonResponse);

        for (int i = 0; i < jsonArray.length(); i++) {
            JSONObject newsObject = jsonArray.getJSONObject(i);

            News news = new News();
            news.setId(newsObject.getInt("id"));
            news.setTitle(newsObject.getString("title"));
            news.setText(newsObject.getString("text"));
            news.setCategory(newsObject.getString("category"));
            news.setDate(newsObject.getString("date"));
            news.setCreated_at(newsObject.getString("created_at"));
            news.setImage(newsObject.getString("image"));
            news.setUrl(newsObject.getString("url"));

            parsedNews.add(news);
        }

        return parsedNews;
    }

    private void updateNewsDisplay(List<News> fetchedNews) {
        swipeRefreshLayout.setRefreshing(false);

        if (fetchedNews != null && !fetchedNews.isEmpty()) {
            allNewsList.clear();
            allNewsList.addAll(fetchedNews);

            filterNewsByCategory(currentCategory);

            Toast.makeText(getContext(), getString(R.string.news_updated, fetchedNews.size()),
                    Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(getContext(), getString(R.string.news_no_data), Toast.LENGTH_SHORT).show();
        }
    }

    private void handleError(String errorMessage) {
        swipeRefreshLayout.setRefreshing(false);
        Toast.makeText(getContext(), errorMessage, Toast.LENGTH_LONG).show();

        if (allNewsList.isEmpty()) {
            loadSampleData();
        }
    }

    private void loadSampleData() {
        News[] sampleNewsArray = {
                new News("local", "Sun, 20 Jul 2025 05:50:54 GMT", "2025-07-20 HKT 13:25", 1,
                        "https://picsum.photos/400/300?random=1",
                        "Local news sample content showing local information. This is a complete news content example for testing the app's display and image loading functionality.",
                        "Local News Title Example", "https://example.com/local"),

        };

        for (News news : sampleNewsArray) {
            allNewsList.add(news);
        }

        filterNewsByCategory(currentCategory);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (executorService != null) {
            executorService.shutdown();
        }
        if (weatherService != null) {
            weatherService.shutdown();
        }
    }
}