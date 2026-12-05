package ovh.fedox.redis.lua.meta.client

import gmod.util.LuaAsync
import gmod.util.LuaMetaTableBuilder
import gmod.util.requireString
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

}
