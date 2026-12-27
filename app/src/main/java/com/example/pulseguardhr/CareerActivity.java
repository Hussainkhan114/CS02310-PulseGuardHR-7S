package com.example.pulseguardhr;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CareerActivity extends AppCompatActivity {
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;

    private final List> liveRoles = new ArrayList<>();
    private String role1SearchText = "senior product designer design systems leadership strategy hybrid";
    private String role2SearchText = "culture program lead people experience leadership strategy remote";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_career);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        TextView tvPercent = findViewById(R.id.tvCareerProfilePercent);
        EditText etSearchRoles = findViewById(R.id.etSearchRoles);
        LinearLayout cardRole1 = findViewById(R.id.cardRole1);
        LinearLayout cardRole2 = findViewById(R.id.cardRole2);
        TextView btnMenu = findViewById(R.id.btnMenuCareer);
        TextView btnBell = findViewById(R.id.btnBellCareer);
        TextView tvSeeAll = findViewById(R.id.tvSeeAllRoles);

        btnMenu.setOnClickListener(v -> showInteractiveMenu(btnMenu));

        btnBell.setOnClickListener(v -> showCleanDialog(
                "Career Alerts",
                liveRoles.isEmpty()
                        ? "• New 94% role match: Senior Product Designer (Design Systems)\n• Mentorship matching window is now open for this quarter."
                        : "• " + liveRoles.size() + " live internal role(s) published by HR!\n• Tap 'See all' to inspect the latest openings.",
                "Explore Roles"
        ));

        tvSeeAll.setOnClickListener(v -> showAllRolesDialog());

        // Live Firestore Listener for HR-published career roles
        db.collection("career_roles").addSnapshotListener((value, error) -> {
            if (error != null || value == null) return;

            liveRoles.clear();
            for (DocumentSnapshot doc : value.getDocuments()) {
                String title = doc.getString("title");
                String dept = doc.getString("department");
                String skills = doc.getString("skills");
                if (title != null && !title.trim().isEmpty()) {
                    Map<String, String> role = new HashMap<>();
                    role.put("title", title.trim());
                    role.put("department", dept != null ? dept.trim() : "Internal");
                    role.put("skills", skills != null ? skills.trim() : "General");
                    liveRoles.add(role);
                }
            }

            if (liveRoles.size() >= 1) {
                Map<String, String> r1 = liveRoles.get(0);
                updateRoleCard(cardRole1, r1.get("department"), r1.get("title"), r1.get("skills"));
                role1SearchText = (r1.get("title") + " " + r1.get("department") + " " + r1.get("skills")).toLowerCase(Locale.getDefault());
            }

            if (liveRoles.size() >= 2) {
                Map<String, String> r2 = liveRoles.get(1);
                updateRoleCard(cardRole2, r2.get("department"), r2.get("title"), r2.get("skills"));
                role2SearchText = (r2.get("title") + " " + r2.get("department") + " " + r2.get("skills")).toLowerCase(Locale.getDefault());
            }
        });

        if (mAuth.getCurrentUser() != null) {
            String uid = mAuth.getCurrentUser().getUid();
            db.collection("users").document(uid).get().addOnSuccessListener(doc -> {
                if (doc.exists() && Boolean.TRUE.equals(doc.getBoolean("careerProfileComplete"))) {
                    tvPercent.setText("100%\nprofile");
                }
            });
        }

        etSearchRoles.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String q = s.toString().trim().toLowerCase(Locale.getDefault());
                boolean matchRole1 = q.isEmpty() || role1SearchText.contains(q);
                boolean matchRole2 = q.isEmpty() || role2SearchText.contains(q);
                cardRole1.setVisibility(matchRole1 ? View.VISIBLE : View.GONE);
                cardRole2.setVisibility(matchRole2 ? View.VISIBLE : View.GONE);
            }

            @Override public void afterTextChanged(Editable s) {}
        });

        findViewById(R.id.cardCareerProfile).setOnClickListener(v -> {
            LinearLayout layout = new LinearLayout(this);
            layout.setOrientation(LinearLayout.VERTICAL);
            layout.setPadding(48, 32, 48, 16);

            EditText etSkill1 = new EditText(this);
            etSkill1.setHint("Skill 1 (e.g. Product Strategy)");
            layout.addView(etSkill1);

            EditText etSkill2 = new EditText(this);
            etSkill2.setHint("Skill 2 (e.g. Team Leadership)");
            layout.addView(etSkill2);

            new AlertDialog.Builder(this)
                    .setTitle("Complete Career Profile")
                    .setMessage("Add 2 skills to unlock 100% profile match:")
                    .setView(layout)
                    .setPositiveButton("Save Skills", (dialog, which) -> {
                        String s1 = etSkill1.getText().toString().trim();
                        String s2 = etSkill2.getText().toString().trim();
                        if (s1.isEmpty() && s2.isEmpty()) {
                            Toast.makeText(this, "Please enter at least one skill", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        tvPercent.setText("100%\nprofile");
                        if (mAuth.getCurrentUser() != null) {
                            String uid = mAuth.getCurrentUser().getUid();
                            Map<String, Object> updates = new HashMap<>();
                            updates.put("careerSkills", s1 + ", " + s2);
                            updates.put("careerProfileComplete", true);
                            db.collection("users").document(uid).update(updates);
                        }
                        Toast.makeText(this, "Skills saved! Profile 100% complete.", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        cardRole1.setOnClickListener(v -> {
            String title = liveRoles.size() >= 1 ? liveRoles.get(0).get("title") : "Senior Product Designer";
            Toast.makeText(this, "Interest registered for " + title + "!", Toast.LENGTH_SHORT).show();
        });

        cardRole2.setOnClickListener(v -> {
            String title = liveRoles.size() >= 2 ? liveRoles.get(1).get("title") : "Culture Program Lead";
            Toast.makeText(this, "Interest registered for " + title + "!", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.cardMentorship).setOnClickListener(v ->
                Toast.makeText(this, "Mentorship request sent to HR!", Toast.LENGTH_SHORT).show());

        findViewById(R.id.navHome).setOnClickListener(v -> startActivity(new Intent(this, HomeActivity.class)));
        findViewById(R.id.navPulse).setOnClickListener(v -> startActivity(new Intent(this, CheckInActivity.class)));
        findViewById(R.id.navReset).setOnClickListener(v -> startActivity(new Intent(this, ResetActivity.class)));
        findViewById(R.id.navKudos).setOnClickListener(v -> startActivity(new Intent(this, KudosActivity.class)));
    }

    private void showAllRolesDialog() {
        if (liveRoles.isEmpty()) {
            showCleanDialog(
                    "All Open Roles (4)",
                    "1. Senior Product Designer — 94% match (Hybrid)\n2. Culture Program Lead — 87% match (Remote)\n3. Staff Mobile Architect — 82% match (Hybrid)\n4. Engineering Team Lead — 79% match (On-site)",
                    "Done"
            );
            return;
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < liveRoles.size(); i++) {
            Map<String, String> r = liveRoles.get(i);
            sb.append(i + 1).append(". ").append(r.get("title"))
                    .append(" — ").append(r.get("department"))
                    .append("\n   Skills: ").append(r.get("skills"))
                    .append("\n\n");
        }
        showCleanDialog(
                "All Open Roles (" + liveRoles.size() + ")",
                sb.toString().trim(),
                "Done"
        );
    }

    private void updateRoleCard(LinearLayout card, String dept, String title, String skills) {
        if (card.getChildCount() >= 5) {
            if (card.getChildAt(1) instanceof TextView) {
                ((TextView) card.getChildAt(1)).setText(dept);
            }
            if (card.getChildAt(2) instanceof TextView) {
                ((TextView) card.getChildAt(2)).setText(title);
            }
            if (card.getChildAt(4) instanceof TextView) {
                ((TextView) card.getChildAt(4)).setText(skills);
            }
        }
    }

    private void showInteractiveMenu(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(0, 1, 0, "Home Dashboard");
        menu.getMenu().add(0, 2, 1, "Daily Pulse");
        menu.getMenu().add(0, 3, 2, "Quiet Space Reset");
        menu.getMenu().add(0, 4, 3, "Kudos Wall");
        menu.getMenu().add(0, 5, 4, "Sign Out");

        menu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == 1) {
                startActivity(new Intent(this, HomeActivity.class));
            } else if (id == 2) {
                startActivity(new Intent(this, CheckInActivity.class));
            } else if (id == 3) {
                startActivity(new Intent(this, ResetActivity.class));
            } else if (id == 4) {
                startActivity(new Intent(this, KudosActivity.class));
            } else if (id == 5) {
                mAuth.signOut();
                Toast.makeText(this, "Signed out safely", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finishAffinity();
            }
            return true;
        });
        menu.show();
    }

    private void showCleanDialog(String title, String body, String buttonText) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(body)
                .setPositiveButton(buttonText, null)
                .show();
    }
}