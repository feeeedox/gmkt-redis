package ovh.fedox.redis.lua.meta.client

import gmod.LuaType
import gmod.util.*
import ovh.fedox.redis.client.RedisClient
import ovh.fedox.redis.lua.submitCommand

internal fun LuaMetaTableBuilder<RedisClient>.keyMethods(worker: LuaAsync) {
    method("del") { client ->
        if (!isType(2, LuaType.STRING) && !isType(2, LuaType.TABLE)) {
            throw IllegalArgumentException("Expected string or table for key(s)")
        }

        var keys = listOf<String>()

        if (isType(2, LuaType.STRING)) {
            keys = listOf(requireString(2, "key"))
        } else if (isType(2, LuaType.TABLE)) {
            keys = readList(2) { getString(it) }
        }

        submitCommand(
            worker = worker,
            callbackIndex = 3,
            work = {
                client.sync.del(*keys.toTypedArray())
            },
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

    method("exists") { client ->
        val key = requireString(2, "key")

        submitCommand(
            worker = worker,
            callbackIndex = 3,
            work = {
                client.sync.exists(key)
            },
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

    method("expire") { client ->
        val key = requireString(2, "key")
        val seconds = requireNumber(3, "seconds").toLong()

        submitCommand(
            worker = worker,
            callbackIndex = 4,
            work = {
                client.sync.expire(key, seconds)
            },
            pushValue = { value ->
                if (value == null) {
                    pushNil()
                } else {
                    pushBool(value)
                }
            }
        )
        0
    }

    method("ttl") { client ->
        val key = requireString(2, "key")

        submitCommand(
            worker = worker,
            callbackIndex = 4,
            work = {
                client.sync.ttl(key)
            },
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

    method("persist") { client ->
        val key = requireString(2, "key")

        submitCommand(
            worker = worker,
            callbackIndex = 3,
            work = {
                client.sync.persist(key)
            },
            pushValue = { value ->
                if (value == null) {
                    pushNil()
                } else {
                    pushBool(value)
                }
            }
        )
        0
    }

    method("type") { client ->
        val key = requireString(2, "key")

        submitCommand(
            worker = worker,
            callbackIndex = 3,
            work = {
                client.sync.type(key)
            },
            pushValue = { value ->
                if (value == null) {
                    pushNil()
                } else {
                    pushString(value)
                }
            }
        )
    }
}