package com.example.pulseguardhr;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class CheckInActivity extends AppCompatActivity {
    private String selectedMood = "Good";
    private int moodScore = 84;
    private String selectedWorkload = "Heavy";
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private LinearLayout llPulseHistoryContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_check_in);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        TextView btnBack = findViewById(R.id.btnBackPulse);
        EditText etNote = findViewById(R.id.etPrivateNote);
        Button btnLog = findViewById(R.id.btnLogMyPulse);
        llPulseHistoryContainer = findViewById(R.id.llPulseHistoryContainer);

        btnBack.setOnClickListener(v -> finish());

        LinearLayout[] moods = {
                findViewById(R.id.pulseMood1),
                findViewById(R.id.pulseMood2),
                findViewById(R.id.pulseMood3),
                findViewById(R.id.pulseMood4),
                findViewById(R.id.pulseMood5)
        };
        String[] moodNames = {"Drained", "Low", "Okay", "Good", "Great"};
        int[] moodScores = {35, 52, 68, 84, 96};

        String preselected = getIntent().getStringExtra("preselectedMood");
        if (preselected != null) {
            selectedMood = preselected;
            for (int i = 0; i < moodNames.length; i++) {
                moods[i].setBackgroundResource(moodNames[i].equals(preselected)
                        ? R.drawable.bg_dark_pill_btn : R.drawable.bg_mood_item_default);
                if (moodNames[i].equals(preselected)) moodScore = moodScores[i];
            }
        }

        for (int i = 0; i < moods.length; i++) {
            final int idx = i;
            moods[i].setOnClickListener(v -> {
                selectedMood = moodNames[idx];
                moodScore = moodScores[idx];
                for (LinearLayout m : moods) m.setBackgroundResource(R.drawable.bg_mood_item_default);
                moods[idx].setBackgroundResource(R.drawable.bg_dark_pill_btn);
            });
        }

        TextView btnLight = findViewById(R.id.btnWorkloadLight);
        TextView btnBalanced = findViewById(R.id.btnWorkloadBalanced);
        TextView btnHeavy = findViewById(R.id.btnWorkloadHeavy);
        TextView[] workloads = {btnLight, btnBalanced, btnHeavy};
        String[] workloadLabels = {"Light", "Balanced", "Heavy"};

        for (int i = 0; i < workloads.length; i++) {
            final int idx = i;
            workloads[i].setOnClickListener(v -> {
                selectedWorkload = workloadLabels[idx];
                for (TextView w : workloads) {
                    w.setBackgroundResource(R.drawable.bg_mood_item_default);
                    w.setTextColor(getColor(R.color.text_light_secondary));
                }
                workloads[idx].setBackgroundResource(R.drawable.bg_dark_pill_btn);
                workloads[idx].setTextColor(getColor(R.color.teal_glow));
            });
        }

        // 1. CREATE OPERATION
        btnLog.setOnClickListener(v -> {
            if (mAuth.getCurrentUser() == null) return;
            btnLog.setEnabled(false);
            btnLog.setText("Saving Pulse...");

            String uid = mAuth.getCurrentUser().getUid();
            String stressMapped = selectedWorkload.equals("Heavy") ? "High"
                    : selectedWorkload.equals("Balanced") ? "Low" : "Very Low";

            Map<String, Object> pulseData = new HashMap<>();
            pulseData.put("uid", uid);
            pulseData.put("mood", selectedMood);
            pulseData.put("pulseScore", moodScore);
            pulseData.put("workload", selectedWorkload);
            pulseData.put("privateNote", etNote.getText().toString().trim());
            pulseData.put("timestamp", Timestamp.now());

            db.collection("daily_pulses").add(pulseData).addOnSuccessListener(ref -> {
                btnLog.setEnabled(true);
                btnLog.setText("Log My Pulse   ✓");
                etNote.setText("");

                Map<String, Object> userUpdates = new HashMap<>();
                userUpdates.put("pulseScore", moodScore);
                userUpdates.put("lastStressLevel", stressMapped);
                db.collection("users").document(uid).update(userUpdates);

                boolean isBurnoutRisk = selectedMood.equals("Drained")
                        || selectedMood.equals("Low")
                        || selectedWorkload.equals("Heavy");

                if (isBurnoutRisk) {
                    showBurnoutInterventionDialog();
                } else {
                    Toast.makeText(this, "Daily Pulse logged! (" + selectedMood + " • " + selectedWorkload + ")", Toast.LENGTH_SHORT).show();
                }
            }).addOnFailureListener(e -> {
                btnLog.setEnabled(true);
                btnLog.setText("Log My Pulse   ✓");
                Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            });
        });

        // 2. READ OPERATION (Real-time listener on user's pulses)
        loadMyPulseLogs();

        // Bottom Navigation Bar Clicks
        findViewById(R.id.navHome).setOnClickListener(v -> startActivity(new Intent(this, HomeActivity.class)));
        findViewById(R.id.navReset).setOnClickListener(v -> startActivity(new Intent(this, ResetActivity.class)));
        findViewById(R.id.navKudos).setOnClickListener(v -> startActivity(new Intent(this, KudosActivity.class)));
        findViewById(R.id.navCareer).setOnClickListener(v -> startActivity(new Intent(this, CareerActivity.class)));
    }

    private void loadMyPulseLogs() {
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();

        db.collection("daily_pulses")
                .whereEqualTo("uid", uid)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null || snapshots == null) return;
                    llPulseHistoryContainer.removeAllViews();

                    if (snapshots.isEmpty()) {
                        TextView emptyTv = new TextView(this);
                        emptyTv.setText("No pulse logs found yet. Log one above!");
                        emptyTv.setTextColor(getColor(R.color.text_light_secondary));
                        emptyTv.setTextSize(12f);
                        llPulseHistoryContainer.addView(emptyTv);
                        return;
                    }

                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        String docId = doc.getId();
                        String mood = doc.getString("mood") != null ? doc.getString("mood") : "Good";
                        String workload = doc.getString("workload") != null ? doc.getString("workload") : "Balanced";
                        String note = doc.getString("privateNote") != null ? doc.getString("privateNote") : "";
                        Long score = doc.getLong("pulseScore") != null ? doc.getLong("pulseScore") : 80L;

                        LinearLayout card = new LinearLayout(this);
                        card.setOrientation(LinearLayout.VERTICAL);
                        card.setBackgroundResource(R.drawable.bg_dark_glass_card);
                        card.setPadding(36, 30, 36, 30);
                        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                        params.setMargins(0, 0, 0, 24);
                        card.setLayoutParams(params);

                        TextView tvHeader = new TextView(this);
                        tvHeader.setText(mood + " (" + score + "%)  •  Workload: " + workload);
                        tvHeader.setTextColor(getColor(R.color.teal_glow));
                        tvHeader.setTextSize(14f);
                        tvHeader.setTypeface(null, android.graphics.Typeface.BOLD);

                        TextView tvNote = new TextView(this);
                        tvNote.setText(note.isEmpty() ? "No private note added" : "\"" + note + "\"");
                        tvNote.setTextColor(getColor(R.color.white));
                        tvNote.setTextSize(12f);
                        tvNote.setPadding(0, 8, 0, 18);

                        LinearLayout actionRow = new LinearLayout(this);
                        actionRow.setOrientation(LinearLayout.HORIZONTAL);

                        Button btnEdit = new Button(this);
                        btnEdit.setText("✏️ Edit");
                        btnEdit.setTextSize(11f);
                        btnEdit.setAllCaps(false);
                        btnEdit.setTextColor(getColor(R.color.white));
                        btnEdit.setBackgroundResource(R.drawable.bg_dark_pill_btn);
                        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(0, 95, 1f);
                        btnParams.setMargins(0, 0, 12, 0);
                        btnEdit.setLayoutParams(btnParams);
                        btnEdit.setOnClickListener(v -> showEditPulseDialog(docId, mood, workload, note));

                        Button btnDelete = new Button(this);
                        btnDelete.setText("🗑️ Delete");
                        btnDelete.setTextSize(11f);
                        btnDelete.setAllCaps(false);
                        btnDelete.setTextColor(Color.parseColor("#FCA5A5"));
                        btnDelete.setBackgroundResource(R.drawable.bg_mood_item_default);
                        LinearLayout.LayoutParams delParams = new LinearLayout.LayoutParams(0, 95, 1f);
                        delParams.setMargins(12, 0, 0, 0);
                        btnDelete.setLayoutParams(delParams);
                        btnDelete.setOnClickListener(v -> deletePulseRecord(docId));

                        actionRow.addView(btnEdit);
                        actionRow.addView(btnDelete);

                        card.addView(tvHeader);
                        card.addView(tvNote);
                        card.addView(actionRow);

                        llPulseHistoryContainer.addView(card);
                    }
                });
    }

    // 3. UPDATE OPERATION (Edit Dialog)
    private void showEditPulseDialog(String docId, String currentMood, String currentWorkload, String currentNote) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 20);
        layout.setBackgroundColor(Color.parseColor("#0B2822"));

        TextView title = new TextView(this);
        title.setText("Update Daily Pulse Record");
        title.setTextColor(Color.WHITE);
        title.setTextSize(17f);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        layout.addView(title);

        String[] moodOptions = {"Drained", "Low", "Okay", "Good", "Great"};
        int[] scoreOptions = {35, 52, 68, 84, 96};
        Spinner spMood = new Spinner(this);
        ArrayAdapter<String> moodAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, moodOptions);
        spMood.setAdapter(moodAdapter);
        for (int i = 0; i < moodOptions.length; i++) {
            if (moodOptions[i].equalsIgnoreCase(currentMood)) spMood.setSelection(i);
        }
        layout.addView(spMood);

        String[] workloadOptions = {"Light", "Balanced", "Heavy"};
        Spinner spWorkload = new Spinner(this);
        ArrayAdapter<String> workAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, workloadOptions);
        spWorkload.setAdapter(workAdapter);
        for (int i = 0; i < workloadOptions.length; i++) {
            if (workloadOptions[i].equalsIgnoreCase(currentWorkload)) spWorkload.setSelection(i);
        }
        layout.addView(spWorkload);

        EditText etEditNote = new EditText(this);
        etEditNote.setText(currentNote);
        etEditNote.setHint("Update private note...");
        etEditNote.setTextColor(Color.WHITE);
        etEditNote.setHintTextColor(Color.GRAY);
        layout.addView(etEditNote);

        new AlertDialog.Builder(this)
                .setView(layout)
                .setPositiveButton("Update", (dialog, which) -> {
                    int idx = spMood.getSelectedItemPosition();
                    Map<String, Object> updates = new HashMap<>();
                    updates.put("mood", moodOptions[idx]);
                    updates.put("pulseScore", scoreOptions[idx]);
                    updates.put("workload", spWorkload.getSelectedItem().toString());
                    updates.put("privateNote", etEditNote.getText().toString().trim());

                    db.collection("daily_pulses").document(docId)
                            .update(updates)
                            .addOnSuccessListener(aVoid -> Toast.makeText(this, "Pulse updated!", Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // 4. DELETE OPERATION
    private void deletePulseRecord(String docId) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Pulse Record")
                .setMessage("Are you sure you want to delete this pulse log?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    db.collection("daily_pulses").document(docId)
                            .delete()
                            .addOnSuccessListener(aVoid -> Toast.makeText(this, "Pulse deleted!", Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showBurnoutInterventionDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_executive_card, null);
        ((TextView) view.findViewById(R.id.tvDialogBadge)).setText("SMART WELLNESS ALERT");
        ((TextView) view.findViewById(R.id.tvDialogTitle)).setText("⚠️ Burnout Risk Detected");
        ((TextView) view.findViewById(R.id.tvDialogBody)).setText(
                "Your mood (" + selectedMood + ") and workload (" + selectedWorkload + ") indicate elevated stress.\n\nWould you like to take a 3-Minute Desk Reset now to recharge?"
        );
        TextView btnSecondary = view.findViewById(R.id.btnDialogSecondary);
        TextView btnPrimary = view.findViewById(R.id.btnDialogPrimary);
        btnSecondary.setText("Stay Here");
        btnPrimary.setText("Start 3-Min Reset");

        AlertDialog dialog = new AlertDialog.Builder(this).setView(view).setCancelable(false).create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        btnSecondary.setOnClickListener(v -> dialog.dismiss());
        btnPrimary.setOnClickListener(v -> {
            dialog.dismiss();
            startActivity(new Intent(this, ResetActivity.class));
            finish();
        });
        dialog.show();
    }
}