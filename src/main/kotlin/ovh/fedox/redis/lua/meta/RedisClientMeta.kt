package ovh.fedox.redis.lua.meta

import gmod.ILua
import gmod.util.LuaAsync
import gmod.util.LuaMetaExport
import gmod.util.exportMetaTable
import ovh.fedox.redis.client.RedisClient
import ovh.fedox.redis.event.EventRegistry
import ovh.fedox.redis.lua.meta.client.connectionMethods
import ovh.fedox.redis.lua.meta.client.eventMethods
import ovh.fedox.redis.lua.meta.client.stringMethods

object RedisClientMeta {

    fun register(
        lua: ILua,
        worker: LuaAsync,
        events: EventRegistry
    ): LuaMetaExport = lua.exportMetaTable<RedisClient>("RedisClient") {
        connectionMethods()
        eventMethods(events)
        stringMethods(worker)
    }

}
