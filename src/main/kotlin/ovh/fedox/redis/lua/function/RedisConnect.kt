package ovh.fedox.redis.lua.function

import gmod.ILua
import gmod.LuaType
import gmod.util.LuaAsync
import gmod.util.LuaMetaExport
import ovh.fedox.redis.client.RedisClientFactory
import ovh.fedox.redis.config.RedisConfig
import ovh.fedox.redis.lua.parser.RedisConfigParser
import ovh.fedox.redis.lua.submitCommand

object RedisConnect {

    fun connect(
        lua: ILua,
        worker: LuaAsync,
        factory: RedisClientFactory,
        meta: LuaMetaExport
    ): Int {
        val config: RedisConfig
        val callbackIndex: Int

        if (lua.isType(1, LuaType.FUNCTION)) {
            config = RedisConfig()
            callbackIndex = 1
        } else {
            config = RedisConfigParser.parse(lua, 1)
            callbackIndex = 2
        }

        return lua.submitCommand(
            worker = worker,
            callbackIndex = callbackIndex,
            work = {
                factory.create(config)
            },
            pushValue = { client -> pushUserType(client, meta.type) }
        )
    }

}
