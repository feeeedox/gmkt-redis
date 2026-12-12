package ovh.fedox.redis.lua.meta.client

import gmod.util.LuaAsync
import gmod.util.LuaMetaTableBuilder
import ovh.fedox.redis.client.RedisClient
import ovh.fedox.redis.util.*

internal fun LuaMetaTableBuilder<RedisClient>.listMethods(worker: LuaAsync) {
    keyArgMethod(
        name = "lpush",
        worker = worker,
        read = RedisReaders.strings("values"),
        push = RedisPushers.LONG
    ) { key, values ->
        sync.lpush(key, *values.toTypedArray())
    }

    keyArgMethod(
        name = "rpush",
        worker = worker,
        read = RedisReaders.strings("values"),
        push = RedisPushers.LONG
    ) { key, values ->
        sync.rpush(key, *values.toTypedArray())
    }

    keyMethod("lpop", worker, RedisPushers.STRING) { key ->
        sync.lpop(key)
    }

    keyMethod("rpop", worker, RedisPushers.STRING) { key ->
        sync.rpop(key)
    }

    keyTwoArgMethod(
        name = "lrange",
        worker = worker,
        readFirst = RedisReaders.long("start"),
        readSecond = RedisReaders.long("stop"),
        push = RedisPushers.STRING_LIST
    ) { key, start, stop ->
        sync.lrange(key, start, stop)
    }

    keyMethod("llen", worker, RedisPushers.LONG) { key ->
        sync.llen(key)
    }
}
