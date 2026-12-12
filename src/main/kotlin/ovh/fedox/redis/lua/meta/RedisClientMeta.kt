package ovh.fedox.redis.lua.meta

import gmod.ILua
import gmod.util.LuaAsync
import gmod.util.LuaMetaExport
import gmod.util.exportMetaTable
import ovh.fedox.redis.client.RedisClient
import ovh.fedox.redis.event.EventRegistry
import ovh.fedox.redis.lua.meta.client.*
import ovh.fedox.redis.registry.PubSubRegistry

object RedisClientMeta {

    fun register(
        lua: ILua,
        worker: LuaAsync,
        events: EventRegistry,
        pubSubRegistry: PubSubRegistry
    ): LuaMetaExport = lua.exportMetaTable<RedisClient>("RedisClient") {
        connectionMethods(worker, pubSubRegistry)
        keyMethods(worker)
        eventMethods(events)
        stringMethods(worker)
        hashMethods(worker)
        listMethods(worker)
        setMethods(worker)
        pubSubMethods(worker, pubSubRegistry)
    }

}
