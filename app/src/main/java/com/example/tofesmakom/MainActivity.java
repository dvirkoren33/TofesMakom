package com.example.tofesmakom;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private EditText etPlayerName;
    private Button btnStartGame;
    private Button btnLeaderboard; // 1. הגדרת משתנה לכפתור טבלת השיאים

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        CityRepository repo = new CityRepository(this);
        repo.fetchCitiesFromGovApi((count, fromNetwork) -> {
            if (fromNetwork) {
                Toast.makeText(this, "נטענו " + count + " יישובים ממאגר המדינה!", Toast.LENGTH_SHORT).show();
            }
        });
        Button btnInstructions = findViewById(R.id.btnInstructions);
        btnInstructions.setOnClickListener(v -> showInstructionsDialog());
        etPlayerName = findViewById(R.id.etPlayerName);
        btnStartGame = findViewById(R.id.btnStartGame);
        btnLeaderboard = findViewById(R.id.btnLeaderboard); // 2. חיבור הרכיב מה-XML

        // כפתור התחלת משחק
        btnStartGame.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String playerName = etPlayerName.getText().toString().trim();
                if (playerName.isEmpty()) {
                    Toast.makeText(MainActivity.this, "אנא הכנס שם כדי להתחיל", Toast.LENGTH_SHORT).show();
                } else {
                    Intent intent = new Intent(MainActivity.this, GameActivity.class);
                    intent.putExtra("PLAYER_NAME", playerName);
                    startActivity(intent);
                }
            }
        });

        // 3. מאזין ללחיצה על כפתור טבלת השיאים
        btnLeaderboard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(MainActivity.this, LeaderboardActivity.class);
                startActivity(intent);
            }
        });
    }
    private void showInstructionsDialog() {
        String instructionsText =
                "🎯 מטרת המשחק:\n" +
                        "להקליד כמה שיותר שמות של יישובים אמיתיים בישראל (ערים, מושבים וקיבוצים ממאגר המדינה) העונים לאתגר המוצג, לפני שהשעון מגיע ל-0.\n\n" +
                        "🧩 סוגי האתגרים:\n" +
                        "• אות פותחת: יישובים המתחילים באות המבוקשת (למשל א').\n" +
                        "• אזור גאוגרפי: יישובים בצפון, במרכז או בדרום הארץ.\n" +
                        "• מבנה השם: יישובים המורכבים משתי מילים או יותר.\n\n" +
                        "⭐ שיטת הניקוד:\n" +
                        "כל תשובה נכונה מזכה בבונוס רנדומלי של 50 עד 150 נקודות! לא ניתן להזין את אותו יישוב פעמיים באותו סיבוב.";

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("איך משחקים בתופס מקום?")
                .setMessage(instructionsText)
                .setPositiveButton("הבנתי, בוא נשחק!", null)
                .show();
    }
}