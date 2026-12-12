package core.controller

import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.LinkedBlockingQueue
import kotlin.concurrent.thread

class ControllerThread {
    @Volatile var running: Boolean = false ; private set
    private val queue: LinkedBlockingQueue<() -> Unit> = LinkedBlockingQueue()
    private lateinit var thread: Thread

    fun start() {
        if (running) throw IllegalStateException("Controller thread already running")
        running = true
        thread = thread {
            threadLoop()
        }
    }

    fun stop() {
        if (!running) return
        thread.interrupt()
    }

    fun submit(task: () -> Unit) {
        queue.put(task)
    }

    private fun threadLoop() {
        try {
            while (running) {
                val task = queue.take()
                try { task() } catch (e: Exception) { e.printStackTrace() }

            }
        } catch(_: InterruptedException) {
            // stop
        } finally {
            running = false
        }

    }

}