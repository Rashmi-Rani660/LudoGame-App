package com.playzelo.ludomodule.activity;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.airbnb.lottie.LottieAnimationView;
import com.playzelo.ludomodule.activity.MainActivity;
import com.playzelo.ludomodule.R;

public class SplashActivity extends AppCompatActivity {

    private TextView appName;
    private ImageView logo;
    private LottieAnimationView diceAnim, boyAnim;

    private String userId;
    private String authToken;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ludo_splash);

        // Initialize views
        appName = findViewById(R.id.appName);
        logo = findViewById(R.id.logo);
        diceAnim = findViewById(R.id.ludoDiceAnim);
        boyAnim = findViewById(R.id.boyRunningAnim);

        // Optional: Logo animation
        Animation slideDown = AnimationUtils.loadAnimation(this, R.anim.slide_down);
        logo.startAnimation(slideDown);

        // Fade in the app name
        appName.animate()
                .alpha(1f)
                .setDuration(1500)
                .setStartDelay(1000)
                .start();

        // Start Lottie animations
        diceAnim.playAnimation();
        boyAnim.playAnimation();

        // Auto-stop Lottie animations after 3 seconds
        new Handler().postDelayed(() -> {
            diceAnim.cancelAnimation();
            boyAnim.cancelAnimation();
        }, 3000);

        // Get user data from Intent extras (from parent app)
        Intent intent = getIntent();
        if (intent != null) {
            userId = intent.getStringExtra("user_id");
            authToken = intent.getStringExtra("auth_token");

            if (userId != null && authToken != null) {
                Log.d("ludoModule", "Received User ID: " + userId);
                Log.d("ludoModule", "Received Auth Token: " + authToken);
                Toast.makeText(this, "Ludo started for user: " + userId, Toast.LENGTH_LONG).show();
            } else {
                Log.e("ludoModule", "User data missing from parent Intent.");
                Toast.makeText(this, "Error: User data missing!", Toast.LENGTH_SHORT).show();
            }
        }

        // Move to MainActivity after 3 seconds, pass the same Intent extras
        new Handler().postDelayed(() -> {
            Intent next = new Intent(SplashActivity.this, MainActivity.class);
            if (userId != null) next.putExtra("user_id", userId);
            if (authToken != null) next.putExtra("auth_token", authToken);
            startActivity(next);
            finish();
        }, 3000);
    }
}
