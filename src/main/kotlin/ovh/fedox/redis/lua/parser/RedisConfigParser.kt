package ovh.fedox.redis.lua.parser

import gmod.ILua
import gmod.LuaType
import gmod.util.optionalInt
import gmod.util.optionalString
import ovh.fedox.redis.config.RedisConfig

object RedisConfigParser {

    fun parse(lua: ILua, index: Int): RedisConfig = with(lua) {
        val config = RedisConfig()

        if (isType(index, LuaType.NONE) || isType(index, LuaType.NIL)) {
            return@with config
        }

        if (!isType(index, LuaType.TABLE)) {
            argError(index, "Expected table or nil")
        }

        getField(index, "name")
        config.name = optionalString(top, "name")
        pop()

        getField(index, "host")
        config.host = optionalString(top, "host") ?: config.host
        pop()

        getField(index, "port")
        config.port = optionalInt(top, "port") ?: config.port
        pop()

        getField(index, "password")
        config.password = optionalString(top, "password")
        pop()

        getField(index, "database")
        config.database = optionalInt(top, "database") ?: config.database
        pop()

        config
    }

}
