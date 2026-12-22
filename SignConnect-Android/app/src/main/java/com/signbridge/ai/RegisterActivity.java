
package com.signbridge.ai;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegisterActivity extends AppCompatActivity {

    EditText nameInput, registerEmail, mobileInput;
    EditText registerPassword, confirmPassword;
    Button createAccountButton;
    TextView goToLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        nameInput = findViewById(R.id.nameInput);
        registerEmail = findViewById(R.id.registerEmail);
        mobileInput = findViewById(R.id.mobileInput);
        registerPassword = findViewById(R.id.registerPassword);
        confirmPassword = findViewById(R.id.confirmPassword);

        createAccountButton = findViewById(R.id.createAccountButton);
        goToLogin = findViewById(R.id.goToLogin);

        createAccountButton.setOnClickListener(v -> registerUser());

        goToLogin.setOnClickListener(v -> {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
    }

    private void registerUser() {

        String name = nameInput.getText().toString().trim();
        String email = registerEmail.getText().toString().trim();
        String mobile = mobileInput.getText().toString().trim();
        String password = registerPassword.getText().toString();
        String confirm = confirmPassword.getText().toString();

        if (name.isEmpty() || email.isEmpty() ||
                mobile.isEmpty() || password.isEmpty() ||
                confirm.isEmpty()) {

            Toast.makeText(this, "Please fill all fields",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        if (!password.equals(confirm)) {
            confirmPassword.setError("Passwords do not match");
            return;
        }

        Map<String, String> user = new HashMap<>();
        user.put("name", name);
        user.put("email", email);
        user.put("mobile", mobile);
        user.put("password", password);

        ApiService api = ApiClient.getClient()
                .create(ApiService.class);

        createAccountButton.setEnabled(false);

        api.registerUser(user).enqueue(new Callback<JsonObject>() {

            @Override
            public void onResponse(Call<JsonObject> call,
                                   Response<JsonObject> response) {

                createAccountButton.setEnabled(true);

                if (response.isSuccessful()) {

                    Toast.makeText(RegisterActivity.this,
                            "Account created successfully!",
                            Toast.LENGTH_LONG).show();

                    startActivity(new Intent(
                            RegisterActivity.this,
                            MainActivity.class));
                    finish();

                } else {

                    Toast.makeText(RegisterActivity.this,
                            "Registration failed: " + response.code(),
                            Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {

                createAccountButton.setEnabled(true);

                android.util.Log.e("REGISTER_ERROR",
                        "Connection failed", t);

                Toast.makeText(RegisterActivity.this,
                        "Error: " + t.toString(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }
}