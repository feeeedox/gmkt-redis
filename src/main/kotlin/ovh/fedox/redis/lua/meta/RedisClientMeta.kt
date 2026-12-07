package ovh.fedox.redis.lua.meta

import gmod.ILua
import gmod.util.LuaAsync
import gmod.util.LuaMetaExport
import gmod.util.exportMetaTable
import ovh.fedox.redis.client.RedisClient
import ovh.fedox.redis.event.EventRegistry
import ovh.fedox.redis.lua.meta.client.*

object RedisClientMeta {

    fun register(
        lua: ILua,
        worker: LuaAsync,
        events: EventRegistry
    ): LuaMetaExport = lua.exportMetaTable<RedisClient>("RedisClient") {
        connectionMethods()
        keyMethods(worker)
        eventMethods(events)
        stringMethods(worker)
        hashMethods(worker)
    }

}
