package ovh.fedox.redis.util

import gmod.ILua
import gmod.util.LuaAsync
import gmod.util.LuaMetaTableBuilder
import gmod.util.requireString
import ovh.fedox.redis.client.RedisClient

internal fun <T : Any> LuaMetaTableBuilder<RedisClient>.keyMethod(
    name: String,
    worker: LuaAsync,
    push: ILua.(T) -> Unit,
    operation: RedisClient.(key: String) -> T?
) {
    method(name) { client ->
        val key = requireString(2, "key")

        redisCommand(
            worker = worker,
            callbackIndex = 3,
            work = { client.operation(key) },
            push = push
        )
    }
}

internal fun <A, T : Any> LuaMetaTableBuilder<RedisClient>.keyArgMethod(
    name: String,
    worker: LuaAsync,
    read: ILua.(index: Int) -> A,
    push: ILua.(T) -> Unit,
    operation: RedisClient.(key: String, arg: A) -> T?
) {
    method(name) { client ->
        val key = requireString(2, "key")
        val arg = read(3)

        redisCommand(
            worker = worker,
            callbackIndex = 4,
            work = { client.operation(key, arg) },
            push = push
        )
    }
}

internal fun <A, B, T : Any> LuaMetaTableBuilder<RedisClient>.keyTwoArgMethod(
    name: String,
    worker: LuaAsync,
    readFirst: ILua.(index: Int) -> A,
    readSecond: ILua.(index: Int) -> B,
    push: ILua.(T) -> Unit,
    operation: RedisClient.(key: String, first: A, second: B) -> T?
) {
    method(name) { client ->
        val key = requireString(2, "key")
        val first = readFirst(3)
        val second = readSecond(4)

        redisCommand(
            worker = worker,
            callbackIndex = 5,
            work = { client.operation(key, first, second) },
            push = push
        )
    }
}

internal fun <T : Any> LuaMetaTableBuilder<RedisClient>.getterMethod(
    name: String,
    push: ILua.(T) -> Unit,
    getter: RedisClient.() -> T?
) {
    method(name) { client ->
        val value = client.getter()

        if (value == null) {
            pushNil()
        } else {
            push(value)
        }

        1
    }
}