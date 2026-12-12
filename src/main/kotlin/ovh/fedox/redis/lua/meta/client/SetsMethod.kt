package ovh.fedox.redis.lua.meta.client

import gmod.util.LuaAsync
import gmod.util.LuaMetaTableBuilder
import ovh.fedox.redis.client.RedisClient
import ovh.fedox.redis.util.RedisPushers
import ovh.fedox.redis.util.RedisReaders
import ovh.fedox.redis.util.keyArgMethod
import ovh.fedox.redis.util.keyMethod

internal fun LuaMetaTableBuilder<RedisClient>.setMethods(worker: LuaAsync) {

    keyArgMethod(
        name = "sadd",
        worker = worker,
        read = RedisReaders.strings("members"),
        push = RedisPushers.LONG
    ) { key, field ->
        sync.sadd(key, *field.toTypedArray())
    }

    keyArgMethod(
        name = "srem",
        worker = worker,
        read = RedisReaders.strings("members"),
        push = RedisPushers.LONG
    ) { key, field ->
        sync.srem(key, *field.toTypedArray())
    }

    keyMethod(
        name = "smembers",
        worker = worker,
        push = RedisPushers.STRING_LIST
    ) { key ->
        sync.smembers(key).toList()
    }

    keyArgMethod(
        name = "sismember",
        worker = worker,
        read = RedisReaders.string("member"),
        push = RedisPushers.BOOLEAN
    ) { key, member ->
        sync.sismember(key, member)
    }

    keyMethod(
        name = "scard",
        worker = worker,
        push = RedisPushers.LONG
    ) { key ->
        sync.scard(key)
    }


}
