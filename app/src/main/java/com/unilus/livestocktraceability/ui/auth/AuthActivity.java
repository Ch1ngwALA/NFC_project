package com.unilus.livestocktraceability.ui.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FirebaseFirestore;
import com.unilus.livestocktraceability.R;
import com.unilus.livestocktraceability.utils.auth.AccountManager;
import com.unilus.livestocktraceability.utils.sync.SyncManager;
import com.unilus.livestocktraceability.utils.ValidationUtils;

import java.util.HashMap;
import java.util.Map;

/**
 * Cloud account screen. Sign-in is only needed for cloud sync — the app itself
 * is protected by the device lock and works fully offline without an account.
 */
public class AuthActivity extends AppCompatActivity {
    private View signedOutGroup, signedInGroup;
    private TextInputLayout tilName, tilEmail, tilPassword, tilPhone, tilAccountPhone;
    private TextInputEditText etName, etEmail, etPassword, etPhone, etAccountPhone;
    private MaterialButton btnSubmit, btnToggle, btnForgot, btnSignOut, btnSyncNow;
    private TextView tvHeading, tvSignedInAs;
    private boolean createMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth);

        Toolbar toolbar = findViewById(R.id.toolbarAuth);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Cloud account");
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        signedOutGroup = findViewById(R.id.signedOutGroup);
        signedInGroup = findViewById(R.id.signedInGroup);
        tilName = findViewById(R.id.tilName);
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        tilPhone = findViewById(R.id.tilPhone);
        tilAccountPhone = findViewById(R.id.tilAccountPhone);
        etPhone = findViewById(R.id.etAuthPhone);
        etAccountPhone = findViewById(R.id.etAccountPhone);
        etAccountPhone.setText(AccountManager.getPhone(this));
        findViewById(R.id.btnSavePhone).setOnClickListener(v -> savePhone());
        etName = findViewById(R.id.etAuthName);
        etEmail = findViewById(R.id.etAuthEmail);
        etPassword = findViewById(R.id.etAuthPassword);
        btnSubmit = findViewById(R.id.btnAuthSubmit);
        btnToggle = findViewById(R.id.btnAuthToggle);
        btnForgot = findViewById(R.id.btnAuthForgot);
        btnSignOut = findViewById(R.id.btnSignOut);
        btnSyncNow = findViewById(R.id.btnSyncNowAccount);
        tvHeading = findViewById(R.id.tvAuthHeading);
        tvSignedInAs = findViewById(R.id.tvSignedInAs);

        btnSubmit.setOnClickListener(v -> submit());
        btnToggle.setOnClickListener(v -> {
            createMode = !createMode;
            render();
        });
        btnForgot.setOnClickListener(v -> sendReset());
        btnSignOut.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            Toast.makeText(this, "Signed out. Your data stays on this device.", Toast.LENGTH_SHORT).show();
            render();
        });
        btnSyncNow.setOnClickListener(v -> {
            SyncManager.requestSync(getApplicationContext());
            Toast.makeText(this, "Sync started", Toast.LENGTH_SHORT).show();
            finish();
        });

        render();
    }

    private void render() {
        boolean signedIn = AccountManager.isSignedIn();
        signedInGroup.setVisibility(signedIn ? View.VISIBLE : View.GONE);
        signedOutGroup.setVisibility(signedIn ? View.GONE : View.VISIBLE);
        if (signedIn) {
            FirebaseUser u = AccountManager.currentUser();
            tvSignedInAs.setText(u.getEmail());
            return;
        }
        tilName.setVisibility(createMode ? View.VISIBLE : View.GONE);
        tilPhone.setVisibility(createMode ? View.VISIBLE : View.GONE);
        btnForgot.setVisibility(createMode ? View.GONE : View.VISIBLE);
        tvHeading.setText(createMode ? "Create your account" : "Sign in to sync");
        btnSubmit.setText(createMode ? "Create account" : "Sign in");
        btnToggle.setText(createMode ? "I already have an account" : "New here? Create an account");
    }

    private void submit() {
        tilName.setError(null);
        tilPhone.setError(null);
        tilEmail.setError(null);
        tilPassword.setError(null);

        String email = text(etEmail);
        String password = text(etPassword);
        String name = ValidationUtils.sanitizeInput(text(etName));

        if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError("Enter a valid email address");
            return;
        }
        if (password.length() < 6) {
            tilPassword.setError("Password must be at least 6 characters");
            return;
        }
        if (createMode && name.isEmpty()) {
            tilName.setError("Enter your name");
            return;
        }
        String phone = text(etPhone).replaceAll("[\\s-]", "");
        if (createMode && !phone.isEmpty() && !ValidationUtils.isValidPhoneNumber(phone)) {
            tilPhone.setError("Use a Zambian number like 0977123456 or +260977123456");
            return;
        }
        final String newPhone = createMode ? phone : "";

        setBusy(true);
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (createMode) {
            auth.createUserWithEmailAndPassword(email, password)
                    .addOnSuccessListener(result -> {
                        FirebaseUser user = result.getUser();
                        if (user != null) {
                            user.updateProfile(new UserProfileChangeRequest.Builder().setDisplayName(name).build());
                            saveUserProfile(user, name);
                        }
                        if (!newPhone.isEmpty()) {
                            AccountManager.setPhone(this, newPhone);
                        }
                        onSignedIn();
                    })
                    .addOnFailureListener(this::onAuthFailed);
        } else {
            auth.signInWithEmailAndPassword(email, password)
                    .addOnSuccessListener(result -> onSignedIn())
                    .addOnFailureListener(this::onAuthFailed);
        }
    }

    /** Best-effort /users/{uid} profile document (see firestore.rules). */
    private void saveUserProfile(FirebaseUser user, String name) {
        Map<String, Object> profile = new HashMap<>();
        profile.put("userId", user.getUid());
        profile.put("name", name);
        profile.put("role", "farmer");
        profile.put("registrationDate", System.currentTimeMillis());
        FirebaseFirestore.getInstance().collection("users").document(user.getUid()).set(profile);
    }

    private void onSignedIn() {
        setBusy(false);
        SyncManager.requestSync(getApplicationContext());
        Toast.makeText(this, "Signed in — syncing your data", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void onAuthFailed(Exception e) {
        setBusy(false);
        String msg;
        if (e instanceof FirebaseNetworkException) {
            msg = "No internet connection. You can keep working offline and sign in later.";
        } else if (e instanceof FirebaseAuthException) {
            switch (((FirebaseAuthException) e).getErrorCode()) {
                case "ERROR_INVALID_EMAIL":
                    msg = "That email address looks invalid.";
                    break;
                case "ERROR_WRONG_PASSWORD":
                case "ERROR_INVALID_CREDENTIAL":
                case "ERROR_USER_NOT_FOUND":
                    msg = "Incorrect email or password.";
                    break;
                case "ERROR_EMAIL_ALREADY_IN_USE":
                    msg = "An account with this email already exists. Try signing in.";
                    break;
                case "ERROR_WEAK_PASSWORD":
                    msg = "Choose a stronger password.";
                    break;
                case "ERROR_OPERATION_NOT_ALLOWED":
                    msg = "Email/password sign-in isn't enabled for this Firebase project.";
                    break;
                case "ERROR_USER_DISABLED":
                    msg = "This account has been disabled.";
                    break;
                default:
                    msg = e.getMessage();
            }
        } else {
            msg = e.getMessage() != null ? e.getMessage() : "Something went wrong. Please try again.";
        }
        tilPassword.setError(msg);
    }

    private void savePhone() {
        tilAccountPhone.setError(null);
        String phone = text(etAccountPhone).replaceAll("[\\s-]", "");
        if (!phone.isEmpty() && !ValidationUtils.isValidPhoneNumber(phone)) {
            tilAccountPhone.setError("Use a Zambian number like 0977123456 or +260977123456");
            return;
        }
        AccountManager.setPhone(this, phone);
        Toast.makeText(this, phone.isEmpty() ? "Phone number removed" : "Phone number saved", Toast.LENGTH_SHORT).show();
    }

    private void sendReset() {
        String email = text(etEmail);
        if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError("Enter your email above first");
            return;
        }
        FirebaseAuth.getInstance().sendPasswordResetEmail(email)
                .addOnSuccessListener(v -> Toast.makeText(this, "Password reset email sent", Toast.LENGTH_LONG).show())
                .addOnFailureListener(this::onAuthFailed);
    }

    private void setBusy(boolean busy) {
        btnSubmit.setEnabled(!busy);
        btnToggle.setEnabled(!busy);
    }

    private static String text(TextInputEditText f) {
        return f.getText() != null ? f.getText().toString().trim() : "";
    }
}
