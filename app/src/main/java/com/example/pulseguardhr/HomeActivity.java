package com.example.pulseguardhr;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import java.util.ArrayList;
import java.util.List;

public class HomeActivity extends AppCompatActivity {
    private String selectedQuickMood = "Good";
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private final List<String> burnoutDetailsList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        TextView tvName = findViewById(R.id.tvHomeUserName);
        TextView tvAvatar = findViewById(R.id.tvHomeAvatar);
        TextView tvStreak = findViewById(R.id.tvStreakBadge);
        TextView tvPulseScore = findViewById(R.id.tvPulseScoreVal);
        TextView tvStressLevel = findViewById(R.id.tvStressLevelVal);
        ProgressBar pbPulse = findViewById(R.id.pbPulseScore);
        ProgressBar pbStress = findViewById(R.id.pbStressLevel);
        Button btnCheckIn = findViewById(R.id.btnCompleteCheckIn);
        RelativeLayout cardReset = findViewById(R.id.cardHomeReset);
        RelativeLayout cardKudos = findViewById(R.id.cardHomeKudosPreview);
        TextView tvViewInsights = findViewById(R.id.tvViewInsights);
        TextView btnBell = findViewById(R.id.btnHomeNotifications);

        TextView tvLatestKudosTitle = findViewById(R.id.tvHomeLatestKudosTitle);
        TextView tvLatestKudosDesc = findViewById(R.id.tvHomeLatestKudosDesc);

        LinearLayout cardManagerMonitor = findViewById(R.id.cardManagerTeamMonitor);
        TextView tvManagerSquadTitle = findViewById(R.id.tvManagerSquadTitle);
        TextView tvManagerBurnoutAlert = findViewById(R.id.tvManagerBurnoutAlert);
        TextView tvManagerSummary = findViewById(R.id.tvManagerTeamSummary);

        btnBell.setOnClickListener(v -> showExecutiveDialog(
                "WELLNESS ALERTS",
                "🔔 PulseGuard Notifications",
                "• Daily 10-sec check-in reminder is active.\n• Team Kudos Wall has fresh appreciation posts.\n• 3-Minute Desk Reset is ready whenever stress rises.",
                "Got it",
                null
        ));

        LinearLayout[] moods = {
                findViewById(R.id.homeMood1),
                findViewById(R.id.homeMood2),
                findViewById(R.id.homeMood3),
                findViewById(R.id.homeMood4),
                findViewById(R.id.homeMood5)
        };
        String[] moodNames = {"Drained", "Low", "Okay", "Good", "Great"};

        for (int i = 0; i < moods.length; i++) {
            final int idx = i;
            moods[i].setOnClickListener(v -> {
                selectedQuickMood = moodNames[idx];
                for (LinearLayout m : moods) m.setBackgroundResource(R.drawable.bg_mood_item_default);
                moods[idx].setBackgroundResource(R.drawable.bg_dark_pill_btn);
            });
        }

        db.collection("kudos").orderBy("timestamp", Query.Direction.DESCENDING).limit(1).get()
                .addOnSuccessListener(snapshots -> {
                    if (!snapshots.isEmpty()) {
                        DocumentSnapshot k = snapshots.getDocuments().get(0);
                        String recipient = k.getString("recipient");
                        String msg = k.getString("message");
                        if (recipient != null) {
                            tvLatestKudosTitle.setText(recipient + " received kudos");
                            tvLatestKudosDesc.setText(msg != null ? msg : "Recognized by team");
                        }
                    }
                });

