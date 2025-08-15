package com.example.bestnews;

import android.content.Context;
import android.media.AudioManager;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Log;
import java.util.HashMap;
import java.util.Locale;

public class TTSService implements TextToSpeech.OnInitListener, AudioManager.OnAudioFocusChangeListener {

    private static final String TAG = "TTSService";
    private static final String UTTERANCE_ID = "BestNews_TTS";

    // TTS播放状态枚举
    public enum PlaybackState {
        IDLE,           // 空闲状态
        INITIALIZING,   // 初始化中
        READY,          // 准备就绪
        PLAYING,        // 正在播放
        PAUSED,         // 已暂停
        STOPPED,        // 已停止
        ERROR           // 错误状态
    }

    private TextToSpeech textToSpeech;
    private AudioManager audioManager;
    private Context context;
    private boolean isInitialized = false;
    private TTSCallback callback;

    // 状态管理
    private PlaybackState currentState = PlaybackState.IDLE;
    private String currentText = null;
    private String pendingText = null;
    private boolean hasAudioFocus = false;

    // 播放参数
    private float currentSpeechRate = 1.0f;
    private float currentPitch = 1.0f;

    public interface TTSCallback {
        void onInitialized();
        void onError(String error);
        void onPlaybackStarted();
        void onPlaybackPaused();
        void onPlaybackStopped();
        void onPlaybackCompleted();
        void onProgress(int progress);
        void onStateChanged(PlaybackState state);
    }

