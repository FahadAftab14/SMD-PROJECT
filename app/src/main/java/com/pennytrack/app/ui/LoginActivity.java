package com.pennytrack.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.pennytrack.app.data.Repo;
import com.pennytrack.app.databinding.ActivityLoginBinding;
import com.pennytrack.app.util.Dialogs;

public class LoginActivity extends AppCompatActivity {
    private ActivityLoginBinding b;
    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        b.btnLogin.setOnClickListener(v -> login());
        b.tvRegister.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));
        b.tvForgot.setOnClickListener(v -> forgotPassword());
    }

    private void setBusy(boolean busy, String text) {
        b.btnLogin.setEnabled(!busy);
        b.btnLogin.setText(text);
    }

    private void login() {
        String email = b.etEmail.getText().toString().trim();
        String pass = b.etPassword.getText().toString();
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            b.etEmail.setError("Enter a valid email");
            return;
        }
        if (pass.isEmpty()) {
            b.etPassword.setError("Enter your password");
            return;
        }
        setBusy(true, "Signing in…");
        auth.signInWithEmailAndPassword(email, pass).addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                setBusy(false, "Log in");
                String msg = task.getException() != null ? task.getException().getMessage() : "Login failed";
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                return;
            }
            setBusy(true, "Syncing your data…");
            Repo repo = Repo.get(this);
            repo.sync.pull(this, repo, ok -> {
                if (isFinishing()) return;
                Intent i = new Intent(this, MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(i);
            });
        });
    }

    private void forgotPassword() {
        Dialogs.promptText(this, "Reset password",
                "We will email you a link to reset your password.", "Email",
                b.etEmail.getText().toString().trim(), email -> {
                    if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) return "Enter a valid email";
                    auth.sendPasswordResetEmail(email).addOnCompleteListener(t -> {
                        if (t.isSuccessful()) {
                            Toast.makeText(this, "Reset link sent to " + email, Toast.LENGTH_LONG).show();
                        } else {
                            String msg = t.getException() != null ? t.getException().getMessage() : "Could not send email";
                            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                        }
                    });
                    return null;
                });
    }
}
