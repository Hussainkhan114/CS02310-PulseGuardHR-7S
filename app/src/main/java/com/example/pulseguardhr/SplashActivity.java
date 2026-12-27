package com.example.pulseguardhr;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;

public class SplashActivity extends AppCompatActivity {
    private boolean navigated = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        RelativeLayout root = findViewById(R.id.splashRoot);
        ProgressBar progressBar = findViewById(R.id.splashProgressBar);
        TextView tvPercent = findViewById(R.id.tvSplashPercent);

        root.setOnClickListener(v -> proceedNext());

        Handler handler = new Handler(Looper.getMainLooper());
        handler.postDelayed(() -> {
            progressBar.setProgress(100);
            tvPercent.setText("100%");
        }, 1200);

        handler.postDelayed(this::proceedNext, 2200);
    }

    private void proceedNext() {
        if (navigated) return;
        navigated = true;
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            startActivity(new Intent(this, HomeActivity.class));
        } else {
            startActivity(new Intent(this, OnboardingActivity.class));
        }
        finish();
    }
}