package ovh.fedox.redis

import gmod.ILua
import gmod.IModule
import gmod.util.LuaAsync
import gmod.util.LuaExport
import gmod.util.LuaMetaExport
import ovh.fedox.redis.client.RedisClientFactory
import ovh.fedox.redis.client.RedisClientRegistry
import ovh.fedox.redis.event.EventRegistry
import ovh.fedox.redis.lua.RedisLibrary
import ovh.fedox.redis.lua.meta.RedisClientMeta

class RedisModule : IModule {

    override val name = "gmkt-redis"
    override val moduleVersion = "1.0.0"

    private val worker = LuaAsync("gmkt-redis-worker")
    private val registry = RedisClientRegistry()
    private val factory = RedisClientFactory(registry)
    private val events = EventRegistry()

    private var exports: LuaExport? = null
    private var clientMeta: LuaMetaExport? = null
    private var workerInstalled = false

    override fun load(
        lua: ILua,
        isServerside: Boolean,
        isMultithreaded: Boolean
    ) {
        worker.install(lua)
        workerInstalled = true

        val meta = RedisClientMeta.register(lua, worker, events)

        clientMeta = meta
        exports = RedisLibrary.register(lua, worker, factory, meta)
    }

    override fun unload(lua: ILua) {
        try {
            cleanup(
                { exports?.close(lua) },
                { clientMeta?.close(lua) },
                { events.clear(lua) },
                {
                    if (workerInstalled) {
                        worker.execute(registry::closeAll)
                    }
                },
                { worker.close(lua) }
            )
        } finally {
            exports = null
            clientMeta = null
            workerInstalled = false
        }
    }

    private fun cleanup(vararg steps: () -> Unit) {
        var failure: Throwable? = null

        for (step in steps) {
            try {
                step()
            } catch (error: Throwable) {
                val previous = failure

                if (previous == null) {
                    failure = error
                } else if (previous !== error) {
                    previous.addSuppressed(error)
                }
            }
        }

        failure?.let { throw it }
    }

}
