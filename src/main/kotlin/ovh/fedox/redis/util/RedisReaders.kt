package ovh.fedox.redis.util

import gmod.ILua
import gmod.LuaType
import gmod.util.readList
import gmod.util.readStringMap
import gmod.util.requireNumber
import gmod.util.requireString

internal object RedisReaders {

    fun string(name: String): ILua.(Int) -> String = {
        requireString(it, name)
    }

    fun long(name: String): ILua.(Int) -> Long = {
        requireNumber(it, name).toLong()
    }

    fun double(name: String): ILua.(Int) -> Double = {
        requireNumber(it, name)
    }

    fun strings(name: String): ILua.(Int) -> List<String> = {
        readStringOrTable(it, name)
    }

    fun stringMap(): ILua.(Int) -> Map<String, String> = {
        readStringMap(it) { index -> getString(index) }.toMap()
    }

    internal fun <T> ILua.read(
        index: Int,
        reader: ILua.(Int) -> T
    ): T = reader(index)

}

private fun ILua.readStringOrTable(index: Int, argName: String): List<String> {
    return when {
        isType(index, LuaType.STRING) -> listOf(requireString(index, argName))
        isType(index, LuaType.TABLE) -> readList(index) { getString(it) }
        else -> {
            argError(index, "expected string or table")
        }
    }
}

