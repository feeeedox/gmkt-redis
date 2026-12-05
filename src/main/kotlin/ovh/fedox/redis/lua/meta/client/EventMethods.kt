package ovh.fedox.redis.lua.meta.client

import gmod.LuaType
import gmod.util.LuaMetaTableBuilder
import gmod.util.pushList
import gmod.util.pushStringMap
import gmod.util.requireString
import ovh.fedox.redis.client.RedisClient
import ovh.fedox.redis.event.EventRegistry

internal fun LuaMetaTableBuilder<RedisClient>.eventMethods(events: EventRegistry) {

    method("on") { _ ->
        val event = requireString(2, "event")
        val identifier = requireString(3, "identifier")

        checkType(4, LuaType.FUNCTION)
        push(4)

        val callback = referenceCreate()

        events.register(this, event, identifier, callback)
        0
    }

    method("events") { _ ->
        pushStringMap(events.registeredEvents()) { identifiers ->
            pushList(identifiers) { pushString(it) }
        }

        1
    }

}
