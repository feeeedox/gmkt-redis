package ovh.fedox.redis.util

import gmod.ILua
import gmod.util.pushList
import gmod.util.pushStringMap

internal object RedisPushers {

    val STRING: ILua.(String) -> Unit = {
        pushString(it)
    }

    val BOOLEAN: ILua.(Boolean) -> Unit = {
        pushBool(it)
    }

    val LONG: ILua.(Long) -> Unit = {
        pushNumber(it.toDouble())
    }

    val DOUBLE: ILua.(Double) -> Unit = {
        pushNumber(it)
    }

    val STRING_MAP: ILua.(Map<String, String>) -> Unit = {
        pushStringMap(it) { value -> pushString(value) }
    }

    val STRING_LIST: ILua.(List<String>) -> Unit = {
        pushList(it) { value -> pushString(value) }
    }


    val INT: ILua.(Int) -> Unit = {
        pushNumber(it.toDouble())
    }
}