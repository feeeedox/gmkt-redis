package ovh.fedox.redis.lua.meta.client

import gmod.util.LuaMetaTableBuilder
import ovh.fedox.redis.client.RedisClient

internal fun LuaMetaTableBuilder<RedisClient>.connectionMethods() {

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
        client.close()
        0
    }

}
