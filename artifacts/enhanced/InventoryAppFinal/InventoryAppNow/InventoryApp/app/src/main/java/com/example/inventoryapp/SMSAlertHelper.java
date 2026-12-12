package com.example.inventoryapp;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.telephony.SmsManager;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

public class SMSAlertHelper {
    public static void sendLowInventoryAlert(Context context, InventoryItem item, int userId) {
        //Checks that the user granted SMS permission
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        //Gets the saved phone number
        SharedPreferences preferences =
                context.getSharedPreferences(
                        "SMSSettings_" + userId,
                        Context.MODE_PRIVATE);

        String phoneNumber = preferences.getString("phoneNumber", "");

        //Doesn't send if there is no saved phone number
        if (phoneNumber.isEmpty()) {
            return;
        }

        String message =
                "Inventory Alert: " + item.getName()
                        + " has reached zero.";

        try {
            SmsManager smsManager = SmsManager.getDefault();

            smsManager.sendTextMessage(
                    phoneNumber,
                    null,
                    message,
                    null,
                    null);
        }catch(SecurityException | IllegalArgumentException | UnsupportedOperationException e) {
            Toast.makeText(context, "Unable to send SMS alert", Toast.LENGTH_SHORT).show();
        }
    }
}
