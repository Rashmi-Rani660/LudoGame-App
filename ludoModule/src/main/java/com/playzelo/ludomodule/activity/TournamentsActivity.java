package com.playzelo.ludomodule.activity;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.playzelo.ludomodule.ConfirmPaymentBottomSheet;
import com.playzelo.ludomodule.R;

import java.util.ArrayList;

public class TournamentsActivity extends AppCompatActivity {

    private TextView tabAll;
    private LinearLayout layoutRecommendedTournaments, layoutOtherTournaments;
    private Spinner playerSpinner, spinnerFriends;
    private ImageView btnBack;

    private boolean isSpinnerInitialized = false;


    private String userId, authToken;
    private int selectedPlayers = 2; // ✅ default 2 players

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ludo_tournaments);

        // ✅ Get intent extras
        Intent intent = getIntent();
        if (intent != null) {
            userId = intent.getStringExtra("user_id");
            authToken = intent.getStringExtra("auth_token");
            if (userId != null && authToken != null) {
                Log.d("TournamentsActivity", "Received userId: " + userId + ", authToken: " + authToken);
            }
        }

        // ✅ Init Views
        tabAll = findViewById(R.id.tabAll);
        spinnerFriends = findViewById(R.id.spinnerFriends);
        layoutRecommendedTournaments = findViewById(R.id.layoutRecommendedTournaments);
        layoutOtherTournaments = findViewById(R.id.layoutOtherTournaments);
        playerSpinner = findViewById(R.id.spinnerPlayers);
        btnBack = findViewById(R.id.btnBack);

        // ✅ Tabs
        tabAll.setOnClickListener(v -> showToast("All selected"));

        // ✅ Back Button
        btnBack.setOnClickListener(v -> onBackPressed());

        // ✅ Friends Spinner (Play with Friends options)
        ArrayAdapter<CharSequence> friendsAdapter = ArrayAdapter.createFromResource(
                this,
                R.array.friends_options,
                android.R.layout.simple_spinner_item
        );
        friendsAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFriends.setAdapter(friendsAdapter);

        spinnerFriends.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selected = parent.getItemAtPosition(position).toString();

                if (selected.equals("Play with Friends")) {
                    // Do nothing
                    return;
                }

                if (selected.equals("Create")) {
                    startActivity(new Intent(TournamentsActivity.this, CreateRoomActivity.class));
                } else if (selected.equals("Join")) {
                    showJoinRoomDialog();
                }

                // Reset spinner back to default after action, so next tap works again
                spinnerFriends.setSelection(0);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });



        // ✅ Setup Players Spinner
        String[] playerOptions = {"2 Players", "4 Players"};
        ArrayAdapter<String> playersAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, playerOptions
        );
        playersAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        playerSpinner.setAdapter(playersAdapter);

        // ✅ Default = 2 players
        playerSpinner.setSelection(0);

        playerSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedPlayers = (position == 0) ? 2 : 4;

                // Show toast
                Toast.makeText(TournamentsActivity.this,
                        selectedPlayers + " Players selected", Toast.LENGTH_SHORT).show();

                // Refresh tournament lists
                loadRecommendedTournaments();
                loadOtherTournaments();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Default remains 2 players
            }
        });

        // ✅ Initial load
        loadRecommendedTournaments();
        loadOtherTournaments();
    }

    // ✅ Recommended tournaments
    private void loadRecommendedTournaments() {
        ArrayList<Tournament> recommended = new ArrayList<>();
        if (selectedPlayers == 2) {
            recommended.add(new Tournament("₹5", "₹3", 240000));
            recommended.add(new Tournament("₹10", "₹5", 240000));
            recommended.add(new Tournament("₹20", "₹10", 240000));
        } else {
            recommended.add(new Tournament("₹50", "₹25", 240000));
            recommended.add(new Tournament("₹100", "₹50", 240000));
            recommended.add(new Tournament("₹200", "₹100", 240000));
        }

        layoutRecommendedTournaments.removeAllViews();

        TextView title = new TextView(this);
        title.setText("Recommended Tournaments (" + selectedPlayers + " Players)");
        title.setTextSize(16);
        title.setTypeface(null, Typeface.BOLD);
        title.setPadding(16, 16, 16, 8);
        layoutRecommendedTournaments.addView(title);

        for (Tournament t : recommended) {
            View view = getLayoutInflater().inflate(R.layout.item_tournament_card, null);

            TextView tvPrize = view.findViewById(R.id.tvPrizePool);
            TextView tvEntry = view.findViewById(R.id.tvEntryFee);
            TextView tvTimer = view.findViewById(R.id.tvCountdown);

            tvPrize.setText(t.getPrizePool());
            tvEntry.setText(t.getEntryFee());

            startCountdown(tvTimer, t.getCountdownTime());

            // ✅ Bottom sheet open
            tvEntry.setOnClickListener(v -> {
                ConfirmPaymentBottomSheet bottomSheet =
                        ConfirmPaymentBottomSheet.newInstance(t.getEntryFee(), userId, authToken);
                bottomSheet.show(getSupportFragmentManager(), bottomSheet.getTag());
            });

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(0, 0, 0, dpToPx(12));
            view.setLayoutParams(params);

            layoutRecommendedTournaments.addView(view);
        }
    }

    // ✅ Other tournaments
    private void loadOtherTournaments() {
        ArrayList<Tournament> others = new ArrayList<>();
        if (selectedPlayers == 2) {
            others.add(new Tournament("₹100", "₹50", 240000));
            others.add(new Tournament("₹75", "₹30", 240000));
            others.add(new Tournament("₹60", "₹20", 240000));
        } else {
            others.add(new Tournament("₹500", "₹250", 240000));
            others.add(new Tournament("₹750", "₹300", 240000));
            others.add(new Tournament("₹1000", "₹500", 240000));
        }

        layoutOtherTournaments.removeAllViews();

        TextView title = new TextView(this);
        title.setText("Other Tournaments (" + selectedPlayers + " Players)");
        title.setTextSize(16);
        title.setTypeface(null, Typeface.BOLD);
        title.setPadding(16, 16, 16, 8);
        layoutOtherTournaments.addView(title);

        for (Tournament t : others) {
            View view = getLayoutInflater().inflate(R.layout.item_other_tournament, null);

            TextView tvPrize = view.findViewById(R.id.tvPrizePool);
            TextView tvEntry = view.findViewById(R.id.tvEntryFee);
            TextView tvTimer = view.findViewById(R.id.tvCountdown);

            tvPrize.setText(t.getPrizePool());
            tvEntry.setText(t.getEntryFee());

            startCountdown(tvTimer, t.getCountdownTime());

            tvEntry.setOnClickListener(v -> {
                ConfirmPaymentBottomSheet bottomSheet =
                        ConfirmPaymentBottomSheet.newInstance(t.getEntryFee(), userId, authToken);
                bottomSheet.show(getSupportFragmentManager(), bottomSheet.getTag());
            });

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(0, 0, 0, dpToPx(12));
            view.setLayoutParams(params);

            layoutOtherTournaments.addView(view);
        }
    }

    // ✅ Countdown
    private void startCountdown(TextView timerView, long time) {
        new CountDownTimer(time, 1000) {
            public void onTick(long millisUntilFinished) {
                long minutes = (millisUntilFinished / 1000) / 60;
                long seconds = (millisUntilFinished / 1000) % 60;
                timerView.setText(String.format("%02dm %02ds", minutes, seconds));
            }

            public void onFinish() {
                timerView.setText("00m 00s");
            }
        }.start();
    }

    private void showToast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }

    // ✅ Tournament Model
    public static class Tournament {
        private final String prizePool;
        private final String entryFee;
        private final long countdownTime;

        public Tournament(String prizePool, String entryFee, long countdownTime) {
            this.prizePool = prizePool;
            this.entryFee = entryFee;
            this.countdownTime = countdownTime;
        }

        public String getPrizePool() {
            return prizePool;
        }

        public String getEntryFee() {
            return entryFee;
        }

        public long getCountdownTime() {
            return countdownTime;
        }
    }

    // ✅ Wallet Fragment
    public static class WalletFragment extends Fragment {
        @Nullable
        @Override
        public View onCreateView(android.view.LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
            return inflater.inflate(R.layout.fragment_wallet, container, false);
        }
    }

    // ✅ Add Money Fragment
    public static class AddMoneyFragment extends Fragment {
        @Nullable
        @Override
        public View onCreateView(android.view.LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
            return inflater.inflate(R.layout.fragment_add_money, container, false);
        }
    }

    // ✅ Join Room Dialog
    private void showJoinRoomDialog() {
        Dialog dialog = new Dialog(this);
        dialog.setContentView(R.layout.dialog_join_room);
        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(android.graphics.Color.TRANSPARENT));
        dialog.setCancelable(true);

        EditText edtRoomCode = dialog.findViewById(R.id.edtRoomCode);
        Button btnJoinRoom = dialog.findViewById(R.id.btnJoinRoom);

        btnJoinRoom.setOnClickListener(v -> {
            String code = edtRoomCode.getText().toString().trim();
            if (code.isEmpty()) {
                edtRoomCode.setError("Enter a valid code");
            } else {
                Toast.makeText(this, "Joining Room: " + code, Toast.LENGTH_SHORT).show();

                // Open LudoWaitingActivity
                Intent intent = new Intent(TournamentsActivity.this, LudoWaitingActivity.class);
                intent.putExtra("ROOM_CODE", code); // pass room code
                startActivity(intent);

                dialog.dismiss();
            }
        });

        dialog.show();


    }
}