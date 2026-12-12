package ovh.fedox.redis.lua.meta.client

import gmod.LuaType
import gmod.util.LuaAsync
import gmod.util.LuaMetaTableBuilder
import gmod.util.readStringMap
import gmod.util.requireString
import ovh.fedox.redis.client.RedisClient
import ovh.fedox.redis.util.*

internal fun LuaMetaTableBuilder<RedisClient>.hashMethods(worker: LuaAsync) {

    method("hset") { client ->
        val key = requireString(2, "key")

        when {
            isType(3, LuaType.TABLE) -> {
                val fields = readStringMap(3) { getString(it) }.toMap()

                redisCommand(
                    worker = worker,
                    callbackIndex = 4,
                    work = { client.sync.hset(key, fields) },
                    push = RedisPushers.LONG
                )
            }

            isType(3, LuaType.STRING) -> {
                val field = requireString(3, "field")
                val value = requireString(4, "value")

                redisCommand(
                    worker = worker,
                    callbackIndex = 5,
                    work = { client.sync.hset(key, field, value) },
                    push = RedisPushers.BOOLEAN
                )
            }

            else -> argError(3, "expected table or string")
        }
    }

    keyArgMethod(
        name = "hget",
        worker = worker,
        read = RedisReaders.string("field"),
        push = RedisPushers.STRING
    ) { key, field ->
        sync.hget(key, field)
    }

    keyMethod("hgetall", worker, RedisPushers.STRING_MAP) { key ->
        sync.hgetall(key)
    }

    keyArgMethod(
        name = "hdel",
        worker = worker,
        read = RedisReaders.strings("field"),
        push = RedisPushers.LONG
    ) { key, field ->
        sync.hdel(key, *field.toTypedArray())
    }

    keyArgMethod(
        name = "hexists",
        worker = worker,
        read = RedisReaders.string("field"),
        push = RedisPushers.BOOLEAN
    ) { key, field ->
        sync.hexists(key, field)
    }

    keyTwoArgMethod(
        name = "hincrby",
        worker = worker,
        readFirst = RedisReaders.string("field"),
        readSecond = RedisReaders.long("increment"),
        push = RedisPushers.LONG
    ) { key, field, increment ->
        sync.hincrby(key, field, increment)
    }

}