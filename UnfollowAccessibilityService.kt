package com.example.unfollowall

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.os.Handler
import android.os.Looper

class UnfollowAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private val prefs by lazy { getSharedPreferences("unfollow", MODE_PRIVATE) }
    private var running = false
    private var awaitingConfirm = false
    private var actions = 0
    private var lastActionAt = 0L
    private val queue = ArrayDeque<String>()

    companion object {
        private const val ACTION_START = "com.example.unfollowall.START"
        fun start(context: Context, usernames: List<String>) {
            context.getSharedPreferences("unfollow", Context.MODE_PRIVATE).edit()
                .putStringSet("run_queue", usernames.toSet())
                .putBoolean("run_requested", true).apply()
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        if (prefs.getBoolean("run_requested", false)) arm()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!running) {
            if (prefs.getBoolean("run_requested", false)) arm() else return
        }
        if (event == null || rootInActiveWindow == null) return
        if (actions >= 10) {
            stopRun("Limite desta sessão atingido (10).")
            return
        }
        val root = rootInActiveWindow ?: return
        val now = System.currentTimeMillis()
        if (now - lastActionAt < 2200) return

        // Primeiro, confirmar o diálogo do Instagram.
        if (awaitingConfirm) {
            val confirm = findText(root, listOf("deixar de seguir", "unfollow"))
            if (confirm != null && confirm.isClickable) {
                confirm.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                awaitingConfirm = false
                actions++
                lastActionAt = now
                if (queue.isNotEmpty()) queue.removeFirst()
                updateNotificationText("Ações nesta sessão: $actions/10")
                return
            }
            return
        }

        // Só tenta agir na tela de lista "Seguindo". Não faz rolagem automática.
        val target = queue.firstOrNull() ?: run {
            stopRun("Lista concluída."); return
        }
        val usernameNode = findText(root, listOf(target))
        if (usernameNode != null) {
            val row = usernameNode.parent ?: usernameNode
            val button = findFollowingButton(row)
            if (button != null && button.isClickable) {
                button.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                awaitingConfirm = true
                lastActionAt = now
            }
        }
    }

    private fun arm() {
        val saved = prefs.getStringSet("run_queue", emptySet()) ?: emptySet()
        queue.clear()
        queue.addAll(saved.sorted())
        actions = 0
        awaitingConfirm = false
        running = queue.isNotEmpty()
        prefs.edit().putBoolean("run_requested", false).apply()
        updateNotificationText(if (running) "Automação armada. Abra a tela Seguindo." else "Nenhuma conta selecionada.")
    }

    private fun findFollowingButton(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val labels = listOf("seguindo", "following")
        if (node.isClickable && labels.any { node.text?.toString()?.trim()?.equals(it, true) == true ||
                    node.contentDescription?.toString()?.trim()?.equals(it, true) == true }) return node
        for (i in 0 until node.childCount) {
            val found = node.getChild(i)?.let { findFollowingButton(it) }
            if (found != null) return found
        }
        return null
    }

    private fun findText(root: AccessibilityNodeInfo, values: List<String>): AccessibilityNodeInfo? {
        val wanted = values.map { it.lowercase() }.toSet()
        fun walk(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
            val text = node.text?.toString()?.trim()?.lowercase()
            val desc = node.contentDescription?.toString()?.trim()?.lowercase()
            if (text in wanted || desc in wanted) return node
            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                val found = walk(child)
                if (found != null) return found
            }
            return null
        }
        return walk(root)
    }

    private fun updateNotificationText(message: String) {
        // O estado também fica visível na notificação/toast do app principal quando reaberto.
        prefs.edit().putString("last_status", message).apply()
    }

    private fun stopRun(message: String) {
        running = false
        awaitingConfirm = false
        queue.clear()
        prefs.edit().putBoolean("run_requested", false).putString("last_status", message).apply()
    }

    override fun onInterrupt() {
        stopRun("Automação interrompida pelo Android.")
    }
}
