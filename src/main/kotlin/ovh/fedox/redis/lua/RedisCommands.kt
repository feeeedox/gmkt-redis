package ovh.fedox.redis.lua

import gmod.ILua
import gmod.util.LuaAsync

/**
 * Queues a Redis command and returns the Lua result count.
 * Read arguments before submitting; only pushValue may access Lua.
 */
internal fun <T> ILua.submitCommand(
    worker: LuaAsync,
    callbackIndex: Int,
    work: () -> T,
    pushValue: ILua.(T) -> Unit
): Int {
    worker.submit(
        lua = this,
        callbackIndex = callbackIndex,
        work = work,
        pushValue = pushValue
    )

    return 0
}
