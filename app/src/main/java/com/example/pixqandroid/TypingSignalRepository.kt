package com.example.pixqandroid

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class TypingSignalRepository {

    // /typing/{conversationId}/{userId} = true
    private val typingRoot = FirebaseDatabase.getInstance().getReference("typing")

    fun setTyping(
        conversationId: String,
        userId: String,
        isTyping: Boolean
    ) {
        val ref = typingRoot.child(conversationId).child(userId)

        if (isTyping) {
            ref.setValue(true)
            ref.onDisconnect().removeValue()
        } else {
            ref.removeValue()
        }
    }

    fun listenForTyping(
        conversationId: String,
        onUpdate: (Set<String>) -> Unit,
        onError: (DatabaseError) -> Unit = {}
    ): ValueEventListener {
        val ref = typingRoot.child(conversationId)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val typingUsers = snapshot.children.mapNotNull { it.key }.toSet()
                onUpdate(typingUsers)
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error)
            }
        }

        ref.addValueEventListener(listener)
        return listener
    }

    fun stopListeningForTyping(
        conversationId: String,
        listener: ValueEventListener
    ) {
        typingRoot.child(conversationId).removeEventListener(listener)
    }
}
