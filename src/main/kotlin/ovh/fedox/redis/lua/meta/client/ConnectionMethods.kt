package ovh.fedox.redis.lua.meta.client

import gmod.util.LuaAsync
import gmod.util.LuaMetaTableBuilder
import ovh.fedox.redis.client.RedisClient
import ovh.fedox.redis.registry.PubSubRegistry

internal fun LuaMetaTableBuilder<RedisClient>.connectionMethods(
    worker: LuaAsync,
    pubSubRegistry: PubSubRegistry
) {

    method("getHost") { client ->
        pushString(client.config.host)
        1
    }

    method("getPort") { client ->
        pushNumber(client.config.port.toDouble())
        1
    }

    method("isConnected") { client ->
        pushBool(client.isConnected)
        1
    }

    method("disconnect") { client ->
        pubSubRegistry.clearClient(this, client)

        worker.execute {
            client.close()
        }

        0
    }

}
