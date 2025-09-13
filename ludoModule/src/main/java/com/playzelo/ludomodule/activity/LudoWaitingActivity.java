package com.playzelo.ludomodule.activity;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.playzelo.ludomodule.R;

public class LudoWaitingActivity extends AppCompatActivity {

    private ImageView imgPlayer1, imgPlayer2, imgPlayer3;
    private TextView txtHostName;
    private Handler handler = new Handler();

    private int joinedPlayers = 0; // simulate players joining

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ludo_waiting);

        txtHostName = findViewById(R.id.txtHostName);
        imgPlayer1 = findViewById(R.id.imgPlayer1);
        imgPlayer2 = findViewById(R.id.imgPlayer2);
        imgPlayer3 = findViewById(R.id.imgPlayer3);

        // Host name set
        txtHostName.setText("Bitmax Apps");

        // Simulate players joining (for now)
        simulatePlayersJoining();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

    private void simulatePlayersJoining() {
        handler.postDelayed(() -> {
            joinedPlayers++;
            if (joinedPlayers == 1) {
                imgPlayer1.setImageResource(R.drawable.ic_add_player);
            } else if (joinedPlayers == 2) {
                imgPlayer2.setImageResource(R.drawable.ic_add_player);
            } else if (joinedPlayers == 3) {
                imgPlayer3.setImageResource(R.drawable.ic_add_player);
                // All joined → go to Game Room
                startActivity(new Intent(this, GameRoomActivity.class));
                finish();
            }
            simulatePlayersJoining();
        }, 3000); // every 3 sec new player joins
    }
}
