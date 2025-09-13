package com.playzelo.ludomodule.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.airbnb.lottie.LottieAnimationView;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.playzelo.ludomodule.R;
import com.playzelo.ludomodule.activity.MatchmakingActivity;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class GameStartBottomSheet extends BottomSheetDialogFragment {

    private TextView tvTimer;
    private CountDownTimer countDownTimer;

    // ✅ New fields to receive data
    private String entryFee;
    private String userId;
    private String authToken;

    // ✅ newInstance to receive data from ConfirmPaymentBottomSheet
    public static GameStartBottomSheet newInstance(String entryFee, String userId, String authToken) {
        GameStartBottomSheet fragment = new GameStartBottomSheet();
        Bundle args = new Bundle();
        args.putString("entry_fee", entryFee);
        args.putString("user_id", userId);
        args.putString("auth_token", authToken);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_game_start_bottom_sheet, container, false);

        tvTimer = view.findViewById(R.id.tvTimer);
        LottieAnimationView lottieHourglass = view.findViewById(R.id.lottieHourglass);

        // ✅ Retrieve passed arguments
        if (getArguments() != null) {
            entryFee = getArguments().getString("entry_fee", "₹3");
            userId = getArguments().getString("user_id", "");
            authToken = getArguments().getString("auth_token", "");
        }

        // Start hourglass animation
        lottieHourglass.playAnimation();

        // Start 10 sec timer (demo, you can adjust to 30 sec)
        startTimer(10000);

        return view;
    }

    private void startTimer(long durationMillis) {
        countDownTimer = new CountDownTimer(durationMillis, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long sec = millisUntilFinished / 1000;
                long min = sec / 60;
                sec = sec % 60;
                String time = String.format("%02dm:%02ds", min, sec);
                tvTimer.setText(time);
            }

            @Override
            public void onFinish() {
                tvTimer.setText("00m:00s");

                // Close BottomSheet
                dismiss();

                // ✅ Open MatchmakingActivity and pass data via Intent
                if (getActivity() != null) {
                    Intent intent = new Intent(getActivity(), MatchmakingActivity.class);
                    intent.putExtra("entry_fee", entryFee);
                    intent.putExtra("user_id", userId);
                    intent.putExtra("auth_token", authToken);

                    startActivity(intent);
                    getActivity().finish(); // optional
                }
            }
        }.start();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countDownTimer = null;
        }
    }
}
