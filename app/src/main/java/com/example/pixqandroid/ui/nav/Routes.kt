package com.example.pixqandroid.ui.nav

import android.net.Uri

object Routes {
    const val AppLock = "app_lock"
    const val Landing = "landing"
    const val Login = "login"
    const val SignUp = "signup"
    const val Home = "home"
    const val Chat = "chat/{conversationId}?friendName={friendName}&friendUid={friendUid}&firebaseId={firebaseId}"
    const val Settings = "settings"
    const val PostComposer = "post_composer"
    const val FriendRequests = "friend_requests"
    const val DashComposer = "dash_composer/{convoId}"
    const val NewDash = "new_dash"

    fun chat(
        conversationId: Int,
        friendName: String = "",
        friendUid: String = "",
        firebaseId: String = ""
    ): String {
        val encodedName = Uri.encode(friendName)
        val encodedFriendUid = Uri.encode(friendUid)
        val encodedFirebaseId = Uri.encode(firebaseId)
        return "chat/$conversationId?friendName=$encodedName&friendUid=$encodedFriendUid&firebaseId=$encodedFirebaseId"
    }

    fun dashComposer(convoId: String): String {
        return "dash_composer/${Uri.encode(convoId)}"
    }
}
