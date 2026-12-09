package com.unilus.livestocktraceability.utils.auth;

import android.content.Context;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/** Thin helper around the Firebase cloud account (used for syncing only). */
public final class AccountManager {
    private AccountManager() {
    }

    public static FirebaseUser currentUser() {
        return FirebaseAuth.getInstance().getCurrentUser();
    }

    public static boolean isSignedIn() {
        return currentUser() != null;
    }

    /** The Firebase uid, or null when not signed in. */
    public static String uid() {
        FirebaseUser u = currentUser();
        return u != null ? u.getUid() : null;
    }

    /** Display name if set, otherwise the part of the email before the @. */
    public static String displayName() {
        FirebaseUser u = currentUser();
        if (u == null) {
            return null;
        }
        if (u.getDisplayName() != null && !u.getDisplayName().trim().isEmpty()) {
            return u.getDisplayName();
        }
        String email = u.getEmail();
        return email != null && email.contains("@") ? email.substring(0, email.indexOf('@')) : email;
    }

    private static final String PREFS = "account_prefs";
    private static final String KEY_PHONE = "phone";

    /** The user's own phone number, remembered on the device so forms can be pre-filled (may be empty). */
    public static String getPhone(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_PHONE, "");
    }

    /** Saves locally (works offline) and, if signed in, to the cloud profile as best effort. */
    public static void setPhone(Context context, String phone) {
        context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_PHONE, phone).apply();
        String uid = uid();
        if (uid != null) {
            java.util.Map<String, Object> data = new java.util.HashMap<>();
            data.put("userId", uid);
            data.put("phoneNumber", phone);
            com.google.firebase.firestore.FirebaseFirestore.getInstance().collection("users").document(uid)
                    .set(data, com.google.firebase.firestore.SetOptions.merge());
        }
    }
}
