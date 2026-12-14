package com.example.data.security

import java.security.MessageDigest
import java.security.SecureRandom

object PasswordHasher {
  private val random = SecureRandom()

  fun hashPassword(plainPassword: String): String {
    val saltBytes = ByteArray(16)
    random.nextBytes(saltBytes)
    val saltHex = saltBytes.joinToString("") { "%02x".format(it) }
    val digestHex = sha256("$saltHex:$plainPassword")
    return "$saltHex:$digestHex"
  }

  fun verifyPassword(plainPassword: String, storedHash: String): Boolean {
    val parts = storedHash.split(":")
    if (parts.size != 2) return false
    val saltHex = parts[0]
    val expectedHash = parts[1]
    val actualHash = sha256("$saltHex:$plainPassword")
    return MessageDigest.isEqual(expectedHash.toByteArray(), actualHash.toByteArray())
  }

  fun generateTemporaryPassword(): String {
    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    return buildString {
      repeat(6) {
        append(chars[random.nextInt(chars.length)])
      }
    }
  }

  private fun sha256(input: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
  }
}
