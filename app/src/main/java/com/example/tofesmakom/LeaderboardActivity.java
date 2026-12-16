package com.example.tofesmakom;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LeaderboardActivity extends AppCompatActivity {

    private RecyclerView rvLeaderboard;
    private LeaderboardAdapter adapter;
    private List<ScoreItem> scoreList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_leaderboard);

        rvLeaderboard = findViewById(R.id.rvLeaderboard);
        rvLeaderboard.setLayoutManager(new LinearLayoutManager(this));

        scoreList = new ArrayList<>();
        loadLocalScores();

        adapter = new LeaderboardAdapter(scoreList);
        rvLeaderboard.setAdapter(adapter);

        Button btnBackToMain = findViewById(R.id.btnBackToMain);
        btnBackToMain.setOnClickListener(v -> finish());
    }

    private void loadLocalScores() {
        scoreList.clear();

        // נתוני דמה ראשוניים לטבלה
        scoreList.add(new ScoreItem("נועה כהן", 500, "12/12/2026"));
        scoreList.add(new ScoreItem("עומר לוי", 400, "14/12/2026"));
        scoreList.add(new ScoreItem("מאיה אברהם", 300, "15/12/2026"));

        // טעינת שיאים שנשמרו ממשחקים במכשיר
        try {
            SharedPreferences prefs = getSharedPreferences("TofesMakomScores", Context.MODE_PRIVATE);
            String existingJson = prefs.getString("scores_list", "[]");
            JSONArray jsonArray = new JSONArray(existingJson);

            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject obj = jsonArray.getJSONObject(i);
                String name = obj.getString("playerName");
                int score = obj.getInt("score");
                String date = obj.getString("date");
                scoreList.add(new ScoreItem(name, score, date));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        // מיון מהגבוה לנמוך
        Collections.sort(scoreList, (a, b) -> Integer.compare(b.getScore(), a.getScore()));
    }
}