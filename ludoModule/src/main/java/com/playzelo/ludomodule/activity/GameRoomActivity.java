package com.playzelo.ludomodule.activity;

import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.playzelo.ludomodule.R;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class GameRoomActivity extends AppCompatActivity {

    private static final String LOG_TAG = "LudoGame";
    private static final int TOKEN_COUNT = 4;

    public enum PlayerColor {
        YELLOW(0), GREEN(1), RED(2), BLUE(3);
        private final int index;
        PlayerColor(int index) { this.index = index; }
        public int getIndex() { return index; }
    }

    private MediaPlayer diceSound;
    private String gameId = "";
    private ImageView[] diceViews = new ImageView[4];
    private Player[] players = new Player[4];
    private PlayerColor currentTurn = null;

    private static final int[] DICE_DRAWABLES = {
            R.drawable.dice_1, R.drawable.dice_2, R.drawable.dice_3,
            R.drawable.dice_4, R.drawable.dice_5, R.drawable.dice_6
    };

    private final OkHttpClient httpClient = new OkHttpClient();

    static class Token {
        ImageView view;
        int position = -1;
        Token(ImageView view) { this.view = view; }
    }

    static class Player {
        Token[] tokens = new Token[TOKEN_COUNT];
        int[] path;
        PlayerColor color;
        Player(PlayerColor color, int[] path) {
            this.color = color;
            this.path = path;
        }
        void setTokensEnabled(boolean enabled) {
            for (Token token : tokens) {
                if (token != null && token.view != null) {
                    token.view.setEnabled(enabled);
                }
            }
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent intent = getIntent();
        if (intent != null) {
            String userId = intent.getStringExtra("user_id");
            String authToken = intent.getStringExtra("auth_token");

            if (userId != null && authToken != null) {
                Log.d("ludoModule", "Received User ID: " + userId);
                Log.d("ludoModule", "Received Auth Token: " + authToken);
                Toast.makeText(this, "ludo started for user: " + userId, Toast.LENGTH_LONG).show();
            } else {
                Log.e("ludoModule", "User data is missing from the parent app intent.");
                Toast.makeText(this, "Error: User data missing!", Toast.LENGTH_SHORT).show();
            }
        }

        setContentView(R.layout.activity_ludo_game_room);

        diceSound = MediaPlayer.create(this, R.raw.dice_roll);
        initializeDice();
        initializePlayers();
        createGameOnServer();
    }

    private void initializeDice() {
        diceViews[PlayerColor.YELLOW.getIndex()] = findViewById(R.id.leftDice);
        diceViews[PlayerColor.GREEN.getIndex()] = findViewById(R.id.topDiceLeft);
        diceViews[PlayerColor.RED.getIndex()] = findViewById(R.id.topDiceRight);
        diceViews[PlayerColor.BLUE.getIndex()] = findViewById(R.id.rightDice);

        for (PlayerColor color : PlayerColor.values()) {
            final PlayerColor playerColor = color;
            diceViews[color.getIndex()].setOnClickListener(v -> {
                if (currentTurn == playerColor) {
                    rollDiceOnServer(playerColor);
                }
            });
        }
    }

    private void initializePlayers() {
        int[][] paths = { getYellowPath(), getGreenPath(), getRedPath(), getBluePath() };
        int[][] tokenIds = {
                {R.id.yellow_token_1, R.id.yellow_token_2, R.id.yellow_token_3, R.id.yellow_token_4},
                {R.id.green_token_1, R.id.green_token_2, R.id.green_token_3, R.id.green_token_4},
                {R.id.red_token_1, R.id.red_token_2, R.id.red_token_3, R.id.red_token_4},
                {R.id.blue_token_1, R.id.blue_token_2, R.id.blue_token_3, R.id.blue_token_4}
        };
        for (PlayerColor color : PlayerColor.values()) {
            int index = color.getIndex();
            players[index] = new Player(color, paths[index]);
            for (int i = 0; i < TOKEN_COUNT; i++) {
                players[index].tokens[i] = new Token(findViewById(tokenIds[index][i]));
                final Player player = players[index];
                final int tokenIndex = i;
                players[index].tokens[i].view.setOnClickListener(v -> {
                    if (player.tokens[tokenIndex].view.isEnabled()) {
                        sendMoveToBackend(player.color, tokenIndex);
                    }
                });
                players[index].tokens[i].view.setEnabled(false);
            }
        }
    }

    // ------------------ BACKEND API ---------------------

    // Create Game
    private void createGameOnServer() {
        String url = "https://gamer-lk3e.onrender.com/api/game/create";
        RequestBody body = RequestBody.create("{}", MediaType.parse("application/json; charset=utf-8"));
        Request request = new Request.Builder().url(url).post(body).build();
        httpClient.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) { Log.e(LOG_TAG, "Create game failed: " + e.getMessage()); }
            @Override public void onResponse(Call call, Response response) throws IOException {
                String resp = response.body().string();
                try {
                    JSONObject json = new JSONObject(resp);
                    gameId = json.optString("gameId", "");
                } catch (Exception e) { Log.e(LOG_TAG, "Parse error: " + e.getMessage()); }
            }
        });
    }

    // Roll Dice
    private void rollDiceOnServer(PlayerColor playerColor) {
        playDiceSound();
        String url = "https://gamer-lk3e.onrender.com/api/game/roll-dice";
        String jsonBody = "{ \"player\": \"" + playerColor.name() + "\", \"gameId\": \"" + gameId + "\" }";
        RequestBody body = RequestBody.create(jsonBody, MediaType.parse("application/json; charset=utf-8"));
        Request request = new Request.Builder().url(url).post(body).build();
        httpClient.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) { Log.e(LOG_TAG, "Roll dice failed: " + e.getMessage()); }
            @Override public void onResponse(Call call, Response response) throws IOException {
                String resp = response.body().string();
                try {
                    JSONObject json = new JSONObject(resp);
                    runOnUiThread(() -> handleBackendState(json));
                } catch (Exception e) { Log.e(LOG_TAG, "Dice parse error: " + e.getMessage()); }
            }
        });
    }

    // Tell backend which token was chosen
    private void sendMoveToBackend(PlayerColor color, int tokenIdx) {
        String url = "https://gamer-lk3e.onrender.com/api/game/move";
        String jsonBody = "{ \"player\": \"" + color.name() + "\", \"gameId\": \"" + gameId + "\", \"token\": " + tokenIdx + " }";
        RequestBody body = RequestBody.create(jsonBody, MediaType.parse("application/json; charset=utf-8"));
        Request request = new Request.Builder().url(url).post(body).build();
        httpClient.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) { Log.e(LOG_TAG, "Move failed: " + e.getMessage()); }
            @Override public void onResponse(Call call, Response response) throws IOException {
                String resp = response.body().string();
                try {
                    JSONObject json = new JSONObject(resp);
                    runOnUiThread(() -> handleBackendState(json));
                } catch (Exception e) { Log.e(LOG_TAG, "Move parse error: " + e.getMessage()); }
            }
        });
    }

    // ------------------ NEW API INTEGRATION ---------------------

    // Force Dice (Admin / Debug)
    private void forceDiceOnServer(PlayerColor color, int diceValue) {
        String url = "https://gamer-lk3e.onrender.com/api/admin/force-dice";
        String jsonBody = "{ \"player\": \"" + color.name() + "\", \"gameId\": \"" + gameId + "\", \"dice\": " + diceValue + " }";
        RequestBody body = RequestBody.create(jsonBody, MediaType.parse("application/json; charset=utf-8"));
        Request request = new Request.Builder().url(url).post(body).build();
        httpClient.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                Log.e(LOG_TAG, "Force dice failed: " + e.getMessage());
            }
            @Override public void onResponse(Call call, Response response) throws IOException {
                String resp = response.body().string();
                try {
                    JSONObject json = new JSONObject(resp);
                    runOnUiThread(() -> handleBackendState(json));
                } catch (Exception e) { Log.e(LOG_TAG, "Force dice parse error: " + e.getMessage()); }
            }
        });
    }

    // Set Winner (Admin)
    private void setWinnerOnServer(PlayerColor winner) {
        String url = "https://gamer-lk3e.onrender.com/api/admin/set-winner";
        String jsonBody = "{ \"player\": \"" + winner.name() + "\", \"gameId\": \"" + gameId + "\" }";
        RequestBody body = RequestBody.create(jsonBody, MediaType.parse("application/json; charset=utf-8"));
        Request request = new Request.Builder().url(url).post(body).build();
        httpClient.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(Call call, IOException e) {
                Log.e(LOG_TAG, "Set winner failed: " + e.getMessage());
            }
            @Override public void onResponse(Call call, Response response) throws IOException {
                String resp = response.body().string();
                Log.d(LOG_TAG, "Winner response: " + resp);
                runOnUiThread(() -> Toast.makeText(GameRoomActivity.this, "Winner set: " + winner.name(), Toast.LENGTH_LONG).show());
            }
        });
    }

    // ------------------ BACKEND STATE HANDLER ---------------------

    private void handleBackendState(JSONObject json) {
        try {
            int diceVal = json.optInt("dice", 1);
            String turnPlayer = json.optString("turn");
            currentTurn = PlayerColor.valueOf(turnPlayer);

            // update dice UI
            ImageView diceView = diceViews[currentTurn.getIndex()];
            diceView.setImageResource(DICE_DRAWABLES[diceVal - 1]);

            // disable all dice, enable only current turn
            for (PlayerColor pc : PlayerColor.values()) {
                diceViews[pc.getIndex()].setEnabled(pc == currentTurn);
            }

            // disable all tokens
            for (Player p : players) p.setTokensEnabled(false);

            // auto move
            if (json.has("autoMoveToken")) {
                int tokenIdx = json.getInt("autoMoveToken");
                moveTokenUI(currentTurn, tokenIdx, json.getJSONObject("newPositions"));
                return;
            }

            // enable movable tokens
            if (json.has("movableTokens")) {
                JSONArray arr = json.getJSONArray("movableTokens");
                for (int i = 0; i < arr.length(); i++) {
                    int tokenIdx = arr.getInt(i);
                    players[currentTurn.getIndex()].tokens[tokenIdx].view.setEnabled(true);
                }
            }

            // check winner
            if (json.has("winner")) {
                String winner = json.getString("winner");
                Toast.makeText(this, "Winner: " + winner, Toast.LENGTH_LONG).show();
            }

        } catch (Exception e) {
            Log.e(LOG_TAG, "handleBackendState error: " + e.getMessage());
        }
    }

    private void moveTokenUI(PlayerColor color, int tokenIdx, JSONObject newPositions) {
        try {
            String key = color.name() + "_" + tokenIdx;
            int newPos = newPositions.optInt(key, -1);
            if (newPos >= 0) {
                Token token = players[color.getIndex()].tokens[tokenIdx];
                token.position = newPos;
                int cellId = players[color.getIndex()].path[newPos];
                token.view.setX(findViewById(cellId).getX());
                token.view.setY(findViewById(cellId).getY());
            }
        } catch (Exception e) {
            Log.e(LOG_TAG, "moveTokenUI error: " + e.getMessage());
        }
    }

    private void playDiceSound() {
        if (diceSound != null) diceSound.start();
    }