    public TTSService(Context context) {
        this.context = context;
        this.audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        setState(PlaybackState.INITIALIZING);
        this.textToSpeech = new TextToSpeech(context, this);
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) {
            if (setupTTSEngine()) {
                isInitialized = true;
                setState(PlaybackState.READY);
                Log.d(TAG, "TTS initialization successful");

                if (callback != null) {
                    callback.onInitialized();
                }

                // 如果有待播放的文本，立即播放
                if (pendingText != null) {
                    speakText(pendingText);
                    pendingText = null;
                }
            } else {
                setState(PlaybackState.ERROR);
                if (callback != null) {
                    callback.onError(context.getString(R.string.tts_init_failed));
                }
            }
        } else {
            setState(PlaybackState.ERROR);
            Log.e(TAG, "TTS initialization failed with status: " + status);
            if (callback != null) {
                callback.onError(context.getString(R.string.tts_init_failed));
            }
        }
    }

    private boolean setupTTSEngine() {
        try {
            // 设置语言（优先中文，备选英文）
            int result = textToSpeech.setLanguage(Locale.CHINESE);
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                result = textToSpeech.setLanguage(Locale.ENGLISH);
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Log.e(TAG, "TTS language not supported");
                    return false;
                }
            }

            // 设置语音参数
            textToSpeech.setSpeechRate(currentSpeechRate);
            textToSpeech.setPitch(currentPitch);

            // 设置进度监听器
            textToSpeech.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override
                public void onStart(String utteranceId) {
                    if (UTTERANCE_ID.equals(utteranceId)) {
                        setState(PlaybackState.PLAYING);
                        Log.d(TAG, "TTS playback started");
                        if (callback != null) {
                            callback.onPlaybackStarted();
                        }
                    }
                }

                @Override
                public void onDone(String utteranceId) {
                    if (UTTERANCE_ID.equals(utteranceId)) {
                        Log.d(TAG, "TTS playback completed");
                        releaseAudioFocus();
                        setState(PlaybackState.READY);
                        currentText = null;
                        if (callback != null) {
                            callback.onPlaybackCompleted();
                        }
                    }
                }

                @Override
                public void onError(String utteranceId) {
                    if (UTTERANCE_ID.equals(utteranceId)) {
                        Log.e(TAG, "TTS playback error");
                        releaseAudioFocus();
                        setState(PlaybackState.ERROR);
                        currentText = null;
                        if (callback != null) {
                            callback.onError(context.getString(R.string.tts_play_failed));
                        }
                    }
                }

                @Override
                public void onRangeStart(String utteranceId, int start, int end, int frame) {
                    if (UTTERANCE_ID.equals(utteranceId) && currentText != null && callback != null) {
                        int progress = (int) ((float) start / currentText.length() * 100);
                        callback.onProgress(Math.min(100, Math.max(0, progress)));
                    }
                }

                @Override
                public void onStop(String utteranceId, boolean interrupted) {
                    if (UTTERANCE_ID.equals(utteranceId)) {
                        Log.d(TAG, "TTS playback stopped, interrupted: " + interrupted);
                        releaseAudioFocus();
                        if (interrupted) {
                            setState(PlaybackState.STOPPED);
                            if (callback != null) {
                                callback.onPlaybackStopped();
                            }
                        }
                        currentText = null;
                    }
                }
            });

            return true;
        } catch (Exception e) {
            Log.e(TAG, "Failed to setup TTS engine", e);
            return false;
        }
    }

    // ============================================================================
    // 播放控制核心方法
    // ============================================================================

    /**
     * 播放文本
     */
    public boolean speakText(String text) {
        if (text == null || text.trim().isEmpty()) {
            Log.w(TAG, "Text is empty, cannot speak");
            if (callback != null) {
                callback.onError(context.getString(R.string.tts_content_empty));
            }
            return false;
        }

        // 如果TTS还未初始化，保存文本等待初始化完成
        if (!isInitialized) {
            Log.d(TAG, "TTS not initialized yet, saving text for later playback");
            pendingText = text;
            setState(PlaybackState.INITIALIZING);
            return true;
        }

        // 检查当前状态是否允许播放
        if (currentState == PlaybackState.PLAYING) {
            Log.d(TAG, "Currently playing, stopping current playback first");
            stopSpeaking();
        }

        // 请求音频焦点
        if (!requestAudioFocus()) {
            Log.w(TAG, "Failed to get audio focus");
            if (callback != null) {
                callback.onError("Unable to get audio focus");
            }
            return false;
        }

        try {
            currentText = text.trim();

            // 构建播放参数
            HashMap<String, String> params = new HashMap<>();
            params.put(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, UTTERANCE_ID);

            // 开始播放
            int result = textToSpeech.speak(currentText, TextToSpeech.QUEUE_FLUSH, params);

            if (result == TextToSpeech.SUCCESS) {
                Log.d(TAG, "TTS speak command sent successfully");
                return true;
            } else {
                Log.e(TAG, "TTS speak command failed with result: " + result);
                releaseAudioFocus();
                setState(PlaybackState.ERROR);
                currentText = null;
                if (callback != null) {
                    callback.onError(context.getString(R.string.tts_play_failed));
                }
                return false;
            }
        } catch (Exception e) {
            Log.e(TAG, "Exception in speakText", e);
            releaseAudioFocus();
            setState(PlaybackState.ERROR);
            currentText = null;
            if (callback != null) {
                callback.onError(context.getString(R.string.tts_play_failed));
            }
            return false;
        }
    }

    /**
     * 暂停播放
     */
    public boolean pauseSpeaking() {
        if (!isInitialized) {
            Log.w(TAG, "TTS not initialized, cannot pause");
            return false;
        }

        if (currentState != PlaybackState.PLAYING) {
            Log.w(TAG, "Not currently playing, cannot pause. Current state: " + currentState);
            return false;
        }

        try {
            // Android TTS 不支持真正的暂停，只能停止
            int result = textToSpeech.stop();
            if (result == TextToSpeech.SUCCESS) {
                setState(PlaybackState.PAUSED);
                Log.d(TAG, "TTS paused (stopped) successfully");
                if (callback != null) {
                    callback.onPlaybackPaused();
                }
                return true;
            } else {
                Log.e(TAG, "Failed to pause TTS, result: " + result);
                return false;
            }
        } catch (Exception e) {
            Log.e(TAG, "Exception in pauseSpeaking", e);
            setState(PlaybackState.ERROR);
            if (callback != null) {
                callback.onError("Failed to pause playback");
            }
            return false;
        }
    }

    /**
     * 停止播放
     */
    public boolean stopSpeaking() {
        if (!isInitialized) {
            Log.w(TAG, "TTS not initialized, cannot stop");
            return false;
        }

        if (currentState == PlaybackState.IDLE || currentState == PlaybackState.READY) {
            Log.d(TAG, "Already stopped or ready, no action needed");
            return true;
        }

        try {
            int result = textToSpeech.stop();
            if (result == TextToSpeech.SUCCESS) {
                releaseAudioFocus();
                setState(PlaybackState.STOPPED);
                currentText = null;
                Log.d(TAG, "TTS stopped successfully");
                if (callback != null) {
                    callback.onPlaybackStopped();
                }
                return true;
            } else {
                Log.e(TAG, "Failed to stop TTS, result: " + result);
                return false;
            }
        } catch (Exception e) {
            Log.e(TAG, "Exception in stopSpeaking", e);
            setState(PlaybackState.ERROR);
            if (callback != null) {
                callback.onError("Failed to stop playback");
            }
            return false;
        }
    }

    /**
     * 恢复播放（重新播放当前文本）
     */
    public boolean resumeSpeaking() {
        if (currentState == PlaybackState.PAUSED && currentText != null) {
            Log.d(TAG, "Resuming playback of current text");
            return speakText(currentText);
        } else {
            Log.w(TAG, "Cannot resume: not in paused state or no current text");
            return false;
        }
    }

    // ============================================================================
    // 音频焦点管理
    // ============================================================================

    private boolean requestAudioFocus() {
        if (audioManager == null) return false;

        int result = audioManager.requestAudioFocus(
                this,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
        );

        hasAudioFocus = (result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED);
        Log.d(TAG, "Audio focus request result: " + (hasAudioFocus ? "granted" : "denied"));
        return hasAudioFocus;
    }

    private void releaseAudioFocus() {
        if (audioManager != null && hasAudioFocus) {
            audioManager.abandonAudioFocus(this);
            hasAudioFocus = false;
            Log.d(TAG, "Audio focus released");
        }
    }

    @Override
    public void onAudioFocusChange(int focusChange) {
        Log.d(TAG, "Audio focus changed: " + focusChange);

        switch (focusChange) {
            case AudioManager.AUDIOFOCUS_LOSS:
            case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT:
                // 失去音频焦点，暂停播放
                if (currentState == PlaybackState.PLAYING) {
                    pauseSpeaking();
                }
                break;

            case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK:
                // 可以降低音量继续播放，但TTS通常建议暂停
                if (currentState == PlaybackState.PLAYING) {
                    pauseSpeaking();
                }
                break;

            case AudioManager.AUDIOFOCUS_GAIN:
                // 重新获得音频焦点，可以恢复播放
                // 注意：这里不自动恢复，让用户手动控制
                Log.d(TAG, "Audio focus regained, ready to resume if needed");
                break;
        }
    }

    // ============================================================================
    // 状态管理
    // ============================================================================

    private void setState(PlaybackState newState) {
        if (currentState != newState) {
            PlaybackState oldState = currentState;
            currentState = newState;
            Log.d(TAG, "State changed from " + oldState + " to " + newState);

            if (callback != null) {
                callback.onStateChanged(newState);
            }
        }
    }

    // ============================================================================
    // 公共方法
    // ============================================================================

    public void setCallback(TTSCallback callback) {
        this.callback = callback;
    }

    public PlaybackState getCurrentState() {
        return currentState;
    }

    public boolean isPlaying() {
        return currentState == PlaybackState.PLAYING;
    }

    public boolean isPaused() {
        return currentState == PlaybackState.PAUSED;
    }

    public boolean isReady() {
        return isInitialized && currentState != PlaybackState.ERROR;
    }

    public String getCurrentText() {
        return currentText;
    }

    public void setSpeechRate(float rate) {
        // 语速范围：0.5f - 2.0f
        float clampedRate = Math.max(0.5f, Math.min(2.0f, rate));
        currentSpeechRate = clampedRate;

        if (isInitialized) {
            textToSpeech.setSpeechRate(clampedRate);
            Log.d(TAG, "Speech rate set to: " + clampedRate);
        }
    }

    public void setPitch(float pitch) {
        // 音调范围：0.5f - 2.0f
        float clampedPitch = Math.max(0.5f, Math.min(2.0f, pitch));
        currentPitch = clampedPitch;

        if (isInitialized) {
            textToSpeech.setPitch(clampedPitch);
            Log.d(TAG, "Pitch set to: " + clampedPitch);
        }
    }

    public float getCurrentSpeechRate() {
        return currentSpeechRate;
    }

    public float getCurrentPitch() {
        return currentPitch;
    }

    public void shutdown() {
        Log.d(TAG, "Shutting down TTS service");

        // 停止播放
        if (currentState == PlaybackState.PLAYING) {
            stopSpeaking();
        }

        // 释放音频焦点
        releaseAudioFocus();

        // 关闭TTS引擎
        if (textToSpeech != null) {
            textToSpeech.stop();
            textToSpeech.shutdown();
            textToSpeech = null;
        }

        // 重置状态
        isInitialized = false;
        currentText = null;
        pendingText = null;
        setState(PlaybackState.IDLE);

        Log.d(TAG, "TTS service shutdown completed");
    }
}