        if (mAuth.getCurrentUser() != null) {
            String uid = mAuth.getCurrentUser().getUid();
            db.collection("users").document(uid).get().addOnSuccessListener(doc -> {
                if (doc.exists()) {
                    String fullName = doc.getString("fullName");
                    String role = doc.getString("role");
                    String dept = doc.getString("department");
                    String teamName = doc.getString("teamName");

                    if (fullName != null && !fullName.isEmpty()) {
                        String firstName = fullName.split(" ")[0];
                        tvName.setText(firstName + " —");
                        String[] parts = fullName.split(" ");
                        String initials = parts.length > 1
                                ? ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase()
                                : firstName.substring(0, Math.min(2, firstName.length())).toUpperCase();
                        tvAvatar.setText(initials);
                    }

                    Long score = doc.getLong("pulseScore");
                    Long streak = doc.getLong("streakDays");
                    String stress = doc.getString("lastStressLevel");
                    if (score != null) {
                        tvPulseScore.setText(String.valueOf(score));
                        pbPulse.setProgress(score.intValue());
                    }
                    if (streak != null) {
                        tvStreak.setText("✨ " + streak + " day streak");
                    }
                    if (stress != null) {
                        tvStressLevel.setText(stress);
                        pbStress.setProgress(stress.equals("High") ? 82 : stress.equals("Balanced") ? 50 : 28);
                    }

                    if ("Manager".equalsIgnoreCase(role)) {
                        cardManagerMonitor.setVisibility(View.VISIBLE);
                        String squadLabel = (teamName != null && !teamName.isEmpty()) ? teamName : (dept != null ? dept : "Your Team");
                        db.collection("daily_pulses").orderBy("timestamp", Query.Direction.DESCENDING).get().addOnSuccessListener(pulses -> {
                            int total = 0, count = 0, highStressCount = 0;
                            burnoutDetailsList.clear();
                            for (DocumentSnapshot p : pulses) {
                                Long s = p.getLong("pulseScore");
                                String w = p.getString("workload");
                                String m = p.getString("mood");
                                if (s != null) {
                                    total += s;
                                    count++;
                                }
                                if ("Heavy".equalsIgnoreCase(w) || (s != null && s < 55)) {
                                    highStressCount++;
                                    burnoutDetailsList.add("• Signal #" + highStressCount + ": Mood = " + (m != null ? m : "Low") + "  |  Workload = " + (w != null ? w : "Heavy"));
                                }
                            }
                            int avg = count > 0 ? (total / count) : 82;
                            tvManagerSquadTitle.setText(squadLabel + " • Avg Pulse: " + avg + "/100");
                            if (highStressCount > 0) {
                                tvManagerBurnoutAlert.setText("⚠️ " + highStressCount + " Burnout Alert(s) ›");
                                tvManagerSummary.setText("Tap to inspect anonymous stress signals & recommended HR actions.");
                            } else {
                                tvManagerBurnoutAlert.setText("● Low Burnout Risk");
                                tvManagerSummary.setText("All " + Math.max(count, 1) + " recent check-ins show balanced workload & healthy morale.");
                            }
                        });

                        View.OnClickListener openBurnoutDialog = v -> {
                            StringBuilder sb = new StringBuilder();
                            if (burnoutDetailsList.isEmpty()) {
                                sb.append("No high-stress check-ins detected right now. Your team is in a healthy zone!");
                            } else {
                                sb.append("Anonymous Burnout Signals Detected:\n\n");
                                for (String item : burnoutDetailsList) {
                                    sb.append(item).append("\n");
                                }
                                sb.append("\nRecommended HR Action:\n• Rebalance sprint workload\n• Encourage a 3-Minute Desk Reset session");
                            }
                            showExecutiveDialog(
                                    "BURNOUT MONITOR",
                                    "⚠️ Team Burnout Risk Report",
                                    sb.toString(),
                                    "Send Kudos Boost",
                                    () -> startActivity(new Intent(this, KudosActivity.class))
                            );
                        };

                        cardManagerMonitor.setOnClickListener(openBurnoutDialog);
                        tvManagerBurnoutAlert.setOnClickListener(openBurnoutDialog);
                    }
                }
            });
        }

        btnCheckIn.setOnClickListener(v -> {
            Intent intent = new Intent(this, CheckInActivity.class);
            intent.putExtra("preselectedMood", selectedQuickMood);
            startActivity(intent);
        });

        cardReset.setOnClickListener(v -> startActivity(new Intent(this, ResetActivity.class)));
        cardKudos.setOnClickListener(v -> startActivity(new Intent(this, KudosActivity.class)));
        tvViewInsights.setOnClickListener(v -> startActivity(new Intent(this, CheckInActivity.class)));

        tvAvatar.setOnClickListener(v -> {
            mAuth.signOut();
            Toast.makeText(this, "Logged out safely", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, MainActivity.class));
            finishAffinity();
        });

        findViewById(R.id.navPulse).setOnClickListener(v -> startActivity(new Intent(this, CheckInActivity.class)));
        findViewById(R.id.navReset).setOnClickListener(v -> startActivity(new Intent(this, ResetActivity.class)));
        findViewById(R.id.navKudos).setOnClickListener(v -> startActivity(new Intent(this, KudosActivity.class)));
        findViewById(R.id.navCareer).setOnClickListener(v -> startActivity(new Intent(this, CareerActivity.class)));

        // FRAGMENT MANAGEMENT (FragmentManager + FragmentTransaction)
        Button btnFragTelemetry = findViewById(R.id.btnFragTelemetry);
        Button btnFragEthics = findViewById(R.id.btnFragEthics);

        getSupportFragmentManager().beginTransaction()
                .replace(R.id.homeFragmentContainer, new PulseSummaryFragment())
                .commit();

        btnFragTelemetry.setOnClickListener(v -> {
            btnFragTelemetry.setBackgroundResource(R.drawable.bg_teal_pill_btn);
            btnFragTelemetry.setTextColor(getColor(R.color.white));
            btnFragEthics.setBackgroundResource(R.drawable.bg_dark_pill_btn);
            btnFragEthics.setTextColor(getColor(R.color.teal_glow));

            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.homeFragmentContainer, new PulseSummaryFragment())
                    .commit();
        });

        btnFragEthics.setOnClickListener(v -> {
            btnFragEthics.setBackgroundResource(R.drawable.bg_teal_pill_btn);
            btnFragEthics.setTextColor(getColor(R.color.white));
            btnFragTelemetry.setBackgroundResource(R.drawable.bg_dark_pill_btn);
            btnFragTelemetry.setTextColor(getColor(R.color.teal_glow));

            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.homeFragmentContainer, new EthicsGovernanceFragment())
                    .commit();
        });
    }

    private void showExecutiveDialog(String badge, String title, String body, String primaryText, Runnable onPrimary) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_executive_card, null);
        ((TextView) view.findViewById(R.id.tvDialogBadge)).setText(badge);
        ((TextView) view.findViewById(R.id.tvDialogTitle)).setText(title);
        ((TextView) view.findViewById(R.id.tvDialogBody)).setText(body);
        TextView btnSecondary = view.findViewById(R.id.btnDialogSecondary);
        TextView btnPrimary = view.findViewById(R.id.btnDialogPrimary);
        btnPrimary.setText(primaryText);

        AlertDialog dialog = new AlertDialog.Builder(this).setView(view).create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        btnSecondary.setOnClickListener(v -> dialog.dismiss());
        btnPrimary.setOnClickListener(v -> {
            dialog.dismiss();
            if (onPrimary != null) onPrimary.run();
        });
        dialog.show();
    }
}