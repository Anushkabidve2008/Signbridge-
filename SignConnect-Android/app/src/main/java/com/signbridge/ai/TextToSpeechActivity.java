package com.signbridge.ai;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class TextToSpeechActivity extends AppCompatActivity {

    private TextToSpeech tts;
    private EditText messageInput;
    private Button speakButton, stopButton;
    private TextView statusText;

    private boolean ready = false;
    private boolean destroyed = false;
    private int utteranceNumber = 0;
    private String activeUtterance;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_text_to_speech);

        messageInput = findViewById(R.id.messageInput);
        speakButton = findViewById(R.id.speakButton);
        stopButton = findViewById(R.id.stopButton);
        statusText = findViewById(R.id.ttsStatus);

        TextView backButton = findViewById(R.id.ttsBackButton);
        ImageView headphoneIcon = findViewById(R.id.headphoneIcon);

        backButton.setOnClickListener(v -> finish());

        // Rounded backgrounds
        headphoneIcon.setBackground(
                roundedBackground("#BDF4DC", 50));

        messageInput.setBackground(
                roundedBackground("#FFFFFF", 20));

        statusText.setBackground(
                roundedBackground("#D9E7FF", 16));

        speakButton.setBackgroundTintList(null);
        speakButton.setBackground(
                roundedBackground("#078653", 28));

        stopButton.setBackgroundTintList(null);
        stopButton.setBackground(
                roundedBackground("#D9E7FF", 28));

        speakButton.setEnabled(false);
        stopButton.setEnabled(false);
        statusText.setText("Starting speech engine...");

        // Initialize Text to Speech
        tts = new TextToSpeech(this, status ->
                statusText.post(() -> {

                    if (destroyed) return;

                    if (status == TextToSpeech.SUCCESS && tts != null) {

                        ready = true;

                        tts.setOnUtteranceProgressListener(
                                new UtteranceProgressListener() {

                                    @Override
                                    public void onStart(String id) {
                                        runOnUiThread(() -> {
                                            if (id.equals(activeUtterance)) {
                                                statusText.setText("Speaking...");
                                            }
                                        });
                                    }

                                    @Override
                                    public void onDone(String id) {
                                        runOnUiThread(() ->
                                                finishSpeech(id, "Ready to speak"));
                                    }

                                    @Override
                                    public void onError(String id) {
                                        runOnUiThread(() ->
                                                finishSpeech(id, "Speech failed"));
                                    }
                                });

                        speakButton.setEnabled(true);
                        statusText.setText("Ready to speak");

                    } else {
                        statusText.setText("Speech engine unavailable");
                    }
                }));

        speakButton.setOnClickListener(v -> speakMessage());
        stopButton.setOnClickListener(v -> stopSpeech());
    }

    private GradientDrawable roundedBackground(
            String color, int radius) {

        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(Color.parseColor(color));
        drawable.setCornerRadius(
                radius * getResources().getDisplayMetrics().density);

        return drawable;
    }

    private void speakMessage() {

        String message = messageInput.getText()
                .toString().trim();

        if (message.isEmpty()) {
            messageInput.setError("Enter your message");
            messageInput.requestFocus();
            return;
        }

        if (!ready || tts == null) return;

        if (message.length() > TextToSpeech.getMaxSpeechInputLength()) {
            messageInput.setError("Please shorten your message");
            return;
        }

        activeUtterance = "message_" + (++utteranceNumber);

        stopButton.setEnabled(true);
        statusText.setText("Speaking...");

        Bundle params = new Bundle();
        params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f);

        int result = tts.speak(
                message,
                TextToSpeech.QUEUE_FLUSH,
                params,
                activeUtterance
        );
        if (result == TextToSpeech.ERROR) {
            finishSpeech(activeUtterance, "Speech failed");
        }
    }

    private void finishSpeech(String id, String status) {

        if (destroyed || id == null ||
                !id.equals(activeUtterance)) return;

        activeUtterance = null;
        stopButton.setEnabled(false);
        statusText.setText(status);
    }

    private void stopSpeech() {

        activeUtterance = null;

        if (tts != null) {
            tts.stop();
        }

        stopButton.setEnabled(false);

        if (ready) {
            statusText.setText("Ready to speak");
        }
    }

    @Override
    protected void onStop() {
        stopSpeech();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        destroyed = true;

        if (tts != null) {
            tts.shutdown();
            tts = null;
        }

        super.onDestroy();
    }
}