package com.example.myapplication;

import android.app.ProgressDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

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

import java.util.ArrayList;
import java.util.List;

public class activity_account_manager extends AppCompatActivity implements AccountAdapter.OnAccountClickListener {

    private RecyclerView rvAccountList;
    private ImageView btnCross;
    private LinearLayout btnAddAccount;
    private List<AccountModel> accountList = new ArrayList<>();

    private GoogleSignInClient mGoogleSignInClient;
    private ProgressDialog progressDialog;

    private final int RC_SWITCH_ACCOUNT = 110;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_account_manager);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        rvAccountList = findViewById(R.id.rvAccountList);
        btnCross = findViewById(R.id.btnCross);
        btnAddAccount = findViewById(R.id.btnAddAccount);

        progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("অ্যাকাউন্ট পরিবর্তন করা হচ্ছে...");
        progressDialog.setCancelable(false);

        btnCross.setOnClickListener(v -> finish());

        btnAddAccount.setOnClickListener(v -> {
            Intent intent = new Intent(activity_account_manager.this, activity_login.class);
            intent.putExtra("isAddingNew", true);
            startActivity(intent);
        });

        loadAccounts();
    }

    private void loadAccounts() {
        accountList.clear();
        SharedPreferences sharedPreferences = getSharedPreferences("SavedAccounts", MODE_PRIVATE);
        String savedData = sharedPreferences.getString("account_list", "");

        if (!savedData.isEmpty()) {
            String[] accounts = savedData.split(",,");
            for (String accountStr : accounts) {
                String[] details = accountStr.split("\\|");
                if (details.length >= 5) {
                    AccountModel model = new AccountModel(details[1], details[2], details[3], details[0], details[4]);
                    accountList.add(model);
                }
            }
        }

        AccountAdapter adapter = new AccountAdapter(this, accountList, this);
        rvAccountList.setLayoutManager(new LinearLayoutManager(this));
        rvAccountList.setAdapter(adapter);
    }

    @Override
    public void onAccountClick(AccountModel account) {
        progressDialog.show();

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .setAccountName(account.getEmail())
                .build();

        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);
        attemptDirectSignIn(account.getEmail());
    }

    private void attemptDirectSignIn(String email) {
        mGoogleSignInClient.silentSignIn().addOnCompleteListener(this, task -> {
            if (task.isSuccessful()) {
                GoogleSignInAccount googleAccount = task.getResult();
                if (googleAccount != null && googleAccount.getEmail().equalsIgnoreCase(email)) {
                    firebaseAuthWithGoogle(googleAccount.getIdToken());
                } else {
                    openGoogleChooserOnScreen();
                }
            } else {
                openGoogleChooserOnScreen();
            }
        });
    }

    private void openGoogleChooserOnScreen() {
        mGoogleSignInClient.signOut().addOnCompleteListener(task -> {
            if (progressDialog.isShowing()) {
                progressDialog.dismiss();
            }
            Intent signInIntent = mGoogleSignInClient.getSignInIntent();
            startActivityForResult(signInIntent, RC_SWITCH_ACCOUNT);
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == RC_SWITCH_ACCOUNT) {
            progressDialog.setMessage("লগইন করা হচ্ছে...");
            progressDialog.show();

            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                GoogleSignInAccount account = task.getResult(ApiException.class);
                if (account != null) {
                    firebaseAuthWithGoogle(account.getIdToken());
                }
            } catch (ApiException e) {
                if (progressDialog.isShowing()) {
                    progressDialog.dismiss();
                }
                Toast.makeText(this, "কোনো অ্যাকাউন্ট সিলেক্ট করা হয়নি", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void firebaseAuthWithGoogle(String idToken) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        FirebaseAuth.getInstance().signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
                        // 🌟 গুরুত্বপূর্ণ কন্ডিশন: অ্যাকাউন্ট ম্যানেজারের মাধ্যমে লগইন করার পরও ফায়ারস্টোর প্রোফাইল ভেরিফাই করা হচ্ছে
                        checkUserProfileAndRedirect(userId);
                    } else {
                        if (progressDialog.isShowing()) {
                            progressDialog.dismiss();
                        }
                        Toast.makeText(this, "ফায়ারবেস কানেকশন ব্যর্থ হয়েছে", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void checkUserProfileAndRedirect(String userId) {
        FirebaseFirestore.getInstance().collection("users").document(userId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (progressDialog.isShowing()) {
                        progressDialog.dismiss();
                    }
                    if (documentSnapshot.exists()) {
                        // প্রোফাইল থাকলে সরাসরি চ্যাট বা ইউজার লিস্ট পেজে রিডাইরেক্ট
                        Intent intent = new Intent(activity_account_manager.this, User_list_Activity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    } else {
                        // ডাটাবেজে প্রোফাইল না থাকলে ফোর্স প্রোফাইল সেটআপ পেজে রিডাইরেক্ট
                        Intent intent = new Intent(activity_account_manager.this, activity_profile_setup.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    }
                })
                .addOnFailureListener(e -> {
                    if (progressDialog.isShowing()) {
                        progressDialog.dismiss();
                    }
                    FirebaseAuth.getInstance().signOut();
                    Toast.makeText(this, "সার্ভার ত্রুটি! আবার চেষ্টা করুন।", Toast.LENGTH_SHORT).show();
                });
    }
}