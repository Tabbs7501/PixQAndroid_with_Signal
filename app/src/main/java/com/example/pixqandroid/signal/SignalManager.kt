package com.example.pixqandroid.signal

import android.content.Context
import android.util.Base64
import android.util.Log
import com.example.pixqandroid.data.firebase.FirebaseRepo
import org.whispersystems.libsignal.IdentityKeyPair
import org.whispersystems.libsignal.SessionBuilder
import org.whispersystems.libsignal.SessionCipher
import org.whispersystems.libsignal.SignalProtocolAddress
import org.whispersystems.libsignal.protocol.PreKeySignalMessage
import org.whispersystems.libsignal.protocol.SignalMessage
import org.whispersystems.libsignal.state.PreKeyBundle
import org.whispersystems.libsignal.state.SignalProtocolStore
import org.whispersystems.libsignal.state.impl.InMemorySignalProtocolStore
import org.whispersystems.libsignal.util.KeyHelper

/**
 * Signal Protocol manager with persistent key storage.
 * Keys are persisted via SignalStore (EncryptedSharedPreferences) and
 * prekey bundles are exchanged via Firebase.
 */
class SignalManager(
    private val userId: String,
    private val context: Context
) {
    companion object {
        private const val TAG = "SignalManager"
        private const val KEY_IDENTITY_KEY_PAIR = "signal_identity_key_pair"
        private const val KEY_REGISTRATION_ID = "signal_registration_id"
        private const val KEY_SIGNED_PREKEY = "signal_signed_prekey"
        private const val KEY_SIGNED_PREKEY_ID = "signal_signed_prekey_id"
    }

    private val signalStore = SignalStore(context)
    private val store: SignalProtocolStore

    init {
        val existingKeyPair = signalStore.getBytes(KEY_IDENTITY_KEY_PAIR)
        val existingRegId = signalStore.getInt(KEY_REGISTRATION_ID)

        val identityKeyPair: IdentityKeyPair
        val registrationId: Int

        if (existingKeyPair != null && existingRegId > 0) {
            // Restore from persistent storage
            identityKeyPair = IdentityKeyPair(existingKeyPair)
            registrationId = existingRegId
            Log.d(TAG, "Restored Signal keys from persistent storage")
        } else {
            // Generate new keys and persist
            identityKeyPair = KeyHelper.generateIdentityKeyPair()
            registrationId = KeyHelper.generateRegistrationId(false)

            signalStore.putBytes(KEY_IDENTITY_KEY_PAIR, identityKeyPair.serialize())
            signalStore.putInt(KEY_REGISTRATION_ID, registrationId)
            Log.d(TAG, "Generated and persisted new Signal keys")
        }

        store = InMemorySignalProtocolStore(identityKeyPair, registrationId)

        // Generate and persist signed prekey if not exists
        val existingSignedPreKey = signalStore.getBytes(KEY_SIGNED_PREKEY)
        if (existingSignedPreKey == null) {
            generateAndPersistSignedPreKey()
        }
    }

    private fun generateAndPersistSignedPreKey() {
        try {
            val signedPreKeys = KeyHelper.generateSignedPreKey(store.identityKeyPair, 1)
            store.storeSignedPreKey(signedPreKeys.id, signedPreKeys)
            signalStore.putBytes(KEY_SIGNED_PREKEY, signedPreKeys.serialize())
            signalStore.putInt(KEY_SIGNED_PREKEY_ID, signedPreKeys.id)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to generate signed prekey", e)
        }
    }

    data class PublicBundle(
        val identityKeyPub: String,
        val registrationId: Int,
        val signedPreKeyId: Int,
        val signedPreKeyPub: String,
        val signedPreKeySig: String
    )

    fun getPublicBundle(): PublicBundle {
        val pub = store.identityKeyPair.publicKey.serialize()
        val signedPreKeyId = signalStore.getInt(KEY_SIGNED_PREKEY_ID, 1)
        val signedPreKey = store.loadSignedPreKey(signedPreKeyId)

        return PublicBundle(
            identityKeyPub = Base64.encodeToString(pub, Base64.NO_WRAP),
            registrationId = signalStore.getInt(KEY_REGISTRATION_ID),
            signedPreKeyId = signedPreKeyId,
            signedPreKeyPub = Base64.encodeToString(signedPreKey.keyPair.publicKey.serialize(), Base64.NO_WRAP),
            signedPreKeySig = Base64.encodeToString(signedPreKey.signature, Base64.NO_WRAP)
        )
    }

    /**
     * Upload our prekey bundle to Firebase so others can start sessions with us.
     */
    fun uploadPreKeyBundle(onComplete: (Boolean) -> Unit = {}) {
        val bundle = getPublicBundle()
        val data = mapOf<String, Any>(
            "identityKeyPub" to bundle.identityKeyPub,
            "registrationId" to bundle.registrationId,
            "signedPreKeyId" to bundle.signedPreKeyId,
            "signedPreKeyPub" to bundle.signedPreKeyPub,
            "signedPreKeySig" to bundle.signedPreKeySig
        )
        FirebaseRepo.uploadPreKeyBundle(userId, data, onComplete)
    }

    /**
     * Process a PreKeyBundle received from Firebase for the peer.
     */
    fun buildSessionWith(peerUserId: String, bundle: PreKeyBundle) {
        val address = SignalProtocolAddress(peerUserId, 1)
        val builder = SessionBuilder(store, address)
        builder.process(bundle)
    }

    /**
     * Fetch a peer's prekey bundle from Firebase and build a session.
     */
    fun buildSessionFromFirebase(peerUserId: String, onComplete: (Boolean) -> Unit) {
        FirebaseRepo.fetchPreKeyBundle(peerUserId) { snap ->
            if (snap == null) {
                onComplete(false)
                return@fetchPreKeyBundle
            }
            try {
                val identityKeyPub = Base64.decode(
                    snap.child("identityKeyPub").getValue(String::class.java) ?: "",
                    Base64.NO_WRAP
                )
                val registrationId = snap.child("registrationId").getValue(Int::class.java) ?: 0
                val signedPreKeyId = snap.child("signedPreKeyId").getValue(Int::class.java) ?: 0
                val signedPreKeyPub = Base64.decode(
                    snap.child("signedPreKeyPub").getValue(String::class.java) ?: "",
                    Base64.NO_WRAP
                )
                val signedPreKeySig = Base64.decode(
                    snap.child("signedPreKeySig").getValue(String::class.java) ?: "",
                    Base64.NO_WRAP
                )

                val identityKey = org.whispersystems.libsignal.IdentityKey(identityKeyPub, 0)
                val ecPubKey = org.whispersystems.libsignal.ecc.Curve.decodePoint(signedPreKeyPub, 0)

                val bundle = PreKeyBundle(
                    registrationId, 1,
                    0, null, // no one-time prekey
                    signedPreKeyId, ecPubKey, signedPreKeySig,
                    identityKey
                )

                buildSessionWith(peerUserId, bundle)
                onComplete(true)
            } catch (e: Exception) {
                Log.e(TAG, "buildSessionFromFirebase failed", e)
                onComplete(false)
            }
        }
    }

    fun hasSession(peerUserId: String): Boolean {
        val address = SignalProtocolAddress(peerUserId, 1)
        return store.containsSession(address)
    }

    fun encrypt(peerUserId: String, plaintext: String): ByteArray {
        val address = SignalProtocolAddress(peerUserId, 1)
        val cipher = SessionCipher(store, address)
        val msg = cipher.encrypt(plaintext.toByteArray())
        return msg.serialize()
    }

    fun decrypt(peerUserId: String, ciphertext: ByteArray): String {
        val address = SignalProtocolAddress(peerUserId, 1)
        val cipher = SessionCipher(store, address)
        return try {
            val preKeyMessage = PreKeySignalMessage(ciphertext)
            val plaintextBytes = cipher.decrypt(preKeyMessage)
            String(plaintextBytes)
        } catch (_: Exception) {
            val signalMessage = SignalMessage(ciphertext)
            val plaintextBytes = cipher.decrypt(signalMessage)
            String(plaintextBytes)
        }
    }
}
