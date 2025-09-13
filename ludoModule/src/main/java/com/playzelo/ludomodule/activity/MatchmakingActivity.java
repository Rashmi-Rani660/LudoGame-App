package com.playzelo.ludomodule.activity;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.imageview.ShapeableImageView;
import com.playzelo.ludomodule.R;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MatchmakingActivity extends AppCompatActivity {

    private static final String TAG = "MatchmakingActivity";
    private static final int MAX_POLLING_ATTEMPTS = 15;
    private static final int POLLING_INTERVAL_MS = 2000;
    private static final int MATCHMAKING_TIMEOUT_MS = 45000;

    // Replace this with your backend BASE URL
    private static final String BASE_URL = "https://yourapi.com/api/ludo";

    private ShapeableImageView imgYou, imgOpponent;
    private TextView tvYouName, tvOpponentName, tvSearchingFooter, tvVS;

    private CountDownTimer timeoutTimer;
    private Handler pollingHandler = new Handler();
    private Runnable pollingRunnable;
    private int pollingCount = 0;

    private String userId, authToken, username;
    private String gameId = null;
    private String opponentId = null;
    private String opponentName = "Opponent";
    private boolean isGameReady = false;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_matchmaking);

        initializeUI();
        extractIntentData();
        startMatchmaking();
    }

    private void initializeUI() {
        imgYou = findViewById(R.id.imgYou);
        imgOpponent = findViewById(R.id.imgOpponent);
        tvYouName = findViewById(R.id.tvYouName);
        tvOpponentName = findViewById(R.id.tvOpponentName);
        tvSearchingFooter = findViewById(R.id.tvSearchingFooter);
        tvVS = findViewById(R.id.tvVS);

        tvYouName.setText("You");
        tvOpponentName.setText("Finding opponent...");
    }

    private void extractIntentData() {
        Intent intent = getIntent();
        if (intent != null) {
            userId = intent.getStringExtra("userId");
            username = intent.getStringExtra("username");
            authToken = intent.getStringExtra("auth_token");

            if (username != null) {
                tvYouName.setText(username);
            }
        }
        Log.d(TAG, "User Data - ID: " + userId + ", Username: " + username);
    }

    private void startMatchmaking() {
        startTimeoutTimer();
        findOrCreateGame();
    }

    private void findOrCreateGame() {
        checkExistingGames();
    }

    private void checkExistingGames() {
        executor.execute(() -> {
            try {
                JSONObject response = makeGetRequest(BASE_URL + "/games/active?userId=" + userId);
                if (response != null && response.has("games")) {
                    JSONArray games = response.getJSONArray("games");
                    if (games.length() > 0) {
                        JSONObject game = games.getJSONObject(0);
                        gameId = game.optString("_id", null);
                        String status = game.optString("status", "waiting");

                        if ("waiting".equals(status) || "created".equals(status)) {
                            startPollingForOpponent();
                            return;
                        } else if ("ready".equals(status) || "in_progress".equals(status)) {
                            checkGamePlayers();
                            return;
                        }
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "checkExistingGames error: " + e.getMessage());
            }
            createNewGame();
        });
    }

    private void createNewGame() {
        executor.execute(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("userId", userId);
                body.put("username", username);

                JSONObject response = makePostRequest(BASE_URL + "/games/create", body);
                if (response != null) {
                    gameId = response.optString("_id",
                            response.optString("gameId",
                                    response.optString("id", null)));
                    if (gameId != null) {
                        runOnUiThread(() -> tvOpponentName.setText("Waiting for opponent..."));
                        startPollingForOpponent();
                        return;
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "createNewGame error: " + e.getMessage());
            }
            useFallbackGameId();
        });
    }

    private void startPollingForOpponent() {
        stopPolling();
        pollingCount = 0;
        pollingRunnable = () -> {
            pollingCount++;
            if (pollingCount > MAX_POLLING_ATTEMPTS) {
                handlePollingTimeout();
                return;
            }
            checkGameStatus();
        };
        pollingHandler.postDelayed(pollingRunnable, 1000);
    }

    private void checkGameStatus() {
        executor.execute(() -> {
            try {
                JSONObject response = makeGetRequest(BASE_URL + "/games/status?gameId=" + gameId);
                if (response != null) {
                    String status = response.optString("status", "waiting");
                    if ("ready".equals(status) || "in_progress".equals(status)) {
                        isGameReady = true;
                        checkGamePlayers();
                    } else if ("waiting".equals(status) || "created".equals(status)) {
                        runOnUiThread(() -> tvOpponentName.setText(
                                "Waiting for opponent... " + pollingCount + "/" + MAX_POLLING_ATTEMPTS));
                        continuePolling();
                    } else {
                        createNewGame();
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "checkGameStatus error: " + e.getMessage());
                continuePolling();
            }
        });
    }

    private void checkGamePlayers() {
        executor.execute(() -> {
            try {
                JSONObject response = makeGetRequest(BASE_URL + "/games/players?gameId=" + gameId);
                if (response != null && response.has("players")) {
                    JSONArray players = response.getJSONArray("players");
                    List<String> opponentIds = new ArrayList<>();
                    List<String> opponentNames = new ArrayList<>();
                    for (int i = 0; i < players.length(); i++) {
                        JSONObject p = players.getJSONObject(i);
                        String pid = p.optString("userId", "");
                        String pname = p.optString("username", "Player " + (i + 1));
                        if (!pid.equals(userId)) {
                            opponentIds.add(pid);
                            opponentNames.add(pname);
                        }
                    }
                    if (!opponentIds.isEmpty()) {
                        opponentId = opponentIds.get(0);
                        opponentName = opponentNames.get(0);
                        runOnUiThread(() -> {
                            tvOpponentName.setText(opponentName);
                            new Handler().postDelayed(this::redirectToGameRoom, 1500);
                        });
                        return;
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "checkGamePlayers error: " + e.getMessage());
            }
            redirectToGameRoom();
        });
    }

    private void continuePolling() {
        if (pollingCount < MAX_POLLING_ATTEMPTS) {
            pollingHandler.postDelayed(pollingRunnable, POLLING_INTERVAL_MS);
        } else {
            handlePollingTimeout();
        }
    }

    private void handlePollingTimeout() {
        runOnUiThread(() -> {
            Toast.makeText(this, "Could not find opponent. Starting solo game.", Toast.LENGTH_SHORT).show();
            redirectToGameRoom();
        });
    }

    private void useFallbackGameId() {
        gameId = "demo_game_" + System.currentTimeMillis();
        runOnUiThread(() -> tvOpponentName.setText("Demo mode - Finding opponent..."));
        startPollingForOpponent();
    }

    private void redirectToGameRoom() {
        stopPolling();
        if (timeoutTimer != null) timeoutTimer.cancel();

        Intent intent = new Intent(this, GameRoomActivity.class);
        intent.putExtra("userId", userId);
        intent.putExtra("username", username);
        intent.putExtra("auth_token", authToken);
        intent.putExtra("opponent_userId", opponentId != null ? opponentId : "");
        intent.putExtra("opponent_name", opponentName);
        intent.putExtra("game_id", gameId != null ? gameId : "");
        intent.putExtra("is_game_ready", isGameReady);
        startActivity(intent);
        finish();
    }

    private void stopPolling() {
        if (pollingRunnable != null) pollingHandler.removeCallbacks(pollingRunnable);
    }

    private void startTimeoutTimer() {
        if (timeoutTimer != null) timeoutTimer.cancel();
        timeoutTimer = new CountDownTimer(MATCHMAKING_TIMEOUT_MS, 1000) {
            public void onTick(long millisUntilFinished) {}
            public void onFinish() {
                stopPolling();
                runOnUiThread(() -> {
                    Toast.makeText(MatchmakingActivity.this, "Matchmaking timeout. Starting game.", Toast.LENGTH_SHORT).show();
                    redirectToGameRoom();
                });
            }
        };
        timeoutTimer.start();
    }

    // ----------- HTTP Helper Methods -----------
    private JSONObject makeGetRequest(String urlStr) {
        try {
            URL url = new URL(urlStr);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Authorization", "Bearer " + authToken);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);

            int code = conn.getResponseCode();
            if (code == 200) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();
                return new JSONObject(sb.toString());
            }
        } catch (Exception e) {
            Log.e(TAG, "makeGetRequest error: " + e.getMessage());
        }
        return null;
    }

    private JSONObject makePostRequest(String urlStr, JSONObject body) {
        try {
            URL url = new URL(urlStr);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Authorization", "Bearer " + authToken);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);

            OutputStream os = conn.getOutputStream();
            os.write(body.toString().getBytes());
            os.flush();
            os.close();

            int code = conn.getResponseCode();
            if (code == 200 || code == 201) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();
                return new JSONObject(sb.toString());
            }
        } catch (Exception e) {
            Log.e(TAG, "makePostRequest error: " + e.getMessage());
        }
        return null;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopPolling();
        if (timeoutTimer != null) timeoutTimer.cancel();
        executor.shutdown();
    }
}
