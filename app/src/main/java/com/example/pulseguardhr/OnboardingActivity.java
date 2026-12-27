package com.example.pulseguardhr;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class OnboardingActivity extends AppCompatActivity {
    private int currentSlide = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);

        TextView tvNum = findViewById(R.id.tvSlideNumber);
        TextView tvMetric = findViewById(R.id.tvSlideMetric);
        TextView tvSubMetric = findViewById(R.id.tvSlideSubMetric);
        TextView tvTag = findViewById(R.id.tvSlideTag);
        TextView tvTitle = findViewById(R.id.tvSlideTitle);
        TextView tvDesc = findViewById(R.id.tvSlideDesc);
        View dot1 = findViewById(R.id.dot1);
        View dot2 = findViewById(R.id.dot2);
        View dot3 = findViewById(R.id.dot3);
        Button btnContinue = findViewById(R.id.btnContinueOnboarding);
        TextView btnSkip = findViewById(R.id.btnSkipOnboarding);

        btnSkip.setOnClickListener(v -> goToLogin());

        btnContinue.setOnClickListener(v -> {
            currentSlide++;
            if (currentSlide == 1) {
                tvNum.setText("02");
                tvMetric.setText("3 min");
                tvSubMetric.setText("guided desk reset");
                tvTag.setText("PREVENT BURNOUT EARLY");
                tvTitle.setText("Quiet Space\nTo Recharge");
                tvDesc.setText("Take 3-minute guided breathing breaks with calming ambient sounds whenever workload peaks.");
                dot1.getLayoutParams().width = 18;
                dot2.getLayoutParams().width = 64;
                dot2.setBackgroundResource(R.drawable.bg_teal_pill_btn);
                dot1.setBackgroundResource(R.drawable.bg_light_input_field);
                dot1.requestLayout();
                dot2.requestLayout();
            } else if (currentSlide == 2) {
                tvNum.setText("03");
                tvMetric.setText("100%");
                tvSubMetric.setText("team appreciation");
                tvTag.setText("GROW WHERE YOU BELONG");
                tvTitle.setText("Celebrate &\nGrow Together");
                tvDesc.setText("Recognize teammates on the Kudos Wall and unlock internal career roles matched to your skills.");
                btnContinue.setText("Get Started   →");
                dot2.getLayoutParams().width = 18;
                dot3.getLayoutParams().width = 64;
                dot3.setBackgroundResource(R.drawable.bg_teal_pill_btn);
                dot2.setBackgroundResource(R.drawable.bg_light_input_field);
                dot2.requestLayout();
                dot3.requestLayout();
            } else {
                goToLogin();
            }
        });
    }

    private void goToLogin() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}