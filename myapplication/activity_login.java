package com.example.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.firestore.FirebaseFirestore;

public class activity_login extends AppCompatActivity {

    private GoogleSignInClient mGoogleSignInClient;
    private final int RC_SIGN_IN = 100;
    private static final String TAG = "GoogleSignInDebug";

    private TextView tvNoAccount;
    private ProgressBar progressBar;
    private View btnGoogleSignIn;
    private View llButtonContent;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        btnGoogleSignIn = findViewById(R.id.btnGoogleSignIn);
        progressBar = findViewById(R.id.progressBar);
        llButtonContent = findViewById(R.id.llButtonContent);
        tvNoAccount = findViewById(R.id.tvNoAccount);

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();

        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);

        btnGoogleSignIn.setOnClickListener(v -> {
            showLoading(true);
            mGoogleSignInClient.signOut().addOnCompleteListener(task -> signIn());
        });

        tvNoAccount.setOnClickListener(v -> {
            Intent intent = new Intent(Settings.ACTION_ADD_ACCOUNT);
            intent.putExtra(Settings.EXTRA_ACCOUNT_TYPES, new String[]{"com.google"});
            try {
                startActivity(intent);
            } catch (Exception e) {
                Toast.makeText(this, "সেটিংস খোলা যাচ্ছে না", Toast.LENGTH_SHORT).show();
            }
        });
    }

    public void signIn() {
        Intent signInIntent = mGoogleSignInClient.getSignInIntent();
        if (signInIntent != null) {
            startActivityForResult(signInIntent, RC_SIGN_IN);
        } else {
            Log.e(TAG, "Intent is NULL!");
            showLoading(false);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == RC_SIGN_IN) {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                GoogleSignInAccount account = task.getResult(ApiException.class);
                if (account != null) {
                    firebaseAuthWithGoogle(account.getIdToken());
                }
            } catch (ApiException e) {
                showLoading(false);
                Log.e(TAG, "সাইন-ইন ব্যর্থ হয়েছে: " + e.getStatusCode());
                Toast.makeText(this, "সাইন-ইন ব্যর্থ হয়েছে", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void firebaseAuthWithGoogle(String idToken) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        FirebaseAuth.getInstance().signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
                        checkUserProfile(userId);
                    } else {
                        showLoading(false);
                        Toast.makeText(this, "ফায়ারবেস অথেন্টিকেশন ব্যর্থ হয়েছে", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void checkUserProfile(String userId) {
        FirebaseFirestore.getInstance().collection("users").document(userId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    showLoading(false);
                    if (documentSnapshot.exists()) {
                        String name = documentSnapshot.getString("name");
                        String phone = documentSnapshot.getString("phone");
                        String profilePicUrl = documentSnapshot.getString("profilePicUrl");
                        String email = FirebaseAuth.getInstance().getCurrentUser().getEmail();

                        saveAccountLocally(name, email, phone, profilePicUrl, userId);

                        Intent intent = new Intent(activity_login.this, User_list_Activity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    } else {
                        // 🌟 প্রোফাইল পূর্বে তৈরি করা না থাকলে প্রোফাইল সেটআপে যাবে
                        Intent intent = new Intent(activity_login.this, activity_profile_setup.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    }
                })
                .addOnFailureListener(e -> {
                    showLoading(false);
                    Toast.makeText(this, "চেক করতে সমস্যা হয়েছে", Toast.LENGTH_SHORT).show();
                });
    }

    private void saveAccountLocally(String name, String email, String phone, String profilePicUrl, String uid) {
        SharedPreferences sharedPreferences = getSharedPreferences("SavedAccounts", MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();

        String existingAccounts = sharedPreferences.getString("account_list", "");
        String newAccountData = email + "|" + name + "|" + phone + "|" + profilePicUrl + "|" + uid;

        if (!existingAccounts.contains(email)) {
            if (!existingAccounts.isEmpty()) {
                existingAccounts += ",," + newAccountData;
            } else {
                existingAccounts = newAccountData;
            }
            editor.putString("account_list", existingAccounts);
            editor.apply();
        }
    }

    private void showLoading(boolean isLoading) {
        if (isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            llButtonContent.setVisibility(View.INVISIBLE);
            btnGoogleSignIn.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            llButtonContent.setVisibility(View.VISIBLE);
            btnGoogleSignIn.setEnabled(true);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();

        // 🌟 সমাধান: চেক করুন ইউজার কি অ্যাকাউন্ট ম্যানেজার থেকে 'নতুন অ্যাকাউন্ট যোগ করুন' বাটন চেপে এসেছে?
        boolean isAddingNew = getIntent().getBooleanExtra("isAddingNew", false);

        // ১. চেক করুন ফায়ারবেসে কোনো ইউজার সাইন-ইন করা আছে কিনা
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();

            FirebaseFirestore.getInstance().collection("users").document(userId).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String name = documentSnapshot.getString("name");
                            String phone = documentSnapshot.getString("phone");
                            String profilePicUrl = documentSnapshot.getString("profilePicUrl");
                            String email = FirebaseAuth.getInstance().getCurrentUser().getEmail();

                            saveAccountLocally(name, email, phone, profilePicUrl, userId);

                            Intent intent = new Intent(activity_login.this, User_list_Activity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(intent);
                            finish();
                        } else {
                            Intent intent = new Intent(activity_login.this, activity_profile_setup.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(intent);
                            finish();
                        }
                    })
                    .addOnFailureListener(e -> {
                        FirebaseAuth.getInstance().signOut();
                        Toast.makeText(this, "নেটওয়ার্ক চেক করুন", Toast.LENGTH_SHORT).show();
                    });
            return;
        }

        // ২. যদি ফায়ারবেস লগইন না থাকে এবং ইউজার যদি নতুন অ্যাকাউন্ট যোগ করার বাটন চেপে না আসে, তবেই SharedPreferences চেক হবে
        if (!isAddingNew) {
            SharedPreferences sharedPreferences = getSharedPreferences("SavedAccounts", MODE_PRIVATE);
            String savedData = sharedPreferences.getString("account_list", "");

            if (!savedData.isEmpty()) {
                Intent intent = new Intent(activity_login.this, activity_account_manager.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }
        }
    }
}