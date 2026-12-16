package com.example.tofesmakom;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

public class CityRepository {

    // רשימה סטטית בזיכרון כדי שתיטען פעם אחת ותהיה זמינה מיד ב-GameActivity
    private static List<City> cachedCityList = new ArrayList<>();
    private static boolean isLoadedFromApi = false;

    private static final String PREFS_NAME = "TofesMakomCitiesCache";
    private static final String KEY_CITIES_JSON = "gov_cities_json";
    private static final String GOV_API_URL =
            "https://data.gov.il/api/3/action/datastore_search?resource_id=5c78e9fa-c2e2-4771-93ff-7f400a12f7ba&limit=1500";

    private final Context context;

    public interface OnCitiesLoadedListener {
        void onLoaded(int count, boolean fromNetwork);
    }

    public CityRepository(Context context) {
        this.context = context.getApplicationContext();
        if (cachedCityList.isEmpty()) {
            loadFromLocalCacheOrMock();
        }
    }

    // פונקציה שנקראת פעם אחת במסך הפתיחה (MainActivity)
    public void fetchCitiesFromGovApi(OnCitiesLoadedListener listener) {
        if (isLoadedFromApi && !cachedCityList.isEmpty()) {
            if (listener != null) listener.onLoaded(cachedCityList.size(), true);
            return;
        }

        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                URL url = new URL(GOV_API_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);

                if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8)
                    );
                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                    reader.close();

                    String rawJson = response.toString();
                    List<City> parsedCities = parseGovJson(rawJson);

                    if (!parsedCities.isEmpty()) {
                        cachedCityList = parsedCities;
                        isLoadedFromApi = true;

                        // שמירת גיבוי מקומי ליום הבחינה
                        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                        prefs.edit().putString(KEY_CITIES_JSON, rawJson).apply();

                        notifyListener(listener, cachedCityList.size(), true);
                        return;
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

            // במקרה שאין אינטרנט - טעינה מהגיבוי המקומי או נתוני דמה
            loadFromLocalCacheOrMock();
            notifyListener(listener, cachedCityList.size(), false);
        });
    }

    private void notifyListener(OnCitiesLoadedListener listener, int count, boolean fromNetwork) {
        if (listener != null) {
            new Handler(Looper.getMainLooper()).post(() -> listener.onLoaded(count, fromNetwork));
        }
    }

    private void loadFromLocalCacheOrMock() {
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            String savedJson = prefs.getString(KEY_CITIES_JSON, null);
            if (savedJson != null) {
                List<City> parsed = parseGovJson(savedJson);
                if (!parsed.isEmpty()) {
                    cachedCityList = parsed;
                    return;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        if (cachedCityList.isEmpty()) {
            loadMockData();
        }
    }

    private List<City> parseGovJson(String rawJson) {
        List<City> result = new ArrayList<>();
        try {
            JSONObject root = new JSONObject(rawJson);
            JSONObject resultObj = root.getJSONObject("result");
            JSONArray records = resultObj.getJSONArray("records");

            for (int i = 0; i < records.length(); i++) {
                JSONObject rec = records.getJSONObject(i);
                // שדות המאגר הרשמי של רשות האוכלוסין
                String rawName = rec.optString("שם_ישוב", "").trim();
                String rawNafa = rec.optString("שם_נפה", "").trim();

                // סינון רשומות ריקות או "לא רשום"
                if (rawName.isEmpty() || rawName.equals("לא רשום") || rawName.startsWith("שבט ")) {
                    continue;
                }

                // ניקוי רווחים כפולים שקיימים לעיתים בנתוני המדינה
                String cleanName = rawName.replaceAll("\\s+", " ");
                String mappedRegion = mapNafaToRegion(rawNafa);

                result.add(new City(cleanName, mappedRegion));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result;
    }

    // המרת שם הנפה הרשמי לאזורי המשחק
    private String mapNafaToRegion(String nafa) {
        if (nafa.contains("צפת") || nafa.contains("כנרת") || nafa.contains("יזרעאל")
                || nafa.contains("עכו") || nafa.contains("גולן") || nafa.contains("חיפה") || nafa.contains("חדרה")) {
            return "צפון";
        }
        if (nafa.contains("השרון") || nafa.contains("פתח תקווה") || nafa.contains("רמלה")
                || nafa.contains("רחובות") || nafa.contains("תל אביב")) {
            return "מרכז";
        }
        if (nafa.contains("אשקלון") || nafa.contains("באר שבע")) {
            return "דרום";
        }
        if (nafa.contains("ירושלים")) {
            return "ירושלים";
        }
        if (nafa.contains("יהודה") || nafa.contains("שומרון") || nafa.contains("ראמאללה")
                || nafa.contains("שכם") || nafa.contains("חברון") || nafa.contains("בית לחם")
                || nafa.contains("ג'נין") || nafa.contains("טול כרם") || nafa.contains("יריחו")) {
            return "יהודה ושומרון";
        }
        return "מרכז";
    }

    private void loadMockData() {
        cachedCityList.clear();
        cachedCityList.add(new City("ירושלים", "ירושלים"));
        cachedCityList.add(new City("תל אביב - יפו", "מרכז"));
        cachedCityList.add(new City("חיפה", "צפון"));
        cachedCityList.add(new City("באר שבע", "דרום"));
        cachedCityList.add(new City("ראשון לציון", "מרכז"));
        cachedCityList.add(new City("פתח תקווה", "מרכז"));
        cachedCityList.add(new City("נתניה", "מרכז"));
        cachedCityList.add(new City("אשדוד", "דרום"));
        cachedCityList.add(new City("אשקלון", "דרום"));
        cachedCityList.add(new City("אילת", "דרום"));
    }

    public City getCityByName(String cityName) {
        if (cityName == null || cityName.trim().isEmpty()) return null;
        String cleanInput = cityName.trim().replaceAll("\\s+", " ");
        // תמיכה גם אם השחקן כתב מקף עם רווחים או בלי רווחים (למשל תל אביב-יפו / תל אביב - יפו)
        String normalizedInput = cleanInput.replace(" - ", "-");

        for (City city : cachedCityList) {
            String dbName = city.getName();
            if (dbName.equalsIgnoreCase(cleanInput) || dbName.replace(" - ", "-").equalsIgnoreCase(normalizedInput)) {
                return city;
            }
        }
        return null;
    }
}