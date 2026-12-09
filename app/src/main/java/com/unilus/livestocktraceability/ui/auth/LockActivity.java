package com.unilus.livestocktraceability.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.unilus.livestocktraceability.R;
import com.unilus.livestocktraceability.utils.security.AppLock;

/**
 * Full-screen gate shown while the app is locked. Uses the Android system
 * prompt, so the user can unlock with whatever they have set up on the device:
 * fingerprint / face, or the screen-lock PIN, pattern or password.
 */
public class LockActivity extends AppCompatActivity {
    private static final int AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_WEAK
            | BiometricManager.Authenticators.DEVICE_CREDENTIAL;

    private TextView tvMessage;
    private Button btnUnlock;
    private Button btnSecuritySettings;
    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;
    private boolean promptShowing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lock);

        tvMessage = findViewById(R.id.tvLockMessage);
        btnUnlock = findViewById(R.id.btnUnlock);
        btnSecuritySettings = findViewById(R.id.btnSecuritySettings);

        // Back must not bypass the lock — send the app to the background instead.
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                moveTaskToBack(true);
            }
        });

        biometricPrompt = new BiometricPrompt(this, ContextCompat.getMainExecutor(this),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                        promptShowing = false;
                        AppLock.get().unlock();
                        finish();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, CharSequence errString) {
                        promptShowing = false;
                        tvMessage.setText(errString);
                        btnUnlock.setVisibility(View.VISIBLE);
                    }
                });

        promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.unlock_prompt_title))
                .setSubtitle(getString(R.string.unlock_prompt_subtitle))
                .setAllowedAuthenticators(AUTHENTICATORS)
                .build();

        btnUnlock.setOnClickListener(v -> startAuthentication());
        btnSecuritySettings.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_SECURITY_SETTINGS)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!AppLock.get().isLocked()) {
            finish();
            return;
        }
        startAuthentication();
    }

    private void startAuthentication() {
        if (promptShowing) {
            return;
        }
        int status = BiometricManager.from(this).canAuthenticate(AUTHENTICATORS);
        switch (status) {
            case BiometricManager.BIOMETRIC_SUCCESS:
                btnSecuritySettings.setVisibility(View.GONE);
                tvMessage.setText(R.string.lock_subtitle);
                promptShowing = true;
                biometricPrompt.authenticate(promptInfo);
                break;
            case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
                // No screen lock / fingerprint set up: we refuse to open rather than run unprotected.
                tvMessage.setText("This app is protected by your device lock. "
                        + "Set a screen-lock PIN, pattern or fingerprint in Settings, then come back.");
                btnSecuritySettings.setVisibility(View.VISIBLE);
                btnUnlock.setVisibility(View.VISIBLE);
                break;
            case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
            case BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE:
            default:
                tvMessage.setText("Device authentication isn't available right now. "
                        + "Check your screen-lock settings and try again.");
                btnSecuritySettings.setVisibility(View.VISIBLE);
                btnUnlock.setVisibility(View.VISIBLE);
                break;
        }
    }
}
