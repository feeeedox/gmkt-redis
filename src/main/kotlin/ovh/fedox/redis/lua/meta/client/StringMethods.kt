package ovh.fedox.redis.lua.meta.client

import gmod.util.*
import ovh.fedox.redis.client.RedisClient
import ovh.fedox.redis.lua.submitCommand

internal fun LuaMetaTableBuilder<RedisClient>.stringMethods(worker: LuaAsync) {

    method("set") { client ->
        val key = requireString(2, "key")
        val value = requireString(3, "value")

        submitCommand(
            worker = worker,
            callbackIndex = 4,
            work = { client.sync.set(key, value) == "OK" },
            pushValue = { pushBool(it) }
        )
    }

    method("get") { client ->
        val key = requireString(2, "key")

        submitCommand(
            worker = worker,
            callbackIndex = 3,
            work = { client.sync.get(key) },
            pushValue = { value ->
                if (value == null) {
                    pushNil()
                } else {
                    pushString(value)
                }
            }
        )
    }

    method("incr") { client ->
        val key = requireString(2, "key")

        submitCommand(
            worker = worker,
            callbackIndex = 3,
            work = { client.sync.incr(key) },
            pushValue = { value ->
                if (value == null) {
                    pushNil()
                } else {
                    pushNumber(value.toDouble())
                }
            }
        )
    }

    method("decr") { client ->
        val key = requireString(2, "key")

        submitCommand(
            worker = worker,
            callbackIndex = 3,
            work = { client.sync.decr(key) },
            pushValue = { value ->
                if (value == null) {
                    pushNil()
                } else {
                    pushNumber(value.toDouble())
                }
            }
        )
    }

    method("incrby") { client ->
        val key = requireString(2, "key")
        val increment = requireNumber(3, "increment").toLong()

        submitCommand(
            worker = worker,
            callbackIndex = 4,
            work = { client.sync.incrby(key, increment) },
            pushValue = { value ->
                if (value == null) {
                    pushNil()
                } else {
                    pushNumber(value.toDouble())
                }
            }
        )
    }

    method("decrby") { client ->
        val key = requireString(2, "key")
        val decrement = requireNumber(3, "decrement").toLong()

        submitCommand(
            worker = worker,
            callbackIndex = 4,
            work = { client.sync.decrby(key, decrement) },
            pushValue = { value ->
                if (value == null) {
                    pushNil()
                } else {
                    pushNumber(value.toDouble())
                }
            }
        )
    }

    method("append") { client ->
        val key = requireString(2, "key")
        val value = requireString(3, "value")

        submitCommand(
            worker = worker,
            callbackIndex = 4,
            work = { client.sync.append(key, value) },
            pushValue = { value ->
                if (value == null) {
                    pushNil()
                } else {
                    pushNumber(value.toDouble())
                }
            }
        )
    }

    method("strlen") { client ->
        val key = requireString(2, "key")

        submitCommand(
            worker = worker,
            callbackIndex = 3,
            work = { client.sync.strlen(key) },
            pushValue = { value ->
                if (value == null) {
                    pushNil()
                } else {
                    pushNumber(value.toDouble())
                }
            }
        )
    }

    method("mget") { client ->
        val keys = readList(2) { getString(it) }

        submitCommand(
            worker = worker,
            callbackIndex = 3,
            work = { client.sync.mget(*keys.toTypedArray()) },
            pushValue = { values ->
                pushStringMap(values.associate { it.key to it.value }) { pushString(it) }
            }
        )
    }

    method("mset") { client ->
        val keyValuePairs = readList(2) { index ->
            getField(index, "key")
            val key = requireString(top, "key")
            pop()

            getField(index, "value")

            val value: String = try {
                requireString(top, "value")
            } catch (e: Exception) {
                requireNumber(top, "value").toString()
            } finally {
                pop()
            }

            key to value
        }.toMap()

        submitCommand(
            worker = worker,
            callbackIndex = 3,
            work = { client.sync.mset(keyValuePairs) == "OK" },
            pushValue = { pushBool(it) }
        )
        0
    }

}