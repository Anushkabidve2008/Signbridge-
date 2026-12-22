package com.signbridge.ai;

import com.google.gson.JsonObject;
import java.util.Map;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface ApiService {

    @POST("api/auth/register")
    Call<JsonObject> registerUser(
            @Body Map<String, String> user
    );

    @POST("api/auth/login")
    Call<JsonObject> loginUser(
            @Body Map<String, String> user
    );
}