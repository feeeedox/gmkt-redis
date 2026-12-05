package ovh.fedox.redis.event

import gmod.ILua
import gmod.LuaReference

class EventRegistry {

    private val listeners =
        mutableMapOf<String, MutableMap<String, LuaReference>>()

    fun register(
        lua: ILua,
        event: String,
        identifier: String,
        callback: LuaReference
    ) {
        val eventListeners = listeners.getOrPut(event) {
            mutableMapOf()
        }

        eventListeners.put(identifier, callback)?.let {
            lua.referenceFree(it)
        }
    }

    fun unregister(
        lua: ILua,
        event: String,
        identifier: String
    ) {
        val eventListeners = listeners[event] ?: return

        eventListeners.remove(identifier)?.let {
            lua.referenceFree(it)
        }

        if (eventListeners.isEmpty()) {
            listeners.remove(event)
        }
    }

    fun registeredEvents(): Map<String, List<String>> {
        return listeners.mapValues { (_, callbacks) ->
            callbacks.keys.toList()
        }
    }

    fun trigger(lua: ILua, event: String, identifier: String) {
        val callback = listeners[event]?.get(identifier) ?: return

        lua.referencePush(callback)
        lua.pCall(0, 0)
    }

    fun clear(lua: ILua) {
        listeners.values.forEach { callbacks ->
            callbacks.values.forEach { callback ->
                lua.referenceFree(callback)
            }
        }

        listeners.clear()
    }

}
