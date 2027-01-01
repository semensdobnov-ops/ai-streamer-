package com.aistreamer.app

import android.os.Handler
import android.os.Looper
import io.github.jwdeveloper.tiktok.client.TikTokLive
import io.github.jwdeveloper.tiktok.live.LiveClient
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Receives public TikTok LIVE events through an unofficial reverse-engineered client.
 */
class TikTokLiveBridge(
    private val onStatus: (String) -> Unit,
    private val onComment: (String, String) -> Unit,
    private val onRose: (String) -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    @Volatile private var client: LiveClient? = null
    @Volatile private var executor: ExecutorService? = null

    fun connect(username: String) {
        if (executor != null) return
        val worker = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "TikTokLive-$username").apply { isDaemon = false }
        }
        executor = worker
        mainHandler.post { onStatus("Подключаемся к @$username…") }
        worker.execute {
            try {
                val connected = TikTokLive.newClient(username.removePrefix("@"))
                    .onConnected { _, _ ->
                        mainHandler.post { onStatus("Подключено к LIVE: @$username") }
                    }
                    .onComment { _, event ->
                        val user = event.getUser().getProfileName().ifBlank { event.getUser().getName() }
                        mainHandler.post { onComment(user, event.getText()) }
                    }
                    .onGift { _, event ->
                        if (event.getGift().getName().equals("Rose", true)) {
                            val user = event.getUser().getProfileName().ifBlank { event.getUser().getName() }
                            mainHandler.post { onRose(user) }
                        }
                    }
                    .onDisconnected { _, event ->
                        mainHandler.post { onStatus("LIVE отключён: ${event.getReason()}") }
                    }
                    .onError { _, event ->
                        val message = event.getException().getMessage() ?: "Неизвестная ошибка"
                        mainHandler.post { onStatus("Ошибка LIVE: $message") }
                    }
                    .buildAndConnect()
                client = connected
            } catch (error: Throwable) {
                val message = error.cause?.message ?: error.message ?: "Не удалось подключиться"
                mainHandler.post { onStatus("Ошибка LIVE: $message") }
            }
        }
    }

    fun disconnect() {
        try { client?.disconnect() } catch (_: Throwable) { }
        client = null
        executor?.shutdownNow()
        executor = null
        mainHandler.post { onStatus("Отключено") }
    }
}
