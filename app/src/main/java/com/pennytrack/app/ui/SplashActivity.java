package com.pennytrack.app.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.pennytrack.app.R;
import com.pennytrack.app.data.Repo;

public class SplashActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        // Already logged in: refresh local data from the cloud, then open the app.
        Repo repo = Repo.get(this);
        repo.sync.pull(this, repo, ok -> {
            if (isFinishing()) return;
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
    }
}
