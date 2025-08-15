package com.example.bestnews;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.RequestOptions;
import java.util.Locale;

public class NewsDetailActivity extends AppCompatActivity {

    private TextView titleTextView, contentTextView, dateTextView, categoryTextView;
    private TextView summaryTextView, summaryStatusTextView;
    private ImageView newsImageView;
    private Button originalLinkButton, shareButton, generateSummaryButton;
    private LinearLayout summaryContainer;
    private ProgressBar summaryProgressBar;

    // Translation function controls
    private LinearLayout translationContainer;
    private Button translateButton, switchLanguageButton;
    private TextView translationStatusTextView;
    private ProgressBar translationProgressBar;

    // Voice playback function controls
    private LinearLayout ttsContainer;
    private Button playButton, pauseButton, stopButton;
    private TextView ttsStatusTextView;
    private ProgressBar ttsProgressBar;
    private SeekBar speedSeekBar;
    private TextView speedTextView;

    // Services and data
    private News currentNews;
    private AIService aiService;
    private TTSService ttsService;

    // State management
    private boolean isShowingTranslation = false;
    private String originalText = "";
    private String translatedText = "";
    private String currentLanguage = "zh"; // zh: Chinese, en: English

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_news_detail);

        // Setup toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        getSupportActionBar().setTitle(getString(R.string.news_detail_title));

        // Initialize services
        aiService = new AIService(this);
        ttsService = new TTSService(this);

        // Initialize controls
        initViews();

        // Get passed news data
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra("news")) {
            currentNews = intent.getParcelableExtra("news");
            displayNewsDetails();
            checkAndGenerateSummary();
        }

        // Setup various listeners
        setupClickListeners();
        setupTTSService();
    }

    private void initViews() {
        // Basic controls
        titleTextView = findViewById(R.id.text_detail_title);
        contentTextView = findViewById(R.id.text_detail_content);
        dateTextView = findViewById(R.id.text_detail_date);
        categoryTextView = findViewById(R.id.text_detail_category);
        newsImageView = findViewById(R.id.image_detail_news);
        originalLinkButton = findViewById(R.id.btn_original_link);
        shareButton = findViewById(R.id.btn_share);

        // AI summary controls
        summaryContainer = findViewById(R.id.summary_container);
        summaryTextView = findViewById(R.id.text_summary);
        summaryStatusTextView = findViewById(R.id.text_summary_status);
        summaryProgressBar = findViewById(R.id.progress_summary);
        generateSummaryButton = findViewById(R.id.btn_generate_summary);

        // Translation function controls
        translationContainer = findViewById(R.id.translation_container);
        translateButton = findViewById(R.id.btn_translate);
        switchLanguageButton = findViewById(R.id.btn_switch_language);
        translationStatusTextView = findViewById(R.id.text_translation_status);
        translationProgressBar = findViewById(R.id.progress_translation);

        // Voice playback controls
        ttsContainer = findViewById(R.id.tts_container);
        playButton = findViewById(R.id.btn_play);
        pauseButton = findViewById(R.id.btn_pause);
        stopButton = findViewById(R.id.btn_stop);
        ttsStatusTextView = findViewById(R.id.text_tts_status);
        ttsProgressBar = findViewById(R.id.progress_tts);
        speedSeekBar = findViewById(R.id.seekbar_speed);
        speedTextView = findViewById(R.id.text_speed);

        // Initialize speed control
        speedSeekBar.setMax(150); // 0.5x to 2.0x speed
        speedSeekBar.setProgress(50); // 1.0x speed (default)
        updateSpeedText(1.0f);
    }

    private void displayNewsDetails() {
        if (currentNews != null) {
            titleTextView.setText(currentNews.getTitle());
            originalText = currentNews.getText();
            contentTextView.setText(originalText);
            dateTextView.setText(currentNews.getDate());

            // Set category label
            setCategoryDisplay(currentNews.getCategory());

            // Load news image using Glide
            loadDetailImage(currentNews.getImage());
        }
    }

    private void checkAndGenerateSummary() {
        if (currentNews == null) return;

        // Check content length
        if (currentNews.getText() == null || currentNews.getText().length() < 100) {
            summaryContainer.setVisibility(View.GONE);
            return;
        }

        // Show summary container
        summaryContainer.setVisibility(View.VISIBLE);

        // Auto generate summary
        generateSummary();
    }

    private void generateSummary() {
        if (currentNews == null) return;

        showSummaryLoading();

        aiService.generateSummary(currentNews, new AIService.SummaryCallback() {
            @Override
            public void onSuccess(String summary) {
                showSummarySuccess(summary);
            }

            @Override
            public void onError(String error) {
                showSummaryError(error);
            }
        });
    }

    private void translateContent() {
        String textToTranslate = isShowingTranslation ? translatedText : originalText;
        String targetLang = currentLanguage.equals("zh") ? "en" : "zh";

        showTranslationLoading();

        aiService.translateText(textToTranslate, targetLang, currentNews.getId(),
                new AIService.TranslationCallback() {
                    @Override
                    public void onSuccess(String translatedText, String targetLanguage) {
                        NewsDetailActivity.this.translatedText = translatedText;
                        currentLanguage = targetLanguage;
                        showTranslationSuccess();
                        switchToTranslation();
                    }

                    @Override
                    public void onError(String error) {
                        showTranslationError(error);
                    }
                });
    }

    private void switchToTranslation() {
        if (translatedText != null && !translatedText.isEmpty()) {
            contentTextView.setText(translatedText);
            isShowingTranslation = true;
            switchLanguageButton.setText(getString(R.string.btn_show_original));
            switchLanguageButton.setVisibility(View.VISIBLE);
        }
    }

    private void switchToOriginal() {
        contentTextView.setText(originalText);
        isShowingTranslation = false;
        switchLanguageButton.setText(getString(R.string.btn_show_translation));
    }
    private void updateTTSButtons() {
        TTSService.PlaybackState state = ttsService.getCurrentState();

        switch (state) {
            case IDLE:
            case INITIALIZING:
                playButton.setEnabled(false);
                pauseButton.setEnabled(false);
                stopButton.setEnabled(false);
                playButton.setText(getString(R.string.btn_play));
                break;

            case READY:
            case STOPPED:
            case ERROR:
                playButton.setEnabled(ttsService.isReady());
                pauseButton.setEnabled(false);
                stopButton.setEnabled(false);
                playButton.setText(getString(R.string.btn_play));
                break;

            case PLAYING:
                playButton.setEnabled(false);
                pauseButton.setEnabled(true);
                stopButton.setEnabled(true);
                playButton.setText(getString(R.string.btn_play));
                break;

            case PAUSED:
                playButton.setEnabled(true);
                pauseButton.setEnabled(false);
                stopButton.setEnabled(true);
                playButton.setText("▶ Resume"); // 可以添加到strings.xml
                break;
        }
    }
    private void setupTTSService() {
        ttsService.setCallback(new TTSService.TTSCallback() {
            @Override
            public void onInitialized() {
                runOnUiThread(() -> {
                    ttsStatusTextView.setText(getString(R.string.tts_ready));
                    ttsStatusTextView.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
                    updateTTSButtons();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    ttsStatusTextView.setText(getString(R.string.tts_error, error));
                    ttsStatusTextView.setTextColor(getResources().getColor(android.R.color.holo_red_light));
                    updateTTSButtons();
                });
            }

            @Override
            public void onPlaybackStarted() {
                runOnUiThread(() -> {
                    ttsStatusTextView.setText(getString(R.string.tts_playing));
                    ttsStatusTextView.setTextColor(getResources().getColor(android.R.color.holo_blue_light));
                    ttsProgressBar.setVisibility(View.VISIBLE);
                    updateTTSButtons();
                });
            }

            @Override
            public void onPlaybackPaused() {
                runOnUiThread(() -> {
                    ttsStatusTextView.setText("⏸ Playback Paused");
                    ttsStatusTextView.setTextColor(getResources().getColor(android.R.color.holo_orange_light));
                    updateTTSButtons();
                });
            }

            @Override
            public void onPlaybackStopped() {
                runOnUiThread(() -> {
                    ttsStatusTextView.setText("⏹ Playback Stopped");
                    ttsStatusTextView.setTextColor(getResources().getColor(android.R.color.darker_gray));
                    ttsProgressBar.setVisibility(View.GONE);
                    updateTTSButtons();
                });
            }

            @Override
            public void onPlaybackCompleted() {
                runOnUiThread(() -> {
                    ttsStatusTextView.setText(getString(R.string.tts_completed));
                    ttsStatusTextView.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
                    ttsProgressBar.setVisibility(View.GONE);
                    updateTTSButtons();
                });
            }

            @Override
            public void onProgress(int progress) {
                runOnUiThread(() -> {
                    if (ttsProgressBar.getVisibility() == View.VISIBLE) {
                        ttsProgressBar.setProgress(progress);
                    }
                });
            }

            @Override
            public void onStateChanged(TTSService.PlaybackState state) {
                runOnUiThread(() -> {
                    Log.d("NewsDetail", "TTS State changed to: " + state);
                    updateTTSButtons();
                });
            }
        });
    }

    private void setupClickListeners() {
        // Original buttons
        originalLinkButton.setOnClickListener(v -> {
            if (currentNews != null && currentNews.getUrl() != null && !currentNews.getUrl().isEmpty()) {
                Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(currentNews.getUrl()));
                startActivity(browserIntent);
            }
        });

        shareButton.setOnClickListener(v -> shareNews());
        generateSummaryButton.setOnClickListener(v -> generateSummary());

        // Translation buttons
        translateButton.setOnClickListener(v -> translateContent());
        switchLanguageButton.setOnClickListener(v -> {
            if (isShowingTranslation) {
                switchToOriginal();
            } else {
                switchToTranslation();
            }
        });

        // 优化后的TTS按钮监听器
        playButton.setOnClickListener(v -> {
            TTSService.PlaybackState state = ttsService.getCurrentState();

            if (state == TTSService.PlaybackState.PAUSED) {
                // 如果是暂停状态，恢复播放
                boolean success = ttsService.resumeSpeaking();
                if (!success) {
                    Toast.makeText(this, "Failed to resume playback", Toast.LENGTH_SHORT).show();
                }
            } else {
                // 开始新的播放
                String textToSpeak = isShowingTranslation ? translatedText : originalText;
                if (textToSpeak != null && !textToSpeak.trim().isEmpty()) {
                    String fullText = currentNews.getTitle() + ". " + textToSpeak;
                    boolean success = ttsService.speakText(fullText);
                    if (!success) {
                        Toast.makeText(this, "Failed to start playback", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(this, getString(R.string.tts_content_empty), Toast.LENGTH_SHORT).show();
                }
            }
        });

        pauseButton.setOnClickListener(v -> {
            boolean success = ttsService.pauseSpeaking();
            if (!success) {
                Toast.makeText(this, "Failed to pause playback", Toast.LENGTH_SHORT).show();
            }
        });

        stopButton.setOnClickListener(v -> {
            boolean success = ttsService.stopSpeaking();
            if (!success) {
                Toast.makeText(this, "Failed to stop playback", Toast.LENGTH_SHORT).show();
            }
        });

        // 语速控制优化
        speedSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    float speed = 0.5f + (progress / 100.0f); // 0.5x to 2.0x
                    ttsService.setSpeechRate(speed);
                    updateSpeedText(speed);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private void updateSpeedText(float speed) {
        speedTextView.setText(getString(R.string.tts_speed, speed));
    }

    // ============================================================================
    // UI State Management Methods
    // ============================================================================

    private void showSummaryLoading() {
        summaryProgressBar.setVisibility(View.VISIBLE);
        summaryTextView.setVisibility(View.GONE);
        summaryStatusTextView.setVisibility(View.VISIBLE);
        summaryStatusTextView.setText(getString(R.string.summary_loading));
        summaryStatusTextView.setTextColor(getResources().getColor(android.R.color.holo_blue_light));
        generateSummaryButton.setVisibility(View.GONE);
    }

    private void showSummarySuccess(String summary) {
        summaryProgressBar.setVisibility(View.GONE);
        summaryTextView.setVisibility(View.VISIBLE);
        summaryTextView.setText(summary);
        summaryStatusTextView.setText(getString(R.string.summary_title));
        summaryStatusTextView.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
        generateSummaryButton.setVisibility(View.GONE);
    }

    private void showSummaryError(String error) {
        summaryProgressBar.setVisibility(View.GONE);
        summaryTextView.setVisibility(View.GONE);
        summaryStatusTextView.setVisibility(View.VISIBLE);

        if (error.contains("too short") || error.contains("过短")) {
            summaryStatusTextView.setText(getString(R.string.summary_content_short));
            summaryStatusTextView.setTextColor(getResources().getColor(android.R.color.darker_gray));
            generateSummaryButton.setVisibility(View.GONE);
        } else {
            summaryStatusTextView.setText(getString(R.string.summary_error, error));
            summaryStatusTextView.setTextColor(getResources().getColor(android.R.color.holo_red_light));
            generateSummaryButton.setVisibility(View.VISIBLE);
            generateSummaryButton.setText(getString(R.string.summary_retry));
        }
    }

    private void showTranslationLoading() {
        translationProgressBar.setVisibility(View.VISIBLE);
        translationStatusTextView.setText(getString(R.string.translation_loading));
        translationStatusTextView.setTextColor(getResources().getColor(android.R.color.holo_blue_light));
        translateButton.setEnabled(false);
    }

    private void showTranslationSuccess() {
        translationProgressBar.setVisibility(View.GONE);
        translationStatusTextView.setText(getString(R.string.translation_success));
        translationStatusTextView.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
        translateButton.setEnabled(true);
    }

    private void showTranslationError(String error) {
        translationProgressBar.setVisibility(View.GONE);
        translationStatusTextView.setText(getString(R.string.translation_error, error));
        translationStatusTextView.setTextColor(getResources().getColor(android.R.color.holo_red_light));
        translateButton.setEnabled(true);
    }

    // ============================================================================
    // Other Methods
    // ============================================================================

    private void loadDetailImage(String imageUrl) {
        RequestOptions requestOptions = new RequestOptions()
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_report_image)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .centerCrop();

        if (imageUrl != null && !imageUrl.isEmpty() &&
                !imageUrl.contains("Image-not-found.png")) {

            Glide.with(this)
                    .load(imageUrl)
                    .apply(requestOptions)
                    .into(newsImageView);
        } else {
            Glide.with(this)
                    .load(android.R.drawable.ic_menu_gallery)
                    .apply(requestOptions)
                    .into(newsImageView);
        }
    }

    private void setCategoryDisplay(String category) {
        switch (category.toLowerCase()) {
            case "local":
                categoryTextView.setText(getString(R.string.category_local));
                categoryTextView.setBackgroundColor(getResources().getColor(android.R.color.holo_blue_bright));
                break;
            case "greater-china":
                categoryTextView.setText(getString(R.string.category_greater_china));
                categoryTextView.setBackgroundColor(getResources().getColor(android.R.color.holo_red_light));
                break;
            case "world-news":
                categoryTextView.setText(getString(R.string.category_world_news));
                categoryTextView.setBackgroundColor(getResources().getColor(android.R.color.holo_green_light));
                break;
            case "finance":
                categoryTextView.setText(getString(R.string.category_finance));
                categoryTextView.setBackgroundColor(getResources().getColor(android.R.color.holo_orange_light));
                break;
            case "sport":
                categoryTextView.setText(getString(R.string.category_sport));
                categoryTextView.setBackgroundColor(getResources().getColor(android.R.color.holo_purple));
                break;
            default:
                categoryTextView.setText(category.toUpperCase());
                categoryTextView.setBackgroundColor(getResources().getColor(android.R.color.darker_gray));
                break;
        }
    }

    private void shareNews() {
        if (currentNews != null) {
            String shareText = getString(R.string.share_news_title, currentNews.getTitle());

            // Include AI summary
            if (summaryTextView.getVisibility() == View.VISIBLE &&
                    summaryTextView.getText() != null &&
                    !summaryTextView.getText().toString().isEmpty()) {
                shareText += getString(R.string.share_ai_summary, summaryTextView.getText().toString());
            }

            // Include translation content
            if (isShowingTranslation && translatedText != null && !translatedText.isEmpty()) {
                shareText += getString(R.string.share_translation, translatedText);
            }

            shareText += getString(R.string.share_view_full, currentNews.getUrl()) +
                    getString(R.string.share_from_app);

            Intent shareIntent = new Intent();
            shareIntent.setAction(Intent.ACTION_SEND);
            shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
            shareIntent.setType("text/plain");
            startActivity(Intent.createChooser(shareIntent, getString(R.string.share_chooser_title)));
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (aiService != null) {
            aiService.shutdown();
        }
        if (ttsService != null) {
            ttsService.shutdown();
        }
    }
}