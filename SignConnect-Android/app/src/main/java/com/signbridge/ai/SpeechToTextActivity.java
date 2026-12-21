package com.signbridge.ai;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;

public class SpeechToTextActivity extends AppCompatActivity {

    private SpeechRecognizer recognizer;
    private Intent speechIntent;

    private Button micButton;
    private TextView statusText;
    private TextView resultText;
    private ScrollView resultScroll;

    private boolean listening = false;
    private boolean sessionActive = false;

    private final StringBuilder savedText = new StringBuilder();
    private String partialText = "";

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private ActivityResultLauncher<String> permissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_speech_to_text);

        micButton = findViewById(R.id.micButton);
        statusText = findViewById(R.id.statusText);
        resultText = findViewById(R.id.resultText);
        resultScroll = findViewById(R.id.resultScroll);

        TextView backButton = findViewById(R.id.backButton);

        backButton.setOnClickListener(v -> finish());
        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                granted -> {
                    if (granted) {
                        startMicrophone();
                    } else {
                        Toast.makeText(this,
                                "Microphone permission is required",
                                Toast.LENGTH_LONG).show();
                    }
                });

        micButton.setOnClickListener(v -> {
            if (listening) {
                stopMicrophone();
            } else {
                checkPermission();
            }
        });
    }

    private void checkPermission() {

        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {

            startMicrophone();

        } else {

            permissionLauncher.launch(
                    Manifest.permission.RECORD_AUDIO);
        }
    }

    private void startMicrophone() {

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this,
                    "Speech recognition is unavailable",
                    Toast.LENGTH_LONG).show();
            return;
        }

        if (recognizer == null) {
            createRecognizer();
        }

        listening = true;

        micButton.setText("Stop Microphone");
        statusText.setText("Listening... Speak now");

        startSession();
    }

    private void createRecognizer() {

        recognizer = SpeechRecognizer.createSpeechRecognizer(this);

        speechIntent = new Intent(
                RecognizerIntent.ACTION_RECOGNIZE_SPEECH);

        speechIntent.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);

        speechIntent.putExtra(
                RecognizerIntent.EXTRA_PARTIAL_RESULTS,
                true);

        recognizer.setRecognitionListener(
                new RecognitionListener() {

                    @Override
                    public void onReadyForSpeech(Bundle params) {
                        if (listening) {
                            statusText.setText("Listening... Speak now");
                        }
                    }

                    @Override
                    public void onBeginningOfSpeech() {
                        if (listening) {
                            statusText.setText("Listening to your voice...");
                        }
                    }

                    @Override
                    public void onPartialResults(Bundle results) {

                        if (!listening) return;

                        ArrayList<String> words =
                                results.getStringArrayList(
                                        SpeechRecognizer.RESULTS_RECOGNITION);

                        if (words != null && !words.isEmpty()) {
                            partialText = words.get(0);
                            updateText();
                        }
                    }

                    @Override
                    public void onResults(Bundle results) {

                        sessionActive = false;

                        ArrayList<String> words =
                                results.getStringArrayList(
                                        SpeechRecognizer.RESULTS_RECOGNITION);

                        if (words != null && !words.isEmpty()) {
                            savedText.append(words.get(0)).append(" ");
                        } else if (!partialText.isEmpty()) {
                            savedText.append(partialText).append(" ");
                        }

                        partialText = "";
                        updateText();

                        if (listening) {
                            restartSession();
                        } else {
                            showStopped();
                        }
                    }

                    @Override
                    public void onError(int error) {

                        sessionActive = false;

                        if (!partialText.isEmpty()) {
                            savedText.append(partialText).append(" ");
                            partialText = "";
                            updateText();
                        }

                        if (!listening) {
                            showStopped();
                            return;
                        }

                        if (error == SpeechRecognizer.ERROR_NO_MATCH
                                || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {

                            restartSession();

                        } else {

                            listening = false;
                            showStopped();

                            Toast.makeText(
                                    SpeechToTextActivity.this,
                                    "Speech recognition stopped. Tap Start to try again.",
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }

                    @Override
                    public void onEndOfSpeech() {
                        if (listening) {
                            statusText.setText("Processing...");
                        }
                    }

                    @Override
                    public void onRmsChanged(float rmsdB) {
                    }

                    @Override
                    public void onBufferReceived(byte[] buffer) {
                    }

                    @Override
                    public void onEvent(int eventType, Bundle params) {
                    }
                });
    }

    private void startSession() {

        if (listening && recognizer != null && !sessionActive) {

            sessionActive = true;
            recognizer.startListening(speechIntent);
        }
    }

    private void restartSession() {

        handler.removeCallbacksAndMessages(null);

        handler.postDelayed(() -> {
            if (listening) {
                statusText.setText("Listening... Speak now");
                startSession();
            }
        }, 700);
    }

    private void stopMicrophone() {

        listening = false;

        handler.removeCallbacksAndMessages(null);

        if (recognizer != null && sessionActive) {

            statusText.setText("Finishing...");
            micButton.setEnabled(false);

            recognizer.stopListening();

            handler.postDelayed(() -> {
                if (sessionActive && !listening) {

                    recognizer.cancel();
                    sessionActive = false;

                    if (!partialText.isEmpty()) {
                        savedText.append(partialText).append(" ");
                        partialText = "";
                        updateText();
                    }

                    showStopped();
                }
            }, 2500);

        } else {
            showStopped();
        }
    }

    private void showStopped() {

        handler.removeCallbacksAndMessages(null);

        micButton.setEnabled(true);
        micButton.setText("Start Microphone");
        statusText.setText("Microphone off");
    }

    private void updateText() {

        resultText.setText(
                savedText.toString() + partialText);

        resultScroll.post(() ->
                resultScroll.fullScroll(ScrollView.FOCUS_DOWN));
    }

    @Override
    protected void onStop() {

        listening = false;
        handler.removeCallbacksAndMessages(null);

        if (recognizer != null) {
            recognizer.cancel();
        }

        sessionActive = false;

        if (!partialText.isEmpty()) {
            savedText.append(partialText).append(" ");
            partialText = "";
            updateText();
        }

        showStopped();

        super.onStop();
    }

    @Override
    protected void onDestroy() {

        handler.removeCallbacksAndMessages(null);

        if (recognizer != null) {
            recognizer.destroy();
        }

        super.onDestroy();
    }
}