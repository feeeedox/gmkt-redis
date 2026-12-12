package ovh.fedox.redis.lua.meta.client

import gmod.util.*
import ovh.fedox.redis.client.RedisClient
import ovh.fedox.redis.lua.submitCommand
import ovh.fedox.redis.util.RedisPushers
import ovh.fedox.redis.util.keyArgMethod
import ovh.fedox.redis.util.keyMethod
import ovh.fedox.redis.util.redisCommand

internal fun LuaMetaTableBuilder<RedisClient>.stringMethods(worker: LuaAsync) {

    keyArgMethod(
        name = "set",
        worker = worker,
        read = { requireString(it, "value") },
        push = RedisPushers.BOOLEAN
    ) { key, value ->
        sync.set(key, value) == "OK"
    }

    keyMethod("get", worker, RedisPushers.STRING) { key ->
        sync.get(key)
    }

    keyMethod("incr", worker, RedisPushers.LONG) { key ->
        sync.incr(key)
    }

    keyMethod("decr", worker, RedisPushers.LONG) { key ->
        sync.decr(key)
    }

    keyArgMethod(
        name = "incrby",
        worker = worker,
        read = { requireNumber(it, "increment").toLong() },
        push = RedisPushers.LONG
    ) { key, increment ->
        sync.incrby(key, increment)
    }

    keyArgMethod(
        name = "decrby",
        worker = worker,
        read = { requireNumber(it, "decrement").toLong() },
        push = RedisPushers.LONG
    ) { key, decrement ->
        sync.decrby(key, decrement)
    }

    keyArgMethod(
        name = "append",
        worker = worker,
        read = { requireString(it, "value") },
        push = RedisPushers.LONG
    ) { key, value ->
        sync.append(key, value)
    }

    keyMethod("strlen", worker, RedisPushers.LONG) { key ->
        sync.strlen(key)
    }

    method("mget") { client ->
        val keys = readList(2) { getString(it) }

        redisCommand(
            worker = worker,
            callbackIndex = 3,
            work = { client.sync.mget(*keys.toTypedArray()) },
            push = { values ->
                pushStringMap(
                    values
                        .filter { it.hasValue() }
                        .associate { it.key to it.value }
                ) {
                    pushString(it)
                }
            }
        )
    }

    method("mset") { client ->
        val keyValuePairs = readStringMap(2) { getString(it) }

        submitCommand(
            worker = worker,
            callbackIndex = 3,
            work = { client.sync.mset(keyValuePairs) == "OK" },
            pushValue = { pushBool(it) }
        )
        0
    }

}