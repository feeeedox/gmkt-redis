package ovh.fedox.redis

import gmod.ILua
import gmod.IModule
import gmod.util.LuaAsync
import gmod.util.LuaExport
import gmod.util.LuaMetaExport
import gmod.util.LuaRegistrations
import ovh.fedox.redis.client.RedisClientFactory
import ovh.fedox.redis.client.RedisClientRegistry
import ovh.fedox.redis.event.EventRegistry
import ovh.fedox.redis.lua.RedisLibrary
import ovh.fedox.redis.lua.meta.RedisClientMeta
import ovh.fedox.redis.registry.PubSubRegistry
import kotlin.time.Duration

class RedisModule : IModule {

    override val name = "gmkt-redis"
    override val moduleVersion = "0.0.0"

    private val registrations = LuaRegistrations("gmkt-redis")
    private val worker = LuaAsync("gmkt-redis-worker")
    private val registry = RedisClientRegistry()
    private val pubSubRegistry = PubSubRegistry()
    private val factory = RedisClientFactory(registry, pubSubRegistry)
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

        registrations.every(lua, "pubsub", Duration.ZERO) {
            pubSubRegistry.drain(this)
        }

        val meta = RedisClientMeta.register(lua, worker, events, pubSubRegistry)

        clientMeta = meta
        exports = RedisLibrary.register(lua, worker, factory, meta)
    }


    override fun unload(lua: ILua) {
        try {
            cleanup(
                { registrations.close(lua) },
                { exports?.close(lua) },
                { clientMeta?.close(lua) },
                { pubSubRegistry.clear(lua) },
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
                } else {
                    previous.addSuppressed(error)
                }
            }
        }

        failure?.let { throw it }
    }
}