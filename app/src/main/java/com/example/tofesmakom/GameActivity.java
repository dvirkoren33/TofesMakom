package com.example.tofesmakom;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class GameActivity extends AppCompatActivity {

    private TextView tvWelcome;
    private TextView tvChallenge;
    private TextView tvCurrentScore;
    private EditText etCityGuess;
    private Button btnSubmitGuess;
    private Button btnFinishGame;

    private RecyclerView rvGuesses;
    private CityAdapter cityAdapter;
    private List<City> correctGuessesList;
    private CityRepository cityRepository;

    private String playerName;
    private int currentScore = 0;
    private int currentChallengeType = 0;
    private CountDownTimer gameTimer;
    private boolean isGameActive = true;
    private Random random;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game);

        tvWelcome = findViewById(R.id.tvWelcome);
        tvChallenge = findViewById(R.id.tvChallenge);
        tvCurrentScore = findViewById(R.id.tvCurrentScore);
        etCityGuess = findViewById(R.id.etCityGuess);
        btnSubmitGuess = findViewById(R.id.btnSubmitGuess);
        btnFinishGame = findViewById(R.id.btnFinishGame);
        rvGuesses = findViewById(R.id.rvGuesses);

        random = new Random();
        cityRepository = new CityRepository(this);
        correctGuessesList = new ArrayList<>();
        cityAdapter = new CityAdapter(correctGuessesList);

        rvGuesses.setLayoutManager(new LinearLayoutManager(this));
        rvGuesses.setAdapter(cityAdapter);

        Intent intent = getIntent();
        playerName = intent.getStringExtra("PLAYER_NAME");
        if (playerName == null || playerName.trim().isEmpty()) {
            playerName = "שחקן אנונימי";
        }

        currentChallengeType = random.nextInt(5);
        tvChallenge.setText("אתגר: " + getChallengeDescription());
        tvCurrentScore.setText("ניקוד נוכחי: 0");

        startTimer();

        btnSubmitGuess.setOnClickListener(v -> {
            if (isGameActive) {
                checkUserGuess();
            }
        });

        btnFinishGame.setOnClickListener(v -> finishGameAndSave());
    }

    private String getChallengeDescription() {
        switch (currentChallengeType) {
            case 0: return "יישובים המתחילים באות א'";
            case 1: return "יישובים באזור המרכז";
            case 2: return "יישובים המורכבים משתי מילים (עם רווח)";
            case 3: return "יישובים באזור הצפון";
            case 4: return "יישובים באזור הדרום";
            default: return "כל יישוב בישראל";
        }
    }

    private boolean matchesChallenge(City city) {
        switch (currentChallengeType) {
            case 0: return city.getName().startsWith("א");
            case 1: return city.getRegion().equals("מרכז");
            case 2: return city.getName().trim().contains(" ");
            case 3: return city.getRegion().equals("צפון");
            case 4: return city.getRegion().equals("דרום");
            default: return true;
        }
    }

    private void startTimer() {
        gameTimer = new CountDownTimer(60000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long seconds = millisUntilFinished / 1000;
                tvWelcome.setText("בהצלחה " + playerName + "! | זמן נותר: " + seconds + " שנ'");
            }

            @Override
            public void onFinish() {
                finishGameAndSave();
            }
        }.start();
    }

    private void finishGameAndSave() {
        if (!isGameActive) return;
        isGameActive = false;

        if (gameTimer != null) {
            gameTimer.cancel();
        }

        btnSubmitGuess.setEnabled(false);
        btnFinishGame.setEnabled(false);
        etCityGuess.setEnabled(false);
        tvWelcome.setText("המשחק הסתיים! ניקוד סופי: " + currentScore);

        if (currentScore > 0) {
            saveScoreLocally(playerName, currentScore);
            Toast.makeText(this, "השיא (" + currentScore + " נק') נשמר בטבלת השיאים!", Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, "המשחק הסתיים ללא ניקוד.", Toast.LENGTH_SHORT).show();
        }

        finish();
    }

    private void checkUserGuess() {
        String userGuess = etCityGuess.getText().toString().trim();

        if (userGuess.isEmpty()) {
            Toast.makeText(this, "אנא הקלד שם של יישוב", Toast.LENGTH_SHORT).show();
            return;
        }

        City city = cityRepository.getCityByName(userGuess);

        if (city == null) {
            Toast.makeText(this, "היישוב '" + userGuess + "' לא נמצא במאגר!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!matchesChallenge(city)) {
            Toast.makeText(this, "'" + city.getName() + "' קיים, אך לא מתאים לאתגר!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (isAlreadyGuessed(city.getName())) {
            Toast.makeText(this, "כבר ניחשת את " + city.getName() + "!", Toast.LENGTH_SHORT).show();
            return;
        }

        correctGuessesList.add(0, city);
        cityAdapter.notifyItemInserted(0);
        rvGuesses.scrollToPosition(0);

        // הגרלת ניקוד רנדומלי בין 50 ל-150 נקודות (בקפיצות של 10)
        int pointsEarned = (random.nextInt(11) + 5) * 10;
        currentScore += pointsEarned;
        tvCurrentScore.setText("ניקוד נוכחי: " + currentScore);

        Toast.makeText(this, "מעולה! +" + pointsEarned + " נקודות", Toast.LENGTH_SHORT).show();
        etCityGuess.setText("");
    }

    private void saveScoreLocally(String name, int score) {
        try {
            SharedPreferences prefs = getSharedPreferences("TofesMakomScores", Context.MODE_PRIVATE);
            String existingJson = prefs.getString("scores_list", "[]");
            JSONArray jsonArray = new JSONArray(existingJson);

            String currentDate = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date());
            JSONObject newScore = new JSONObject();
            newScore.put("playerName", name);
            newScore.put("score", score);
            newScore.put("date", currentDate);

            jsonArray.put(newScore);
            prefs.edit().putString("scores_list", jsonArray.toString()).apply();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private boolean isAlreadyGuessed(String cityName) {
        for (City c : correctGuessesList) {
            if (c.getName().equalsIgnoreCase(cityName)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (gameTimer != null) {
            gameTimer.cancel();
        }
    }
}