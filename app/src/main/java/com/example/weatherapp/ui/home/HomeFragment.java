package com.example.weatherapp.ui.home;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.os.Handler;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.AbsoluteSizeSpan;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.example.weatherapp.MainActivity;
import com.example.weatherapp.R;
import com.example.weatherapp.WeatherRVAdapter;
import com.example.weatherapp.WeatherRVModel;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.textfield.TextInputEditText;
import com.squareup.picasso.Picasso;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment {

    private RelativeLayout homeRL;
    private ProgressBar loadingPB;
    private TextView cityNameTV, tempTV, conditionTV;
    private TextInputEditText cityEdt;
    private ImageView backIV, iconIV, searchIV;
    private RecyclerView weatherRV;
    private Button retryButton, skipButton;

    private ArrayList<WeatherRVModel> weatherRVModelArrayList;
    private WeatherRVAdapter weatherRVAdapter;

    private LocationManager locationManager;
    private int PERMISSION_CODE = 1;
    private String cityName;

    private TextView minTemp, maxTemp, tvHumidity, tvWind;

    public HomeFragment() {

    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_home, container, false);

        homeRL = root.findViewById(R.id.idRLHome);
        loadingPB = root.findViewById(R.id.idPBLoading);
        cityNameTV = root.findViewById(R.id.idTVCityName);
        tempTV = root.findViewById(R.id.idTVTemp);
        conditionTV = root.findViewById(R.id.idTVCondition);
        cityEdt = root.findViewById(R.id.idEDtCityName);
        backIV = root.findViewById(R.id.idIVBack);
        iconIV = root.findViewById(R.id.idIVIcon);
        //searchIV = root.findViewById(R.id.idIVSearch);
        weatherRV = root.findViewById(R.id.idRVWeather);
        retryButton = root.findViewById(R.id.retryButton);
        skipButton = root.findViewById(R.id.skipButton);

        minTemp = root.findViewById(R.id.minTemp);
        maxTemp = root.findViewById(R.id.maxTemp);
        tvWind = root.findViewById(R.id.tvWind);
        tvHumidity = root.findViewById(R.id.tvHumidity);

        backIV = root.findViewById(R.id.idIVBack);

        retryButton.setVisibility(View.GONE);
        skipButton.setVisibility(View.GONE);
        homeRL.setVisibility(View.GONE);

        weatherRVModelArrayList = new ArrayList<>();
        weatherRVAdapter = new WeatherRVAdapter(getContext(), weatherRVModelArrayList);
        weatherRV.setAdapter(weatherRVAdapter);

        locationManager = (LocationManager) getActivity().getSystemService(Context.LOCATION_SERVICE);

        // to check location permission
        if (ActivityCompat.checkSelfPermission(getContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(getContext(), Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(getActivity(),
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, PERMISSION_CODE);
        } else {
            if (!isNetworkAvailable()) {
                showRetryButton();
                Toast.makeText(getContext(), "No internet connection. Please check your network.", Toast.LENGTH_SHORT).show();
            } else {
                fetchLocationAndCity();
            }
        }

        retryButton.setOnClickListener(view -> {
            retryButton.setVisibility(View.GONE);
            skipButton.setVisibility(View.GONE);
            loadingPB.setVisibility(View.VISIBLE);
            fetchLocationAndCity();
        });
        skipButton.setOnClickListener(view -> {
            retryButton.setVisibility(View.GONE);
            skipButton.setVisibility(View.GONE);
            loadingPB.setVisibility(View.VISIBLE);
            if (!isNetworkAvailable()) {
                Toast.makeText(getContext(), "No internet connection. Please check your network.", Toast.LENGTH_SHORT).show();
                showRetryButton();
            }
            getWeatherInfo("Khulna");
        });

        homeRL.setOnTouchListener((v, event) -> {
            hideKeyboard();
            cityEdt.clearFocus();
            return false;
        });

        cityEdt.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent event) {
                if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_DONE ||
                        actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {

                    String city = cityEdt.getText().toString().trim();

                    if (!city.isEmpty()) {
                        getWeatherInfo(city);
                    } else {
                        Toast.makeText(getActivity(), "Please enter city name", Toast.LENGTH_SHORT).show();
                    }

                    hideKeyboard();
                    cityEdt.clearFocus();

                    return true;
                }
                return false;
            }
        });

