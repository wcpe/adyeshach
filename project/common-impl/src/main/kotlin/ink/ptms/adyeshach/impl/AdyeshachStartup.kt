package ink.ptms.adyeshach.impl

import taboolib.common.LifeCycle
import taboolib.common.TabooLibContext
import taboolib.common.platform.function.registerLifeCycleTask
import taboolib.platform.bukkit.ParallelSystem
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicBoolean

/** 仅交换完成凭证。执行体不进入共享框架的 ParallelSystem.localTaskMap。 */
object AdyeshachStartup {
    private val owner = TabooLibContext.current()
    private val tasks = StartupTasks(owner, ParallelSystem.globalTaskMap, Executor { command ->
        ParallelSystem.executorService.execute {
            val previous = TabooLibContext.bind(owner)
            try {
                command.run()
            } finally {
                TabooLibContext.unbind(previous)
            }
        }
    })

    init {
        registerLifeCycleTask(LifeCycle.DISABLE, -1) { tasks.close(TabooLibContext.current()) }
    }

    fun schedule(
        id: String,
        dependOn: List<String> = emptyList(),
        runOn: LifeCycle = LifeCycle.ENABLE,
        block: () -> Unit,
    ) {
        check(TabooLibContext.current() === owner) { "Adyeshach 任务注册来自其它宿主：$id" }
        val launch = tasks.register(id, dependOn, block)
        registerLifeCycleTask(runOn) { launch(TabooLibContext.current()) }
    }
}

/** 每个宿主只调度一次。允许晚于使用方注册依赖，直到所属阶段到达时才解析完成凭证。 */
internal class StartupTasks(
    private val owner: Any,
    private val completions: MutableMap<String, CompletableFuture<*>>,
    private val executor: Executor,
) {
    private val owned = mutableMapOf<String, CompletableFuture<Unit>>()
    private var closed = false

    @Synchronized
    fun register(id: String, dependOn: List<String>, block: () -> Unit): (Any) -> Unit {
        check(!closed) { "Adyeshach 已停用" }
        val done = CompletableFuture<Unit>()
        check(completions.putIfAbsent(id, done) == null) { "重复的启动任务：$id" }
        owned[id] = done
        val started = AtomicBoolean()
        return { host ->
            if (host === owner && !done.isDone && started.compareAndSet(false, true)) {
                try {
                    val dependencies = dependOn.mapNotNull { name ->
                        val task = completions[name.removeSuffix("?")]
                        check(task != null || name.endsWith('?')) { "启动任务 $id 缺少依赖：$name" }
                        task
                    }
                    CompletableFuture.allOf(*dependencies.toTypedArray()).thenRunAsync({
                        if (!done.isDone) block()
                    }, executor).whenComplete { _, failure ->
                        if (failure == null) done.complete(Unit)
                        else if (done.completeExceptionally(failure)) failure.printStackTrace()
                    }
                } catch (failure: Throwable) {
                    done.completeExceptionally(failure)
                    throw failure
                }
            }
        }
    }

    @Synchronized
    fun close(host: Any) {
        if (host !== owner || closed) return
        closed = true
        owned.forEach { (id, done) ->
            done.cancel(false)
            completions.remove(id, done)
        }
        owned.clear()
    }
}
