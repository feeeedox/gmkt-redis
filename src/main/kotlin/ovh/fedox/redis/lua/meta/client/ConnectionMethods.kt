package ovh.fedox.redis.lua.meta.client

import gmod.util.LuaAsync
import gmod.util.LuaMetaTableBuilder
import ovh.fedox.redis.client.RedisClient
import ovh.fedox.redis.registry.PubSubRegistry
import ovh.fedox.redis.util.RedisPushers
import ovh.fedox.redis.util.getterMethod

internal fun LuaMetaTableBuilder<RedisClient>.connectionMethods(
    worker: LuaAsync,
    pubSubRegistry: PubSubRegistry
) {

    getterMethod("getHost", RedisPushers.STRING) {
        config.host
    }

    getterMethod("getPort", RedisPushers.INT) {
        config.port
    }

    getterMethod("isConnected", RedisPushers.BOOLEAN) {
        isConnected
    }

    method("disconnect") { client ->
        pubSubRegistry.clearClient(this, client)

        worker.execute {
            client.close()
        }

        0
    }
}