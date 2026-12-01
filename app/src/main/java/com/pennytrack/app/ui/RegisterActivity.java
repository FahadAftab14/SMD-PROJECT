package com.pennytrack.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.pennytrack.app.R;
import com.pennytrack.app.data.Repo;
import com.pennytrack.app.databinding.ActivityRegisterBinding;
import com.pennytrack.app.util.Prefs;

public class RegisterActivity extends AppCompatActivity {
    private ActivityRegisterBinding b;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        ArrayAdapter<String> g = new ArrayAdapter<>(this, R.layout.spinner_item,
                new String[]{"Male", "Female", "Other", "Prefer not to say"});
        g.setDropDownViewResource(R.layout.spinner_item);
        b.spGender.setAdapter(g);

        b.btnRegister.setOnClickListener(v -> register());
        b.tvLogin.setOnClickListener(v -> finish());
    }

    private void register() {
        final String name = b.etName.getText().toString().trim();
        final String email = b.etEmail.getText().toString().trim();
        final String ageStr = b.etAge.getText().toString().trim();
        final String account = b.etAccount.getText().toString().trim();
        String pass = b.etPassword.getText().toString();
        String confirm = b.etConfirm.getText().toString();

        if (name.isEmpty()) { b.etName.setError("Enter your name"); return; }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) { b.etEmail.setError("Enter a valid email"); return; }
        int age;
        try {
            age = Integer.parseInt(ageStr);
        } catch (Exception e) {
            b.etAge.setError("Enter your age");
            return;
        }
        if (age < 5 || age > 120) { b.etAge.setError("Enter a realistic age"); return; }
        if (account.isEmpty()) { b.etAccount.setError("Enter an account name"); return; }
        if (pass.length() < 6) { b.etPassword.setError("At least 6 characters"); return; }
        if (!pass.equals(confirm)) { b.etConfirm.setError("Passwords do not match"); return; }

        final String gender = String.valueOf(b.spGender.getSelectedItem());
        b.btnRegister.setEnabled(false);
        b.btnRegister.setText("Creating account…");

        FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, pass).addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                b.btnRegister.setEnabled(true);
                b.btnRegister.setText("Register");
                String msg = task.getException() != null ? task.getException().getMessage() : "Registration failed";
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                return;
            }
            FirebaseUser u = task.getResult().getUser();
            Prefs.saveProfile(this, u.getUid(), name, gender, String.valueOf(age), account, email);
            Repo repo = Repo.get(this);
            repo.sync.pushProfile(name, gender, String.valueOf(age), account, email);
            repo.pushAllToCloud();
            repo.refreshNotifications();
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
        });
    }
}
