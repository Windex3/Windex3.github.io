package com.example.inventoryapp;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import android.content.Intent;
import android.database.sqlite.SQLiteException;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    //UI components
    private EditText usernameInput;
    private EditText passwordInput;
    private Button loginButton;
    private Button createAccountButton;

    //Database helper
    private DatabaseHelper databaseHelper;

    //Handles authentication operations on a background thread
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        //Connect Java variables to the XML components
        usernameInput = findViewById(R.id.editTextText3);
        passwordInput = findViewById(R.id.editTextTextPassword);
        loginButton = findViewById(R.id.button);
        createAccountButton = findViewById(R.id.button2);

        //Gives access to the SQLite database
        databaseHelper = new DatabaseHelper(this);

        //Login button
        loginButton.setOnClickListener(v -> {
            String username = usernameInput.getText().toString().trim();
            String password = passwordInput.getText().toString();

            if (!validateInputs()) {
                return;
            }

            setButtonsEnabled(false);

            //Performs authentication on a background thread
            executor.execute(() -> {
                try {
                    int userId = databaseHelper.checkUser(username, password);

                    //Returns to the UI thread to update the interface
                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        setButtonsEnabled(true);

                        if (userId > 0) {
                            Toast.makeText(this,
                                    "Login Successful",
                                    Toast.LENGTH_SHORT).show();

                            Intent intent = new Intent(
                                    MainActivity.this, InventoryActivity.class);

                            intent.putExtra("userId", userId);
                            startActivity(intent);
                        } else {
                            Toast.makeText(this,
                                    "Invalid username or password",
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                } catch (SQLiteException | IllegalStateException e) {
                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        setButtonsEnabled(true);

                        Toast.makeText(this,
                                "Unable to access database",
                                Toast.LENGTH_SHORT).show();
                    });
                }
            });
        });

        //Create Account button
        createAccountButton.setOnClickListener(v -> {
            String username = usernameInput.getText().toString().trim();
            String password = passwordInput.getText().toString();

            if (!validateInputs()) {
                return;
            }

            if (password.length() < 8) {
                passwordInput.setError("Password must be at least 8 characters");
                return;
            }

            setButtonsEnabled(false);

            //Performs account creation on a background thread
            executor.execute(() -> {
                try {
                    boolean accountCreated = databaseHelper.addUser(username, password);

                    //Returns to the UI thread to update the interface
                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        setButtonsEnabled(true);

                        if (accountCreated) {
                            Toast.makeText(this,
                                    "Account Created Successfully",
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(this,
                                    "Unable to create account, Username may already exist.",
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                } catch (SQLiteException | IllegalStateException e) {
                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        setButtonsEnabled(true);

                        Toast.makeText(this,
                                "Unable to access database",
                                Toast.LENGTH_SHORT).show();
                    });
                }
            });
        });
    }

    //Validates the username and password the user enters
    private boolean validateInputs() {
        String username = usernameInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        if (username.isEmpty()) {
            usernameInput.setError("Username is required");
            return false;
        }

        if (password.isEmpty()) {
            passwordInput.setError("Password is required");
            return false;
        }

        return true;
    }

    //Enables or disables authentication buttons
    private void setButtonsEnabled(boolean enabled) {
        loginButton.setEnabled(enabled);
        createAccountButton.setEnabled(enabled);
    }

    //Releases resources when the activity is destroyed
    @Override
    protected void onDestroy() {
        executor.execute(() -> databaseHelper.close());
        executor.shutdown();

        super.onDestroy();
    }
}