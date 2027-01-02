package ink.ptms.adyeshach.impl

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.ArrayDeque
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class StartupTasksTest {
    private val host = Any()
    private val external = Any()
    private val futures = ConcurrentHashMap<String, CompletableFuture<*>>()
    private val workers = ArrayDeque<Runnable>()
    private val tasks = StartupTasks(host, futures, workers::addLast)
    private val order = mutableListOf<String>()

    @Test
    fun repeatedHostLifecycleDoesNotLoadDescriptionsOrGenerateProxiesAgain() {
        val generate = tasks.register("generate", listOf("metadata")) { order += "generate" }
        val metadata = tasks.register("metadata", emptyList()) { order += "metadata" }
        val manager = tasks.register("manager", listOf("generate", "compat?")) { order += "manager" }
        repeat(5) {
            listOf(generate, metadata, manager).forEach { it(external) }
        }
        assertTrue(workers.isEmpty())
        generate(host)
        repeat(3) { metadata(host) }
        assertEquals(1, workers.size)
        workers.removeFirst().run()
        workers.removeFirst().run()
        assertEquals(listOf("metadata", "generate"), order)
        assertFalse(futures.getValue("manager").isDone)
        repeat(3) { manager(host) }
        workers.removeFirst().run()
        listOf(generate, metadata, manager).forEach { it(host) }
        assertEquals(listOf("metadata", "generate", "manager"), order)
        assertTrue(workers.isEmpty())
        assertTrue(futures.values.all { it.isDone && !it.isCompletedExceptionally })
    }

    @Test
    fun parallelArrivalSchedulesOneWorker() {
        val launch = tasks.register("metrics", emptyList()) { order += "metrics" }
        val pool = Executors.newFixedThreadPool(4)
        val gate = CountDownLatch(1)
        try {
            val calls = List(20) { pool.submit { gate.await(); launch(host) } }
            gate.countDown()
            calls.forEach { it.get(5, TimeUnit.SECONDS) }
        } finally {
            pool.shutdownNow()
        }
        assertEquals(1, workers.size)
        workers.removeFirst().run()
        assertEquals(listOf("metrics"), order)
    }

    @Test
    fun unloadReleasesOnlyOwnedReceiptsAndPreventsDelayedWork() {
        val externalReceipt = CompletableFuture<Unit>()
        futures["external"] = externalReceipt
        val later = tasks.register("manager", listOf("external")) { order += "manager" }
        val events = tasks.register("events", emptyList()) { order += "events" }
        later(host)
        events(host)
        tasks.close(external)
        assertEquals(3, futures.size)
        val receipt = futures.getValue("manager")
        tasks.close(host)
        assertTrue(receipt.isCancelled)
        assertEquals(setOf("external"), futures.keys)
        assertSame(externalReceipt, futures["external"])
        externalReceipt.complete(Unit)
        while (workers.isNotEmpty()) workers.removeFirst().run()
        assertTrue(order.isEmpty())
        assertThrows(IllegalStateException::class.java) { tasks.register("late", emptyList()) {} }
    }

    @Test
    fun registeredOptionalDependencyIsStillAwaitedAndCannotBeReplaced() {
        val upstream = CompletableFuture<Unit>()
        futures["upstream"] = upstream
        assertThrows(IllegalStateException::class.java) { tasks.register("upstream", emptyList()) {} }
        val launch = tasks.register("events", listOf("upstream?")) { order += "events" }
        launch(host)
        assertTrue(workers.isEmpty())
        upstream.complete(Unit)
        workers.removeFirst().run()
        assertEquals(listOf("events"), order)
        assertSame(upstream, futures["upstream"])
    }

    @Test
    fun missingHardDependencyFailsWithoutRunningDependent() {
        val launch = tasks.register("manager", listOf("required")) { order += "manager" }
        assertThrows(IllegalStateException::class.java) { launch(host) }
        assertTrue(futures.getValue("manager").isCompletedExceptionally)
        assertTrue(workers.isEmpty())
    }

    @Test
    fun failedTaskCannotRunDependentOrBeLaunchedAgain() {
        val first = tasks.register("metadata", emptyList()) { order += "metadata"; error("broken metadata") }
        val next = tasks.register("proxy", listOf("metadata")) { order += "proxy" }
        first(host)
        next(host)
        workers.removeFirst().run()
        first(host)
        next(host)
        assertTrue(workers.isEmpty())
        assertEquals(listOf("metadata"), order)
        assertTrue(futures.values.all { it.isCompletedExceptionally })
    }
}
