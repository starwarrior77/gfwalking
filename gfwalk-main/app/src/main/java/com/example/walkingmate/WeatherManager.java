package com.example.walkingmate;

import android.content.Context;
import android.util.Log;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

public class WeatherManager {
    private static final String API_KEY = "YOUR_OPENWEATHERMAP_API_KEY"; // TODO: secrets.xml에서 가져오기
    private static final String BASE_URL = "http://api.openweathermap.org/data/2.5/weather";

    public interface WeatherCallback {
        void onWeatherLoaded(String weatherIcon, String temperature);
    }

    public static void getWeather(Context context, double lat, double lon, final WeatherCallback callback) {
        String url = String.format("%s?lat=%.2f&lon=%.2f&units=metric&appid=%s", BASE_URL, lat, lon, API_KEY);

        // Ensure to use Application context for initializing RequestQueue
        RequestQueue queue = Volley.newRequestQueue(context.getApplicationContext());

        JsonObjectRequest jsonObjectRequest = new JsonObjectRequest(Request.Method.GET, url, null,
                response -> {
                    try {
                        JSONObject weatherObject = response.getJSONArray("weather").getJSONObject(0);
                        String weatherIcon = weatherObject.getString("icon");

                        JSONObject mainObject = response.getJSONObject("main");
                        String temperature = mainObject.getString("temp") + "°C";

                        callback.onWeatherLoaded(weatherIcon, temperature);
                    } catch (JSONException e) {
                        e.printStackTrace();
                    }
                },
                error -> Log.e("WeatherManager", "Error fetching weather data", error)
        );

        queue.add(jsonObjectRequest);
    }
}
