package com.example.inventoryapp;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;
import android.content.SharedPreferences;
import android.widget.EditText;
import android.telephony.PhoneNumberUtils;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

public class SMSAlertsActivity extends AppCompatActivity {
    //UI components
    private Button enableSMSButton;
    private Button continueButton;

    private ActivityResultLauncher<String> requestPermissionLauncher;
    private EditText phoneNumberInput;
    private int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sms_alerts);

        //Retrieves the authenticated users ID
        userId = getIntent().getIntExtra("userId", -1);

        //Prevents access if a valid user ID was not provided
        if (userId <= 0) {
            Toast.makeText(this, "Invalid user session", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        //Connects to UI components
        enableSMSButton = findViewById(R.id.button8);
        continueButton = findViewById(R.id.button4);
        phoneNumberInput = findViewById(R.id.editTextPhone);

        //Displays the users previously saved phone number
        SharedPreferences preferences = getSharedPreferences("SMSSettings_" + userId, MODE_PRIVATE);

        phoneNumberInput.setText(preferences.getString("phoneNumber", ""));

        //Handles the result of the SMS permission request
        requestPermissionLauncher =
                registerForActivityResult(
                        new ActivityResultContracts.RequestPermission(),
                        isGranted -> {
                            if (isGranted) {
                                savePhoneNumber();

                                Toast.makeText(this,
                                        "SMS alerts enabled",
                                        Toast.LENGTH_SHORT).show();
                                finish();
                            } else {
                                Toast.makeText(this,
                                        "SMS permission denied",
                                        Toast.LENGTH_SHORT).show();
                                finish();
                            }
                        }
                );

        //Request permission when the user chooses to enable SMS alerts
        enableSMSButton.setOnClickListener(v -> {
            String phoneNumber = phoneNumberInput.getText().toString().trim();
            if (phoneNumber.isEmpty()) {
                Toast.makeText(this,
                        "Please enter a phone number",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            if (!PhoneNumberUtils.isGlobalPhoneNumber(phoneNumber)) {
                phoneNumberInput.setError("Please enter a valid phone number");
                return;
            }

            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.SEND_SMS)
            == PackageManager.PERMISSION_GRANTED) {
                savePhoneNumber();

                Toast.makeText(this,
                        "SMS alerts enabled",
                        Toast.LENGTH_SHORT).show();
                finish();
            } else {
                requestPermissionLauncher.launch(Manifest.permission.SEND_SMS);
            }
        });

        //Continue using the app without SMS
        continueButton.setOnClickListener(v -> {
            preferences.edit().remove("phoneNumber").apply();

            finish();
        });
    }

    //This method saves the users entered phone number
    private void savePhoneNumber() {
        String phoneNumber = phoneNumberInput.getText().toString().trim();

        SharedPreferences preferences = getSharedPreferences("SMSSettings_" + userId, MODE_PRIVATE);

        preferences.edit().putString("phoneNumber", phoneNumber).apply();
    }
}
