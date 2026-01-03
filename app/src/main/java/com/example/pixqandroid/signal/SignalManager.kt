package com.example.pixqandroid.signal

import org.whispersystems.libsignal.SignalProtocolAddress
import org.whispersystems.libsignal.SessionCipher
import org.whispersystems.libsignal.SessionBuilder
import org.whispersystems.libsignal.state.PreKeyBundle
import org.whispersystems.libsignal.state.SignalProtocolStore
import org.whispersystems.libsignal.state.impl.InMemorySignalProtocolStore
import org.whispersystems.libsignal.IdentityKeyPair
import org.whispersystems.libsignal.util.KeyHelper
import org.whispersystems.libsignal.protocol.PreKeySignalMessage
import org.whispersystems.libsignal.protocol.SignalMessage
import android.util.Base64

/**
 * Thin wrapper around the Signal Java library that handles:
 *  - Identity + registration generation
 *  - Session creation from a PreKeyBundle (to be fetched from your backend)
 *  - Encrypting and decrypting messages for a given peer userId
 *
 * This does not talk to the network – it only does crypto.
 */
class SignalManager(
    private val userId: String
) {

    private val store: SignalProtocolStore

    init {
        // For MVP we keep everything in memory; you can hydrate this from persistent storage later.
        val identityKeyPair: IdentityKeyPair = KeyHelper.generateIdentityKeyPair()
        val registrationId: Int = KeyHelper.generateRegistrationId(false)
        store = InMemorySignalProtocolStore(identityKeyPair, registrationId)
    }

    /**
     * Public bundle you would upload to your backend so others can start a session with you.
     * In a full implementation you would also include signed & one-time prekeys here.
     */
    data class PublicBundle(
        val identityKeyPub: String
    )

    fun getPublicBundle(): PublicBundle {
        val pub = store.identityKeyPair.publicKey.serialize()
        return PublicBundle(identityKeyPub = Base64.encodeToString(pub, Base64.NO_WRAP))
    }

    /**
     * Process a PreKeyBundle received from your backend for the peer you want to talk to.
     */
    fun buildSessionWith(peerUserId: String, bundle: PreKeyBundle) {
        val address = SignalProtocolAddress(peerUserId, 1)
        val builder = SessionBuilder(store, address)
        builder.process(bundle)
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
        } catch (e: Exception) {
            val signalMessage = SignalMessage(ciphertext)
            val plaintextBytes = cipher.decrypt(signalMessage)
            String(plaintextBytes)
        }
    }
}
