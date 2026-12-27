package com.example.pulseguardhr;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class EthicsGovernanceFragment extends Fragment {
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        RelativeLayout card = new RelativeLayout(requireContext());
        card.setBackgroundResource(R.drawable.bg_dark_glass_card);
        card.setPadding(40, 36, 40, 36);

        TextView icon = new TextView(requireContext());
        icon.setId(View.generateViewId());
        icon.setLayoutParams(new RelativeLayout.LayoutParams(110, 110));
        icon.setBackgroundResource(R.drawable.bg_mood_item_default);
        icon.setGravity(Gravity.CENTER);
        icon.setText("🛡️");
        icon.setTextSize(18f);
        card.addView(icon);

        LinearLayout textCol = new LinearLayout(requireContext());
        textCol.setOrientation(LinearLayout.VERTICAL);
        RelativeLayout.LayoutParams textParams = new RelativeLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        textParams.addRule(RelativeLayout.END_OF, icon.getId());
        textParams.addRule(RelativeLayout.CENTER_VERTICAL);
        textParams.setMarginStart(32);
        textCol.setLayoutParams(textParams);

        TextView badge = new TextView(requireContext());
        badge.setText("CONFIDENTIAL & SUPPORTIVE");
        badge.setTextColor(getResources().getColor(R.color.teal_bright, null));
        badge.setTextSize(10f);
        badge.setTypeface(null, Typeface.BOLD);

        TextView title = new TextView(requireContext());
        title.setText("Your Privacy Comes First");
        title.setTextColor(getResources().getColor(R.color.white, null));
        title.setTextSize(14f);
        title.setTypeface(null, Typeface.BOLD);
        title.setPadding(0, 4, 0, 4);

        TextView subtitle = new TextView(requireContext());
        subtitle.setText("Encrypted notes • Tap for a 3-min calm reset");
        subtitle.setTextColor(getResources().getColor(R.color.text_light_secondary, null));
        subtitle.setTextSize(11f);

        textCol.addView(badge);
        textCol.addView(title);
        textCol.addView(subtitle);
        card.addView(textCol);

        TextView arrow = new TextView(requireContext());
        RelativeLayout.LayoutParams arrowParams = new RelativeLayout.LayoutParams(84, 84);
        arrowParams.addRule(RelativeLayout.ALIGN_PARENT_END);
        arrowParams.addRule(RelativeLayout.CENTER_VERTICAL);
        arrow.setLayoutParams(arrowParams);
        arrow.setBackgroundResource(R.drawable.bg_mood_item_default);
        arrow.setGravity(Gravity.CENTER);
        arrow.setText("→");
        arrow.setTextColor(getResources().getColor(R.color.white, null));
        arrow.setTextSize(15f);
        card.addView(arrow);

        // Clickable Fragment -> Opens Guided Reset Activity
        card.setOnClickListener(v -> startActivity(new Intent(requireContext(), ResetActivity.class)));

        return card;
    }
}