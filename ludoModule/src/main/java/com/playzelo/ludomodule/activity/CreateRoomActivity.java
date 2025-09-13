package com.playzelo.ludomodule.activity;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.playzelo.ludomodule.R;

import java.util.ArrayList;
import java.util.Random;

public class CreateRoomActivity extends AppCompatActivity {

    // UI Elements
    TextView txtTitle, txtEntry, txtHostName;
    EditText edtRoomCode;
    ImageView imgHost;
    ImageButton btnCopy, btnShare, btnWhatsapp, btnBack;

    // Room Data
    String roomCode;
    String hostName = "Bitmax Apps";
    ArrayList<String> players = new ArrayList<>(); // players list

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_room);

        // Bind UI
        txtTitle = findViewById(R.id.txtTitle);
        txtEntry = findViewById(R.id.txtEntry);
        txtHostName = findViewById(R.id.txtHostName);
        edtRoomCode = findViewById(R.id.edtRoomCode);
        imgHost = findViewById(R.id.imgHost);

        btnCopy = findViewById(R.id.btnCopy);
        btnShare = findViewById(R.id.btnShare);
        btnWhatsapp = findViewById(R.id.btnWhatsapp);
        btnBack = findViewById(R.id.btnBack);

        // Create Room by Host
        createRoom();

        // Copy Room Code
        btnCopy.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("Room Code", roomCode);
            if (clipboard != null) {
                clipboard.setPrimaryClip(clip);
                Toast.makeText(this, "Room Code Copied!", Toast.LENGTH_SHORT).show();
            }
        });

        // Share via normal share
        btnShare.setOnClickListener(v -> {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_TEXT, "Join my Ludo Room! Code: " + roomCode);
            startActivity(Intent.createChooser(shareIntent, "Share via"));
        });

        // Share via WhatsApp
        btnWhatsapp.setOnClickListener(v -> {
            try {
                String url = "https://api.whatsapp.com/send?text=Join my Ludo Room! Code: " + roomCode;
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                startActivity(i);
            } catch (Exception e) {
                Toast.makeText(this, "WhatsApp not installed", Toast.LENGTH_SHORT).show();
            }
        });

        // Back button
        btnBack.setOnClickListener(v -> finish());

        // Redirect to LudoWaitingActivity after delay
        new Handler().postDelayed(() -> {
            Intent intent = new Intent(CreateRoomActivity.this, LudoWaitingActivity.class);
            intent.putExtra("ROOM_CODE", roomCode);
            intent.putExtra("HOST_NAME", hostName);
            startActivity(intent);
            finish();
        }, 5000); // 5 seconds delay
    }

    // Function: Create Room
    private void createRoom() {
        roomCode = generateRoomCode();
        edtRoomCode.setText(roomCode);
        txtHostName.setText(hostName);

        // Host player add
        players.clear();
        players.add(hostName);
    }

    // Function: Join Room
    private void joinRoom(String playerName, String code) {
        if (!code.equals(roomCode)) {
            Toast.makeText(this, "Invalid Room Code!", Toast.LENGTH_SHORT).show();
            return;
        }
        if (players.size() >= 4) { // 1 host + 3 slots
            Toast.makeText(this, "Room is Full!", Toast.LENGTH_SHORT).show();
            return;
        }
        players.add(playerName);
    }

    // Generate 8 digit room code
    private String generateRoomCode() {
        Random random = new Random();
        int number = 10000000 + random.nextInt(90000000);
        return String.valueOf(number);
    }

    // Example: Call this function when user enters room code & name
    private void simulateJoin() {
        String code = edtRoomCode.getText().toString().trim();
        if (TextUtils.isEmpty(code)) {
            Toast.makeText(this, "Enter Room Code", Toast.LENGTH_SHORT).show();
            return;
        }
        joinRoom("Player" + (players.size()), code);
    }
}
