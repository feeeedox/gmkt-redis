package ovh.fedox.redis.util

import gmod.ILua
import gmod.util.LuaAsync
import ovh.fedox.redis.lua.submitCommand

internal fun <T : Any> ILua.redisCommand(
    worker: LuaAsync,
    callbackIndex: Int,
    work: () -> T?,
    push: ILua.(T) -> Unit
): Int {
    submitCommand(
        worker = worker,
        callbackIndex = callbackIndex,
        work = work,
        pushValue = { value ->
            if (value == null) {
                pushNil()
            } else {
                push(value)
            }
        }
    )

    return 0
}