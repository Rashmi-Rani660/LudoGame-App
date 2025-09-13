//package com.playzelo.ludomodule.activity;
//
//import android.animation.ValueAnimator;
//import android.content.Intent;
//import android.graphics.ColorMatrix;
//import android.graphics.ColorMatrixColorFilter;
//import android.os.Bundle;
//import android.view.animation.Animation;
//import android.view.animation.AnimationUtils;
//import android.widget.Button;
//import android.widget.ImageView;
//
//import androidx.appcompat.app.AppCompatActivity;
//
//import com.airbnb.lottie.LottieAnimationView;
//import com.playzelo.ludomodule.R;
//import com.playzelo.ludomodule.activity.TournamentsActivity;
//
//public class MainActivity extends AppCompatActivity {
//
//    private LottieAnimationView lottieDice;
//    private ImageView bgImage;
//
//    @Override
//    protected void onCreate(Bundle savedInstanceState) {
//        super.onCreate(savedInstanceState);
//        setContentView(R.layout.activity_ludo_main);
//
//        // Background Zoom Animation
//        bgImage = findViewById(R.id.bgImage);
//        Animation zoomAnim = AnimationUtils.loadAnimation(this, R.anim.zoom_in_out);
//        bgImage.startAnimation(zoomAnim);
//
//        // Darken effect during zoom out
//        ValueAnimator darkenAnimator = ValueAnimator.ofFloat(1f, 0.7f);
//        darkenAnimator.setDuration(2000);
//        darkenAnimator.setRepeatCount(ValueAnimator.INFINITE);
//        darkenAnimator.setRepeatMode(ValueAnimator.REVERSE);
//
//        darkenAnimator.addUpdateListener(animation -> {
//            float brightness = (float) animation.getAnimatedValue();
//            ColorMatrix cm = new ColorMatrix(new float[]{
//                    brightness, 0, 0, 0, 0,
//                    0, brightness, 0, 0, 0,
//                    0, 0, brightness, 0, 0,
//                    0, 0, 0, 1, 0
//            });
//            bgImage.setColorFilter(new ColorMatrixColorFilter(cm));
//        });
//        darkenAnimator.start();
//
//        // Lottie Dice Animation
//        lottieDice = findViewById(R.id.lottieDice);
//        if (lottieDice != null) {
//            lottieDice.playAnimation();
//        }
//
//        // Play Now Button
//        Button btnPlayNow = findViewById(R.id.btnPlayNow);
//        btnPlayNow.setOnClickListener(v -> {
//            Intent intent = new Intent(MainActivity.this, TournamentsActivity.class);
//            startActivity(intent);
//        });
//    }
//}

package com.playzelo.ludomodule.activity;

import android.animation.ValueAnimator;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.os.Bundle;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.airbnb.lottie.LottieAnimationView;
import com.playzelo.ludomodule.R;
import com.playzelo.ludomodule.activity.TournamentsActivity;

public class MainActivity extends AppCompatActivity {

    private LottieAnimationView lottieDice;
    private ImageView bgImage;

    // Store user credentials received via Intent
    private String userId;
    private String authToken;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ludo_main);

        showTermsPopup();


        // Retrieve user data from Intent
        Intent intent = getIntent();
        if (intent != null) {
            userId = intent.getStringExtra("user_id");
            authToken = intent.getStringExtra("auth_token");
        }

        // Background Zoom Animation
        bgImage = findViewById(R.id.bgImage);
        Animation zoomAnim = AnimationUtils.loadAnimation(this, R.anim.zoom_in_out);
        bgImage.startAnimation(zoomAnim);

        // Darken effect during zoom out
        ValueAnimator darkenAnimator = ValueAnimator.ofFloat(1f, 0.7f);
        darkenAnimator.setDuration(2000);
        darkenAnimator.setRepeatCount(ValueAnimator.INFINITE);
        darkenAnimator.setRepeatMode(ValueAnimator.REVERSE);

        darkenAnimator.addUpdateListener(animation -> {
            float brightness = (float) animation.getAnimatedValue();
            ColorMatrix cm = new ColorMatrix(new float[]{
                    brightness, 0, 0, 0, 0,
                    0, brightness, 0, 0, 0,
                    0, 0, brightness, 0, 0,
                    0, 0, 0, 1, 0
            });
            bgImage.setColorFilter(new ColorMatrixColorFilter(cm));
        });
        darkenAnimator.start();

        // Lottie Dice Animation
        lottieDice = findViewById(R.id.lottieDice);
        if (lottieDice != null) {
            lottieDice.playAnimation();
        }

        // Play Now Button
        Button btnPlayNow = findViewById(R.id.btnPlayNow);
        btnPlayNow.setOnClickListener(v -> {
            Intent next = new Intent(MainActivity.this, TournamentsActivity.class);

            // Pass user credentials forward
            if (userId != null) next.putExtra("user_id", userId);
            if (authToken != null) next.putExtra("auth_token", authToken);

            startActivity(next);
        });
    }

    private void showTermsPopup() {
        // Create TextView with scrollable terms
        TextView termsText = new TextView(this);
        termsText.setText(
                "📌 Ludo Game – Terms & Conditions\n\n" +
                        "1. You must be 18+ and not from restricted states.\n" +
                        "2. This is a real money game and involves financial risk. Play responsibly.\n" +
                        "3. Fair play only – cheating or multiple accounts may lead to suspension.\n" +
                        "4. Winnings are withdrawable to verified bank/UPI accounts (KYC & taxes apply).\n\n" +
                        "👉 By tapping 'I Agree', you accept our full Terms & Conditions."
        );
        termsText.setPadding(40, 30, 40, 30);
        termsText.setTextSize(15);

        // Put inside ScrollView
        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(termsText);

        // Build Dialog
        new AlertDialog.Builder(this)
                .setTitle("Terms & Conditions")
                .setView(scrollView)
                .setCancelable(false)
                .setPositiveButton("I Agree", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss(); // proceed with game
                    }
                })
                .setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                        finish(); // exit app or activity
                    }
                })
                .show();
    }
}



