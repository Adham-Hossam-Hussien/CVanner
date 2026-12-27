package com.example.resumeats.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Codes that prove a CV or a check belongs to the visitor who made it. The visitor gets the code
 * once. Only its hash is stored, so the database doesn't give the codes away.
 */
public final class SecretCodes {

	private static final SecureRandom RANDOM = new SecureRandom();

	private SecretCodes() {
	}

	public static String create() {
		byte[] randomBytes = new byte[32];
		RANDOM.nextBytes(randomBytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
	}

	public static String hash(String code) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(digest.digest(code.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("SHA-256 algorithm not available", e);
		}
	}

	/** False when either one is missing, so a record without a code can't be used by anyone. */
	public static boolean matches(String code, String storedHash) {
		if (code == null || code.isBlank() || storedHash == null) {
			return false;
		}
		return MessageDigest.isEqual(hash(code).getBytes(StandardCharsets.UTF_8),
				storedHash.getBytes(StandardCharsets.UTF_8));
	}
}
