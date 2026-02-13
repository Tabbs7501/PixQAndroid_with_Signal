package com.example.pixqandroid.model

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.pixqandroid.data.AppPrefs

object PixQSettings {

    // ✅ NEW (additive)
    var nightModeEnabled by mutableStateOf(false)

    // ✅ APPEAR OFFLINE (existing)
    var appearOfflineEverywhere by mutableStateOf(false)

    // Existing: disappearing messages toggle (keep)
    var disappearingMessagesEnabled by mutableStateOf(false)

    // Notifications
    var notificationsEnabled by mutableStateOf(true)

    // App Lock
    var appLockEnabled by mutableStateOf(false)

    // Read Receipts
    var readReceiptsEnabled by mutableStateOf(true)

    // ✅ Dashboard visibility toggles
    var hideDashboardsEverywhere by mutableStateOf(false)

    private val hiddenDashboardsByChat = mutableStateMapOf<Int, Boolean>()

    // ✅ Used so Settings can offer "This chat" when opened from a chat screen
    var dashboardScopeChatId: Int? by mutableStateOf(null)

    // ── Notification badges (survives navigation) ──
    val unreadMsgCount = mutableStateMapOf<Int, Int>()
    val newDashCount = mutableStateMapOf<Int, Int>()
    private var badgesInitialized = false

    /**
     * Conversation IDs whose unread count was optimistically cleared locally
     * (e.g. user opened the chat). The Firebase listener should NOT overwrite
     * the local 0 until Firebase itself reports 0, confirming the cursor update
     * has propagated. Value = System.currentTimeMillis() when suppression began.
     */
    private val suppressedUnread = mutableMapOf<Int, Long>()

    /** Max time we suppress a stale Firebase count (safety valve). */
    private const val SUPPRESS_TIMEOUT_MS = 15_000L

    fun initBadgesIfNeeded(chatIds: List<Int>) {
        chatIds.forEach { id ->
            if (!unreadMsgCount.containsKey(id)) unreadMsgCount[id] = 0
            if (!newDashCount.containsKey(id)) newDashCount[id] = 0
        }
        badgesInitialized = true
    }

    fun clearBadgesForChat(conversationId: Int) {
        unreadMsgCount[conversationId] = 0
        newDashCount[conversationId] = 0
        suppressedUnread[conversationId] = System.currentTimeMillis()
    }

    /**
     * Called by the Firebase unread-count listener. Respects optimistic
     * suppression so stale counts don't flash on the home screen.
     * Returns true if the value was applied, false if suppressed.
     */
    fun applyFirebaseUnreadCount(conversationId: Int, count: Int): Boolean {
        val suppressedAt = suppressedUnread[conversationId]
        if (suppressedAt != null) {
            if (count == 0) {
                suppressedUnread.remove(conversationId)
                unreadMsgCount[conversationId] = 0
                return true
            }
            val elapsed = System.currentTimeMillis() - suppressedAt
            if (elapsed < SUPPRESS_TIMEOUT_MS) {
                return false
            }
            suppressedUnread.remove(conversationId)
        }
        unreadMsgCount[conversationId] = count
        return true
    }

    fun isDashboardsHiddenForChat(conversationId: Int): Boolean {
        return hiddenDashboardsByChat[conversationId] == true
    }

    fun setDashboardsHiddenForChat(conversationId: Int, hidden: Boolean, context: Context? = null) {
        if (hidden) hiddenDashboardsByChat[conversationId] = true
        else hiddenDashboardsByChat.remove(conversationId)
        context?.let { persistHiddenDashboards(it) }
    }

    fun loadHiddenDashboards(context: Context) {
        val ids = AppPrefs.getHiddenDashboardChatIds(context)
        hiddenDashboardsByChat.clear()
        ids.forEach { hiddenDashboardsByChat[it] = true }
    }

    private fun persistHiddenDashboards(context: Context) {
        val ids = hiddenDashboardsByChat.filterValues { it }.keys
        AppPrefs.setHiddenDashboardChatIds(context, ids)
    }
}
