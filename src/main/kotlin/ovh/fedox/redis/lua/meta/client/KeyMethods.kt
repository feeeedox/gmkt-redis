package ovh.fedox.redis.lua.meta.client

import gmod.util.LuaAsync
import gmod.util.LuaMetaTableBuilder
import ovh.fedox.redis.client.RedisClient
import ovh.fedox.redis.util.*

internal fun LuaMetaTableBuilder<RedisClient>.keyMethods(worker: LuaAsync) {
    method("del") { client ->
        val keys = RedisReaders.strings("keys").invoke(this, 2)

        redisCommand(
            worker = worker,
            callbackIndex = 3,
            work = { client.sync.del(*keys.toTypedArray()) },
            push = RedisPushers.LONG
        )
    }

    keyMethod("exists", worker, RedisPushers.LONG) { key ->
        sync.exists(key)
    }

    keyArgMethod(
        name = "expire",
        worker = worker,
        read = RedisReaders.long("seconds"),
        push = RedisPushers.BOOLEAN
    ) { key, seconds ->
        sync.expire(key, seconds)
    }

    keyMethod("ttl", worker, RedisPushers.LONG) { key ->
        sync.ttl(key)
    }

    keyMethod("persist", worker, RedisPushers.BOOLEAN) { key ->
        sync.persist(key)
    }

    keyMethod("type", worker, RedisPushers.STRING) { key ->
        sync.type(key)
    }
}