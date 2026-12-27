package com.example.pulseguardhr;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class KudosActivity extends AppCompatActivity {
    private LinearLayout feedContainer;
    private FirebaseFirestore db;
    private String currentUserName = "Alex Morgan";
    private final List<KudosItem> allKudosList = new ArrayList<>();

    private static class KudosItem {
        String docId, initials, sender, recipient, message, badge, time;
        int likes;
        List<String> comments = new ArrayList<>();

        KudosItem(String docId, String initials, String sender, String recipient, String message, String badge, String time, int likes) {
            this.docId = docId;
            this.initials = initials;
            this.sender = sender;
            this.recipient = recipient;
            this.message = message;
            this.badge = badge;
            this.time = time;
            this.likes = likes;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_kudos);

        db = FirebaseFirestore.getInstance();
        feedContainer = findViewById(R.id.kudosFeedContainer);
        RelativeLayout btnGive = findViewById(R.id.btnGiveSomeoneKudos);
        TextView btnMenu = findViewById(R.id.btnBackKudos);
        TextView btnSearch = findViewById(R.id.btnSearchKudos);
        EditText etSearch = findViewById(R.id.etSearchKudos);

        btnMenu.setOnClickListener(v -> showInteractiveHamburgerMenu(btnMenu));

        btnSearch.setOnClickListener(v -> {
            if (etSearch.getVisibility() == View.GONE) {
                etSearch.setVisibility(View.VISIBLE);
                etSearch.requestFocus();
            } else {
                etSearch.setText("");
                etSearch.setVisibility(View.GONE);
            }
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                renderFilteredKudos(s.toString().trim().toLowerCase(Locale.getDefault()));
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
            db.collection("users").document(uid).get().addOnSuccessListener(doc -> {
                if (doc.exists() && doc.getString("fullName") != null) {
                    currentUserName = doc.getString("fullName");
                }
            });
        }

        btnGive.setOnClickListener(v -> showGiveKudosDialog());
        loadKudosFeed();

        findViewById(R.id.navHome).setOnClickListener(v -> startActivity(new Intent(this, HomeActivity.class)));
        findViewById(R.id.navPulse).setOnClickListener(v -> startActivity(new Intent(this, CheckInActivity.class)));
        findViewById(R.id.navReset).setOnClickListener(v -> startActivity(new Intent(this, ResetActivity.class)));
        findViewById(R.id.navCareer).setOnClickListener(v -> startActivity(new Intent(this, CareerActivity.class)));
    }

    private void showInteractiveHamburgerMenu(View anchor) {
        View menuView = LayoutInflater.from(this).inflate(R.layout.menu_interactive_drawer, null);
        PopupWindow popup = new PopupWindow(menuView, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, true);
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setElevation(24f);

        menuView.findViewById(R.id.btnCloseDrawer).setOnClickListener(v -> popup.dismiss());
        menuView.findViewById(R.id.menuRowPulse).setOnClickListener(v -> {
            popup.dismiss();
            startActivity(new Intent(this, CheckInActivity.class));
        });
        menuView.findViewById(R.id.menuRowReset).setOnClickListener(v -> {
            popup.dismiss();
            startActivity(new Intent(this, ResetActivity.class));
        });
        menuView.findViewById(R.id.menuRowKudos).setOnClickListener(v -> popup.dismiss());

        popup.showAsDropDown(anchor, 0, 12);
    }

    private void showGiveKudosDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 32, 48, 16);

        EditText etRecipient = new EditText(this);
        etRecipient.setHint("Teammate name (e.g. Jordan Lee)");
        layout.addView(etRecipient);

        EditText etMessage = new EditText(this);
        etMessage.setHint("Write appreciation message...");
        layout.addView(etMessage);

        EditText etBadge = new EditText(this);
        etBadge.setHint("Badge (e.g. Team Player, Above & Beyond)");
        layout.addView(etBadge);

        new AlertDialog.Builder(this)
                .setTitle("Give Someone Kudos")
                .setView(layout)
                .setPositiveButton("Send Kudos", (dialog, which) -> {
                    String to = etRecipient.getText().toString().trim();
                    String msg = etMessage.getText().toString().trim();
                    String badge = etBadge.getText().toString().trim();
                    if (to.isEmpty() || msg.isEmpty()) {
                        Toast.makeText(this, "Enter teammate name and message", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Map<String, Object> kudos = new HashMap<>();
                    kudos.put("sender", currentUserName);
                    kudos.put("recipient", to);
                    kudos.put("message", msg);
                    kudos.put("badge", badge.isEmpty() ? "Team Player" : badge);
                    kudos.put("likes", 1);
                    kudos.put("timestamp", Timestamp.now());

                    db.collection("kudos").add(kudos).addOnSuccessListener(ref -> {
                        Toast.makeText(this, "Kudos posted to wall!", Toast.LENGTH_SHORT).show();
                        loadKudosFeed();
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void loadKudosFeed() {
        allKudosList.clear();
        allKudosList.add(new KudosItem(null, "MS", "Maya Singh", "Jordan Lee",
                "\"For stepping in during the client review and turning a tough moment into a clear path forward.\"",
                "Team Player", "12 min", 18));
        allKudosList.add(new KudosItem(null, "DK", "David Kim", "Priya Shah",
                "\"Your research insights gave our roadmap the focus it needed. Brilliant work.\"",
                "Above & Beyond", "1 hr", 12));
        renderFilteredKudos("");

        db.collection("kudos").orderBy("timestamp", Query.Direction.DESCENDING).limit(15).get()
                .addOnSuccessListener(snapshots -> {
                    allKudosList.clear();
                    for (DocumentSnapshot doc : snapshots) {
                        String sender = doc.getString("sender");
                        String recipient = doc.getString("recipient");
                        String msg = doc.getString("message");
                        String badge = doc.getString("badge");
                        Long likes = doc.getLong("likes");
                        if (sender != null && recipient != null) {
                            String initials = sender.substring(0, Math.min(2, sender.length())).toUpperCase();
                            allKudosList.add(new KudosItem(doc.getId(), initials, sender, recipient, "\"" + msg + "\"",
                                    badge != null ? badge : "Team Player", "Just now",
                                    likes != null ? likes.intValue() : 1));
                        }
                    }
                    allKudosList.add(new KudosItem(null, "MS", "Maya Singh", "Jordan Lee",
                            "\"For stepping in during the client review and turning a tough moment into a clear path forward.\"",
                            "Team Player", "12 min", 18));
                    allKudosList.add(new KudosItem(null, "DK", "David Kim", "Priya Shah",
                            "\"Your research insights gave our roadmap the focus it needed. Brilliant work.\"",
                            "Above & Beyond", "1 hr", 12));
                    renderFilteredKudos("");
                });
    }

    private void renderFilteredKudos(String query) {
        feedContainer.removeAllViews();
        for (KudosItem item : allKudosList) {
            if (query.isEmpty()
                    || item.sender.toLowerCase(Locale.getDefault()).contains(query)
                    || item.recipient.toLowerCase(Locale.getDefault()).contains(query)
                    || item.message.toLowerCase(Locale.getDefault()).contains(query)
                    || item.badge.toLowerCase(Locale.getDefault()).contains(query)) {
                addKudosCard(item);
            }
        }
    }

    private void addKudosCard(KudosItem item) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_dark_glass_card);
        card.setPadding(40, 40, 40, 36);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, 28);
        card.setLayoutParams(params);

        RelativeLayout headerRow = new RelativeLayout(this);

        TextView tvAvatar = new TextView(this);
        tvAvatar.setId(View.generateViewId());
        tvAvatar.setText(item.initials);
        tvAvatar.setTextColor(Color.WHITE);
        tvAvatar.setTextSize(13f);
        tvAvatar.setGravity(Gravity.CENTER);
        tvAvatar.setBackgroundResource(R.drawable.bg_teal_pill_btn);
        RelativeLayout.LayoutParams avatarParams = new RelativeLayout.LayoutParams(96, 96);
        tvAvatar.setLayoutParams(avatarParams);
        headerRow.addView(tvAvatar);

        LinearLayout nameCol = new LinearLayout(this);
        nameCol.setOrientation(LinearLayout.VERTICAL);
        RelativeLayout.LayoutParams nameParams = new RelativeLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nameParams.addRule(RelativeLayout.END_OF, tvAvatar.getId());
        nameParams.addRule(RelativeLayout.CENTER_VERTICAL);
        nameParams.setMargins(28, 0, 0, 0);
        nameCol.setLayoutParams(nameParams);

        TextView tvSender = new TextView(this);
        tvSender.setText(item.sender);
        tvSender.setTextColor(Color.WHITE);
        tvSender.setTextSize(14f);
        nameCol.addView(tvSender);

        TextView tvSub = new TextView(this);
        tvSub.setText("recognized " + item.recipient);
        tvSub.setTextColor(getColor(R.color.text_light_secondary));
        tvSub.setTextSize(11f);
        nameCol.addView(tvSub);
        headerRow.addView(nameCol);

        TextView tvTime = new TextView(this);
        tvTime.setText(item.time);
        tvTime.setTextColor(getColor(R.color.text_light_muted));
        tvTime.setTextSize(11f);
        RelativeLayout.LayoutParams timeParams = new RelativeLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        timeParams.addRule(RelativeLayout.ALIGN_PARENT_END);
        timeParams.addRule(RelativeLayout.CENTER_VERTICAL);
        tvTime.setLayoutParams(timeParams);
        headerRow.addView(tvTime);

        card.addView(headerRow);

        TextView tvMsg = new TextView(this);
        tvMsg.setText(item.message);
        tvMsg.setTextColor(Color.parseColor("#E2E8F0"));
        tvMsg.setTextSize(13f);
        tvMsg.setLineSpacing(6f, 1f);
        tvMsg.setPadding(0, 28, 0, 24);
        card.addView(tvMsg);

        TextView tvBadgePill = new TextView(this);
        tvBadgePill.setText("☆  " + item.badge);
        tvBadgePill.setTextColor(getColor(R.color.teal_glow));
        tvBadgePill.setTextSize(11f);
        tvBadgePill.setBackgroundResource(R.drawable.bg_dark_pill_btn);
        tvBadgePill.setPadding(26, 12, 26, 12);
        LinearLayout.LayoutParams badgeParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tvBadgePill.setLayoutParams(badgeParams);
        card.addView(tvBadgePill);

        View divider = new View(this);
        divider.setBackgroundColor(Color.parseColor("#1A3A34"));
        LinearLayout.LayoutParams divParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 2);
        divParams.setMargins(0, 26, 0, 20);
        divider.setLayoutParams(divParams);
        card.addView(divider);

        LinearLayout footerRow = new LinearLayout(this);
        footerRow.setOrientation(LinearLayout.HORIZONTAL);
        footerRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvHeart = new TextView(this);
        tvHeart.setText("♡  " + item.likes);
        tvHeart.setTextColor(Color.parseColor("#F87171"));
        tvHeart.setTextSize(13f);
        tvHeart.setOnClickListener(v -> {
            item.likes++;
            tvHeart.setText("♥  " + item.likes);
            if (item.docId != null) {
                db.collection("kudos").document(item.docId).update("likes", FieldValue.increment(1));
            }
        });
        footerRow.addView(tvHeart);

        TextView tvComment = new TextView(this);
        tvComment.setText(item.comments.isEmpty() ? "Add a comment" : item.comments.size() + " comment(s)");
        tvComment.setTextColor(getColor(R.color.text_light_muted));
        tvComment.setTextSize(12f);
        tvComment.setPadding(32, 0, 0, 0);
        tvComment.setOnClickListener(v -> {
            EditText input = new EditText(this);
            input.setHint("Write a quick comment...");
            new AlertDialog.Builder(this)
                    .setTitle("Comment on " + item.recipient + "'s Kudos")
                    .setView(input)
                    .setPositiveButton("Post", (d, w) -> {
                        String c = input.getText().toString().trim();
                        if (!c.isEmpty()) {
                            item.comments.add(c);
                            tvComment.setText("💬 " + item.comments.size() + " comment(s): \"" + c + "\"");
                            tvComment.setTextColor(getColor(R.color.teal_glow));
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
        footerRow.addView(tvComment);

        card.addView(footerRow);
        feedContainer.addView(card);
    }
}