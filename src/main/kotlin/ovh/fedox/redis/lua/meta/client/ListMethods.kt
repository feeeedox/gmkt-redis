package ovh.fedox.redis.lua.meta.client

import gmod.ILua
import gmod.LuaType
import gmod.util.*
import ovh.fedox.redis.client.RedisClient
import ovh.fedox.redis.lua.submitCommand

internal fun LuaMetaTableBuilder<RedisClient>.listMethods(worker: LuaAsync) {
    method("lpush") { client ->
        pushKVListCommand(
            worker = worker,
            client = client,
            operation = { key, values -> client.sync.lpush(key, *values) }
        )
    }

    method("rpush") { client ->
        pushKVListCommand(
            worker = worker,
            client = client,
            operation = { key, values -> client.sync.rpush(key, *values) }
        )
    }

    method("lpop") { client ->
        pushKListCommand(
            worker = worker,
            client = client, operation = { key -> client.sync.lpop(key) }
        )
    }

    method("rpop") { client ->
        pushKListCommand(
            worker = worker,
            client = client, operation = { key -> client.sync.rpop(key) }
        )
    }

    method("lrange") { client ->
        val key = requireString(2, "key")
        val start = requireNumber(3, "start").toLong()
        val stop = requireNumber(4, "stop").toLong()

        submitCommand(
            worker = worker,
            callbackIndex = 5,
            work = {
                client.sync.lrange(key, start, stop)
            },
            pushValue = { value ->
                pushList(value) { pushString(it) }
            }
        )

        0
    }

    method("llen") { client ->
        val key = requireString(2, "key")

        submitCommand(
            worker = worker,
            callbackIndex = 3,
            work = { client.sync.llen(key) },
            pushValue = { value ->
                if (value == null) {
                    pushNil()
                } else {
                    pushNumber(value.toDouble())
                }
            }
        )

        0
    }
}

private fun ILua.pushKListCommand(
    worker: LuaAsync,
    client: RedisClient,
    operation: (key: String) -> String?
): Int {
    val key = requireString(2, "key")

    submitCommand(
        worker = worker,
        callbackIndex = 3,
        work = { operation(key) },
        pushValue = { value -> pushNullableValue(value) }
    )

    return 0
}

private fun ILua.pushKVListCommand(
    worker: LuaAsync,
    client: RedisClient,
    operation: (key: String, values: Array<String>) -> Long?
): Int {
    val key = requireString(2, "key")
    val values = readStringOrTable(3, "value")

    submitCommand(
        worker = worker,
        callbackIndex = 4,
        work = { operation(key, values.toTypedArray()) },
        pushValue = { count -> pushNullableCount(count) }
    )

    return 0
}

private fun ILua.readStringOrTable(index: Int, argName: String): List<String> {
    return when {
        isType(index, LuaType.STRING) -> listOf(requireString(index, argName))
        isType(index, LuaType.TABLE) -> readList(index) { getString(it) }
        else -> {
            argError(index, "expected string or table")
        }
    }
}

private fun ILua.pushNullableValue(value: String?) {
    if (value == null) {
        pushNil()
    } else {
        pushString(value)
    }
}


private fun ILua.pushNullableCount(value: Long?) {
    if (value == null) {
        pushNil()
    } else {
        pushNumber(value.toDouble())
    }
}
