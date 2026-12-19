package app.marlboroadvance.mpvex.preferences

import android.util.Base64
import app.marlboroadvance.mpvex.preferences.preference.PreferenceStore
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Preferences for folder management & private hidden-folder vault
 */
class FoldersPreferences(
  preferenceStore: PreferenceStore,
) {
  // Set of folder paths that should be hidden from the folder list
  val blacklistedFolders = preferenceStore.getStringSet("blacklisted_folders", emptySet())

  // Salted SHA-256 hash of the optional Private Vault PIN
  val vaultPinHash = preferenceStore.getString("vault_pin_hash", "")
  val vaultPinSalt = preferenceStore.getString("vault_pin_salt", "")

  fun isVaultLocked(): Boolean = vaultPinHash.get().isNotBlank()

  fun setVaultPin(pin: String) {
    val salt = ByteArray(16)
    SecureRandom().nextBytes(salt)
    val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
    val hashB64 = hashPin(pin, salt)
    vaultPinSalt.set(saltB64)
    vaultPinHash.set(hashB64)
  }

  fun verifyVaultPin(pin: String): Boolean {
    val storedHash = vaultPinHash.get()
    val storedSalt = vaultPinSalt.get()
    if (storedHash.isBlank() || storedSalt.isBlank()) return true
    return try {
      val salt = Base64.decode(storedSalt, Base64.NO_WRAP)
      val expected = Base64.decode(storedHash, Base64.NO_WRAP)
      val actual = Base64.decode(hashPin(pin, salt), Base64.NO_WRAP)
      MessageDigest.isEqual(expected, actual)
    } catch (_: Exception) {
      false
    }
  }

  fun clearVaultPin() {
    vaultPinHash.set("")
    vaultPinSalt.set("")
  }

  private fun hashPin(pin: String, salt: ByteArray): String {
    val digest = MessageDigest.getInstance("SHA-256")
    digest.update(salt)
    val hashed = digest.digest(pin.toByteArray(Charsets.UTF_8))
    return Base64.encodeToString(hashed, Base64.NO_WRAP)
  }
}
