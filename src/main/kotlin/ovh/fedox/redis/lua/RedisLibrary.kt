package ovh.fedox.redis.lua

import gmod.ILua
import gmod.util.LuaAsync
import gmod.util.LuaMetaExport
import gmod.util.exportTable
import ovh.fedox.redis.client.RedisClientFactory
import ovh.fedox.redis.lua.function.RedisConnect

object RedisLibrary {

    fun register(
        lua: ILua,
        worker: LuaAsync,
        factory: RedisClientFactory,
        clientMeta: LuaMetaExport
    ) = lua.exportTable("redis") {

        function("connect") {
            RedisConnect.connect(this, worker, factory, clientMeta)
        }

    }

}
