package com.example.inventoryapp;

import android.util.Base64;

import java.security.SecureRandom;
import java.security.MessageDigest;
import java.security.GeneralSecurityException;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class PasswordHelper {
    private static final int SALT_LENGTH = 16;
    private static final int HASH_LENGTH = 256;
    private static final int ITERATIONS = 600000;
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";

    //Generates a random salt for each user account
    public static String generateSalt() {
        SecureRandom random = new SecureRandom();

        byte[] salt = new byte[SALT_LENGTH];

        random.nextBytes(salt);

        return Base64.encodeToString(salt, Base64.NO_WRAP);
    }

    //Hashes a password using PBKDF2 and the users salt
    public static String hashPassword(String password, String salt) throws GeneralSecurityException {
        byte[] saltBytes = Base64.decode(salt, Base64.NO_WRAP);

        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), saltBytes, ITERATIONS, HASH_LENGTH);

        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);
            byte[] hash = factory.generateSecret(spec).getEncoded();
            return Base64.encodeToString(hash, Base64.NO_WRAP);
        } finally {
            spec.clearPassword();
        }
    }

    //Verifies the entered password against the stored password hash
    public static boolean verifyPassword(String password, String salt, String storedHash) throws GeneralSecurityException {
        String generateHash = hashPassword(password, salt);

        byte[] generatedHashBytes = Base64.decode(generateHash, Base64.NO_WRAP);
        byte[] storedHashBytes = Base64.decode(storedHash, Base64.NO_WRAP);

        return MessageDigest.isEqual(generatedHashBytes, storedHashBytes);
    }

}