// Path definitions - extracted to separate methods for clarity
    private int[] getYellowPath() {
        return new int[]{
                R.id.path_bottom_13, R.id.path_bottom_10, R.id.path_bottom_7, R.id.path_bottom_4, R.id.path_bottom_1,
                R.id.path_left_18, R.id.path_left_17, R.id.path_left_16, R.id.path_left_15, R.id.path_left_14, R.id.path_left_13,
                R.id.path_left_7, R.id.path_left_1, R.id.path_left_2, R.id.path_left_3, R.id.path_left_4, R.id.path_left_5, R.id.path_left_6,
                R.id.path_top_16, R.id.path_top_13, R.id.path_top_10, R.id.path_top_7, R.id.path_top_4, R.id.path_top_1, R.id.path_top_2,
                R.id.path_top_3, R.id.path_top_6, R.id.path_top_9, R.id.path_top_12, R.id.path_top_15, R.id.path_top_18,
                R.id.path_right_1, R.id.path_right_2, R.id.path_right_3, R.id.path_right_4, R.id.path_right_5, R.id.path_right_6,
                R.id.path_right_12, R.id.path_right_18, R.id.path_right_17, R.id.path_right_16, R.id.path_right_15, R.id.path_right_14,
                R.id.path_right_13, R.id.path_bottom_3, R.id.path_bottom_6, R.id.path_bottom_9, R.id.path_bottom_12, R.id.path_bottom_15,
                R.id.path_bottom_18, R.id.path_bottom_17, R.id.path_bottom_14, R.id.path_bottom_11, R.id.path_bottom_8, R.id.path_bottom_5,
                R.id.path_bottom_2,R.id.center
        };
    }

    private int[] getGreenPath() {
        return new int[]{
                R.id.path_left_2, R.id.path_left_3, R.id.path_left_4, R.id.path_left_5, R.id.path_left_6,
                R.id.path_top_16, R.id.path_top_13, R.id.path_top_10, R.id.path_top_7, R.id.path_top_4, R.id.path_top_1,
                R.id.path_top_2, R.id.path_top_3, R.id.path_top_6, R.id.path_top_9, R.id.path_top_12, R.id.path_top_15,
                R.id.path_top_18, R.id.path_right_1, R.id.path_right_2, R.id.path_right_3,
                R.id.path_right_4, R.id.path_right_5, R.id.path_right_6, R.id.path_right_12, R.id.path_right_18,
                R.id.path_right_17, R.id.path_right_16, R.id.path_right_15, R.id.path_right_14, R.id.path_right_13,
                R.id.path_bottom_3, R.id.path_bottom_6, R.id.path_bottom_9, R.id.path_bottom_12,
                R.id.path_bottom_15, R.id.path_bottom_18, R.id.path_bottom_17, R.id.path_bottom_16,
                R.id.path_bottom_13, R.id.path_bottom_10, R.id.path_bottom_7, R.id.path_bottom_4, R.id.path_bottom_1,
                R.id.path_left_18, R.id.path_left_17, R.id.path_left_16, R.id.path_left_15,
                R.id.path_left_14, R.id.path_left_13, R.id.path_left_7, R.id.path_left_8, R.id.path_left_9,
                R.id.path_left_10, R.id.path_left_11, R.id.path_left_12,R.id.center
        };
    }

    private int[] getRedPath() {
        return new int[]{
                R.id.path_top_6, R.id.path_top_9, R.id.path_top_12, R.id.path_top_15, R.id.path_top_18,
                R.id.path_right_1, R.id.path_right_2, R.id.path_right_3, R.id.path_right_4, R.id.path_right_5,
                R.id.path_right_6, R.id.path_right_12, R.id.path_right_18, R.id.path_right_17, R.id.path_right_16,
                R.id.path_right_15, R.id.path_right_14, R.id.path_right_13, R.id.path_bottom_3, R.id.path_bottom_6,
                R.id.path_bottom_9, R.id.path_bottom_12, R.id.path_bottom_15, R.id.path_bottom_18, R.id.path_bottom_17,
                R.id.path_bottom_16, R.id.path_bottom_13, R.id.path_bottom_10, R.id.path_bottom_7,
                R.id.path_bottom_4, R.id.path_bottom_1, R.id.path_left_18, R.id.path_left_17,
                R.id.path_left_16, R.id.path_left_15, R.id.path_left_14, R.id.path_left_13, R.id.path_left_7,
                R.id.path_left_1, R.id.path_left_2, R.id.path_left_3, R.id.path_left_4, R.id.path_left_5,
                R.id.path_left_6, R.id.path_top_16, R.id.path_top_13, R.id.path_top_10, R.id.path_top_7,
                R.id.path_top_4, R.id.path_top_1, R.id.path_top_2, R.id.path_top_5, R.id.path_top_8, R.id.path_top_11,
                R.id.path_top_14, R.id.path_top_17,R.id.center
        };
    }

    private int[] getBluePath() {
        return new int[]{
                R.id.path_right_17, R.id.path_right_16, R.id.path_right_15, R.id.path_right_14, R.id.path_right_13,
                R.id.path_bottom_3, R.id.path_bottom_6, R.id.path_bottom_9, R.id.path_bottom_12, R.id.path_bottom_15,
                R.id.path_bottom_18, R.id.path_bottom_17, R.id.path_bottom_16, R.id.path_bottom_13, R.id.path_bottom_10,
                R.id.path_bottom_7, R.id.path_bottom_4, R.id.path_bottom_1, R.id.path_left_18, R.id.path_left_17,
                R.id.path_left_16, R.id.path_left_15, R.id.path_left_14, R.id.path_left_13, R.id.path_left_7,
                R.id.path_left_1, R.id.path_left_2, R.id.path_left_3, R.id.path_left_4,
                R.id.path_left_5, R.id.path_left_6, R.id.path_top_16, R.id.path_top_13, R.id.path_top_10,
                R.id.path_top_7, R.id.path_top_4, R.id.path_top_1, R.id.path_top_2, R.id.path_top_3,
                R.id.path_top_6, R.id.path_top_9, R.id.path_top_12, R.id.path_top_15, R.id.path_top_18,
                R.id.path_right_1, R.id.path_right_2, R.id.path_right_3, R.id.path_right_4,
                R.id.path_right_5, R.id.path_right_6, R.id.path_right_12, R.id.path_right_11,
                R.id.path_right_10, R.id.path_right_9, R.id.path_right_8, R.id.path_right_7,R.id.center
        };
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (diceSound != null) {
            diceSound.release();
            diceSound = null;
        }
    }
}