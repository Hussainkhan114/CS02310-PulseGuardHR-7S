package com.example.pulseguardhr;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class SignUpActivity extends AppCompatActivity {
    private String selectedRole = "Employee";
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_up);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        TextView btnBack = findViewById(R.id.btnBackSignUp);
        TextView tabEmp = findViewById(R.id.tabEmployee);
        TextView tabMgr = findViewById(R.id.tabManager);
        TextView tvTeamLabel = findViewById(R.id.tvTeamFieldLabel);
        EditText etName = findViewById(R.id.etFullName);
        EditText etEmail = findViewById(R.id.etSignUpEmail);
        EditText etDept = findViewById(R.id.etDepartment);
        EditText etPass = findViewById(R.id.etSignUpPassword);
        EditText etMgrEmail = findViewById(R.id.etManagerEmail);
        EditText etJob = findViewById(R.id.etJobDesignation);
        Button btnRegister = findViewById(R.id.btnRegisterContinue);

        btnBack.setOnClickListener(v -> finish());

        tabEmp.setOnClickListener(v -> {
            selectedRole = "Employee";
            tabEmp.setBackgroundResource(R.drawable.bg_light_white_card);
            tabEmp.setTextColor(getColor(R.color.teal_primary));
            tabMgr.setBackground(null);
            tabMgr.setTextColor(getColor(R.color.text_dark_secondary));

            tvTeamLabel.setText("Team manager's email *");
            etMgrEmail.setText("");
            etMgrEmail.setHint("manager@company.com");
            etMgrEmail.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
            etJob.setHint("Product Designer");
        });

        tabMgr.setOnClickListener(v -> {
            selectedRole = "Manager";
            tabMgr.setBackgroundResource(R.drawable.bg_light_white_card);
            tabMgr.setTextColor(getColor(R.color.teal_primary));
            tabEmp.setBackground(null);
            tabEmp.setTextColor(getColor(R.color.text_dark_secondary));

            tvTeamLabel.setText("Team / Squad name *");
            etMgrEmail.setText("");
            etMgrEmail.setHint("Core Engineering Squad");
            etMgrEmail.setInputType(InputType.TYPE_CLASS_TEXT);
            etJob.setHint("Engineering Manager");
        });

        btnRegister.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String dept = etDept.getText().toString().trim();
            String pass = etPass.getText().toString().trim();
            String teamOrMgr = etMgrEmail.getText().toString().trim();
            String job = etJob.getText().toString().trim();

            if (TextUtils.isEmpty(name)) {
                etName.setError("Full name is required");
                etName.requestFocus();
                return;
            }
            if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etEmail.setError("Enter a valid work email");
                etEmail.requestFocus();
                return;
            }
            if (TextUtils.isEmpty(dept)) {
                etDept.setError("Department is required");
                etDept.requestFocus();
                return;
            }
            if (!isStrongPassword(pass)) {
                etPass.setError("Password must be 8+ chars with 1 Capital (A-Z), 1 Small (a-z) & 1 Number (0-9)");
                etPass.requestFocus();
                return;
            }
            if (TextUtils.isEmpty(teamOrMgr)) {
                etMgrEmail.setError(selectedRole.equals("Manager")
                        ? "Team / Squad name is required"
                        : "Team manager's email is required");
                etMgrEmail.requestFocus();
                return;
            }
            if (selectedRole.equals("Employee") && !Patterns.EMAIL_ADDRESS.matcher(teamOrMgr).matches()) {
                etMgrEmail.setError("Enter a valid manager email address");
                etMgrEmail.requestFocus();
                return;
            }
            if (TextUtils.isEmpty(job)) {
                etJob.setError("Job designation is required");
                etJob.requestFocus();
                return;
            }

            btnRegister.setEnabled(false);
            btnRegister.setText("Creating account...");

            mAuth.createUserWithEmailAndPassword(email, pass)
                    .addOnSuccessListener(authResult -> {
                        String uid = authResult.getUser().getUid();
                        Map<String, Object> userMap = new HashMap<>();
                        userMap.put("uid", uid);
                        userMap.put("fullName", name);
                        userMap.put("email", email);
                        userMap.put("role", selectedRole);
                        userMap.put("department", dept);
                        if (selectedRole.equals("Manager")) {
                            userMap.put("teamName", teamOrMgr);
                        } else {
                            userMap.put("managerEmail", teamOrMgr);
                        }
                        userMap.put("jobDesignation", job);
                        userMap.put("pulseScore", 84);
                        userMap.put("streakDays", 7);

                        db.collection("users").document(uid).set(userMap)
                                .addOnSuccessListener(unused -> {
                                    Toast.makeText(this, selectedRole + " account created!", Toast.LENGTH_SHORT).show();
                                    startActivity(new Intent(this, HomeActivity.class));
                                    finishAffinity();
                                });
                    })
                    .addOnFailureListener(e -> {
                        btnRegister.setEnabled(true);
                        btnRegister.setText("Register & Continue   →");
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        });
    }

    private boolean isStrongPassword(String password) {
        if (password.length() < 8) return false;
        boolean hasUpper = false, hasLower = false, hasDigit = false;
        for (char c : password.toCharArray()) {
            if (Character.isUpperCase(c)) hasUpper = true;
            else if (Character.isLowerCase(c)) hasLower = true;
            else if (Character.isDigit(c)) hasDigit = true;
        }
        return hasUpper && hasLower && hasDigit;
    }
}