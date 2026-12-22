package com.signbridge.ai;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.Toast;
import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;

public class HomeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        LinearLayout speechCard =
                findViewById(R.id.speechToTextCard);

        LinearLayout textCard =
                findViewById(R.id.textToSpeechCard);

        LinearLayout signCard =
                findViewById(R.id.signLanguageCard);

        // Open Speech to Text page
        speechCard.setOnClickListener(v ->
                startActivity(new Intent(
                        HomeActivity.this,
                        SpeechToTextActivity.class)));

        // Open Text to Speech page
        textCard.setOnClickListener(v ->
                startActivity(new Intent(
                        HomeActivity.this,
                        TextToSpeechActivity.class)));

        // Sign Language Recognition
        signCard.setOnClickListener(v ->
                startActivity(new Intent(
                        HomeActivity.this,
                        SignRecognitionActivity.class)));
    }
}