//        searchIV.setOnClickListener(view -> {
//            String city = cityEdt.getText().toString().trim();
//            if (city.isEmpty()) {
//                Toast.makeText(getContext(), "Please enter city name", Toast.LENGTH_SHORT).show();
//            } else {
//                getWeatherInfo(city);
//            }
//            hideKeyboard();
//            cityEdt.clearFocus();
//        });

        return root;
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null && getActivity().getCurrentFocus() != null) {
            imm.hideSoftInputFromWindow(getActivity().getCurrentFocus().getWindowToken(), 0);
        }
    }

    private void fetchLocationAndCity() {
        loadingPB.setVisibility(View.VISIBLE);
        homeRL.setVisibility(View.GONE);
        skipButton.setVisibility(View.GONE);

        if (!isNetworkAvailable()) {
            showRetryButton();
            Toast.makeText(getContext(), "No internet connection. Please check your network.", Toast.LENGTH_SHORT).show();
            return;
        }

        FusedLocationProviderClient fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(getContext());

        if (ActivityCompat.checkSelfPermission(getContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(getContext(), Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(getActivity(),
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, PERMISSION_CODE);
            return;
        }


        final boolean[] locationFound = {false};
        Handler timeoutHandler = new Handler();
        Runnable timeoutRunnable = () -> {
            if (!locationFound[0]) {
                showRetryButton();
                Toast.makeText(getContext(), "Unable to fetch location. Please try again.", Toast.LENGTH_SHORT).show();
            }
        };
        timeoutHandler.postDelayed(timeoutRunnable, 10000); // 10 seconds timeout

        fusedLocationProviderClient.getLastLocation().addOnSuccessListener(location -> {
            locationFound[0] = true;
            timeoutHandler.removeCallbacks(timeoutRunnable);

            if (location != null) {
                double latitude = location.getLatitude();
                double longitude = location.getLongitude();
                Log.d("WeatherApp", "Latitude: " + latitude + ", Longitude: " + longitude);

                new Thread(() -> {
                    try {
                        Geocoder gcd = new Geocoder(getContext(), Locale.getDefault());
                        List<Address> addressList = gcd.getFromLocation(latitude, longitude, 10);
                        if (addressList != null && !addressList.isEmpty()) {
                            for (Address address : addressList) {
                                if (address != null && address.getLocality() != null && !address.getLocality().isEmpty()) {
                                    cityName = address.getLocality();
                                    Log.d("WeatherApp", "City Name: " + cityName);

                                    Log.d("WeatherApp", "City Name: " + cityName);

                                    getActivity().runOnUiThread(() -> getWeatherInfo(cityName));
                                    break;
                                }
                            }
                        } else {
                            getActivity().runOnUiThread(() -> {
                                Toast.makeText(getContext(), "City name not found.", Toast.LENGTH_SHORT).show();
                                showRetryButton();
                            });
                        }
                    } catch (IOException e) {
                        e.printStackTrace();
                        getActivity().runOnUiThread(() -> {
                            Toast.makeText(getContext(), "Error fetching city name.", Toast.LENGTH_SHORT).show();
                            showRetryButton();
                        });
                    }
                }).start();
            } else {
                getActivity().runOnUiThread(() -> {
                    Toast.makeText(getContext(), "Location not available.", Toast.LENGTH_SHORT).show();
                    showRetryButton();
                });
            }
        }).addOnFailureListener(e -> {
            locationFound[0] = false;
            timeoutHandler.removeCallbacks(timeoutRunnable);
            Toast.makeText(getContext(), "Failed to fetch location. Try again.", Toast.LENGTH_SHORT).show();
            showRetryButton();
        });
    }


    private void showRetryButton() {
        loadingPB.setVisibility(View.GONE);
        retryButton.setVisibility(View.VISIBLE);
        skipButton.setVisibility(View.VISIBLE);
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager connectivityManager = (ConnectivityManager) getActivity().getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivityManager != null) {
            Network currentNetwork = connectivityManager.getActiveNetwork();

            if (currentNetwork != null) {
                NetworkCapabilities networkCapabilities = connectivityManager.getNetworkCapabilities(currentNetwork);

                return networkCapabilities != null &&
                        (networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                                networkCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR));
            }
        }
        return false;
    }

    //function to get weather info from cityname
    private void getWeatherInfo(String cityName) {
        if (!isNetworkAvailable()) {
            Toast.makeText(getContext(), "No internet connection. Please check your network.", Toast.LENGTH_SHORT).show();
            showRetryButton();
            return;
        }

        String url = "https://api.weatherapi.com/v1/forecast.json?key=d52e1c6635584c88891185552242902&q=" + cityName + "&days=1&aqi=yes&alerts=no";

        RequestQueue requestQueue = Volley.newRequestQueue(getContext());

        JsonObjectRequest jsonObjectRequest = new JsonObjectRequest(Request.Method.GET, url, null,
                new Response.Listener<JSONObject>() {
                    @SuppressLint("NotifyDataSetChanged")
                    @Override
                    public void onResponse(JSONObject response) {
                        loadingPB.setVisibility(View.GONE);
                        homeRL.setVisibility(View.VISIBLE);
                        weatherRVModelArrayList.clear();

                        try {
                            String isDay = response.getJSONObject("current").getString("is_day");
                            if (isDay.equals("1")) {
                                backIV.setImageResource(R.drawable.gradient_background4);
                            } else {
                                backIV.setImageResource(R.drawable.gradient_background);
                            }


                            String fetchedCityName = response.getJSONObject("location").getString("name");
                            cityNameTV.setText(fetchedCityName);

                            String temperature = response.getJSONObject("current").getString("temp_c");
                            SpannableString spannableString = new SpannableString(temperature + "°C");

                            int start = spannableString.length() - 1;
                            int end = spannableString.length();
                            spannableString.setSpan(new AbsoluteSizeSpan(18, true), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

                            tempTV.setText(spannableString);


                            String condition = response.getJSONObject("current").getJSONObject("condition").getString("text");
                            String conditionIconUrl = response.getJSONObject("current").getJSONObject("condition").getString("icon");
                            Picasso.get().load("https:".concat(conditionIconUrl)).into(iconIV);
                            conditionTV.setText(condition);

                            String currentHumidity = response.getJSONObject("current").getString("humidity");
                            tvHumidity.setText(currentHumidity+"%");

                            tvWind.setText(response.getJSONObject("current").getString("wind_kph") +" km/h");
                            String minimumTemp = response.getJSONObject("forecast")
                                    .getJSONArray("forecastday")
                                    .getJSONObject(0)
                                    .getJSONObject("day")
                                    .getString("mintemp_c");

                            minTemp.setText("Min: "+minimumTemp+"°c");

                            String maximumTemp = response.getJSONObject("forecast")
                                    .getJSONArray("forecastday")
                                    .getJSONObject(0)
                                    .getJSONObject("day")
                                    .getString("maxtemp_c");

                            maxTemp.setText("Max: "+maximumTemp+"°c");

                            JSONArray hourArray = response.getJSONObject("forecast")
                                    .getJSONArray("forecastday")
                                    .getJSONObject(0)
                                    .getJSONArray("hour");

                            for (int i = 0; i < hourArray.length(); ++i) {
                                JSONObject hourObj = hourArray.getJSONObject(i);
                                String time = hourObj.getString("time");
                                String temp = hourObj.getString("temp_c");
                                String img = hourObj.getJSONObject("condition").getString("icon");
                                String wind = hourObj.getString("wind_kph");
                                weatherRVModelArrayList.add(new WeatherRVModel(time, temp, img, wind));
                            }
                            weatherRVAdapter.notifyDataSetChanged();
                        } catch (JSONException e) {
                            e.printStackTrace();
                            Toast.makeText(getContext(), "Error parsing weather data!", Toast.LENGTH_SHORT).show();
                        }
                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        loadingPB.setVisibility(View.GONE);

                        if (weatherRVModelArrayList.isEmpty()) {
                            showRetryButton();
                        } else {
                            Toast.makeText(getContext(), "Failed to get data! Check your connection.", Toast.LENGTH_SHORT).show();
                        }

                        Log.e("WeatherApp", "Volley Error: " + error.getMessage());
                    }
                });

        requestQueue.add(jsonObjectRequest);
    }
}
