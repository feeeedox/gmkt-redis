package ovh.fedox.redis.lua.meta.client

import gmod.LuaType
import gmod.util.*
import ovh.fedox.redis.client.RedisClient
import ovh.fedox.redis.lua.submitCommand

internal fun LuaMetaTableBuilder<RedisClient>.hashMethods(worker: LuaAsync) {

    method("hset") { client ->
        val key = requireString(2, "key")

        if (!isType(3, LuaType.STRING)) {
            if (!isType(3, LuaType.TABLE)) {
                argError(
                    argument = 3,
                    name = "field/value table",
                    "Expected string or table for argument 3 (field), got ${
                        getTypeName(
                            getType(3)
                        )
                    }"
                )
            }

            val fieldValueMap = readStringMap(3) { getString(it) }.toMap()

            submitCommand(
                worker = worker,
                callbackIndex = 4,
                work = { client.sync.hset(key, fieldValueMap) },
                pushValue = { value -> pushNumber(value.toDouble()) }
            )

            return@method 0
        }

        val field = requireString(3, "field")

        val value = requireString(4, "value")

        submitCommand(
            worker = worker,
            callbackIndex = 5,
            work = {
                client.sync.hset(key, field, value)
            },
            pushValue = { value -> pushBool(value) }
        )

        0
    }

    method("hget") { client ->
        val key = requireString(2, "key")
        val field = requireString(3, "field")

        submitCommand(
            worker = worker,
            callbackIndex = 4,
            work = { client.sync.hget(key, field) },
            pushValue = { value ->
                if (value == null) {
                    pushNil()
                } else {
                    pushString(value)
                }
            }
        )
        0
    }

    method("hgetall") { client ->
        val key = requireString(2, "key")

        submitCommand(
            worker = worker,
            callbackIndex = 3,
            work = { client.sync.hgetall(key) },
            pushValue = { value ->
                if (value == null) {
                    pushNil()
                } else {
                    pushStringMap(value) { pushString(it) }
                }
            }
        )
        0
    }

    method("hdel") { client ->
        val key = requireString(2, "key")
        val field = requireString(3, "field")

        submitCommand(
            worker = worker,
            callbackIndex = 4,
            work = { client.sync.hdel(key, field) },
            pushValue = { value -> pushNumber(value.toDouble()) }
        )
        0
    }

    method("hexists") { client ->
        val key = requireString(2, "key")
        val field = requireString(3, "field")

        submitCommand(
            worker = worker,
            callbackIndex = 4,
            work = { client.sync.hexists(key, field) },
            pushValue = { value -> pushBool(value) }
        )
        0
    }

    method("hincrby") { client ->
        val key = requireString(2, "key")
        val field = requireString(3, "field")
        val increment = requireNumber(4, "increment").toLong()

        submitCommand(
            worker = worker,
            callbackIndex = 5,
            work = { client.sync.hincrby(key, field, increment) },
            pushValue = { value -> pushNumber(value.toDouble()) }
        )
        0

    }
}