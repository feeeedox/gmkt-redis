package ovh.fedox.redis.lua.meta.client

import gmod.LuaType
import gmod.util.*
import ovh.fedox.redis.client.RedisClient
import ovh.fedox.redis.registry.PubSubRegistry
import ovh.fedox.redis.util.RedisPushers
import ovh.fedox.redis.util.redisCommand

internal fun LuaMetaTableBuilder<RedisClient>.pubSubMethods(
    worker: LuaAsync,
    registry: PubSubRegistry
) {

    subscribeMethod(worker, registry, pattern = false)
    subscribeMethod(worker, registry, pattern = true)

    unsubscribeMethod(worker, registry, pattern = false)
    unsubscribeMethod(worker, registry, pattern = true)

    method("publish") { client ->
        val channel = requireString(2, "channel")
        val message = requireString(3, "message")

        redisCommand(
            worker = worker,
            callbackIndex = 4,
            work = { client.sync.publish(channel, message) },
            push = RedisPushers.LONG
        )
    }

    method("getPatternSubscriptions") { client ->
        pushStringMap(registry.patternSubscriptions(client)) { identifiers ->
            pushList(identifiers) { pushString(it) }
        }

        1
    }

    method("getSubscriptions") { client ->
        pushStringMap(registry.subscriptions(client)) { identifiers ->
            pushList(identifiers) { pushString(it) }
        }

        1
    }
}

private fun LuaMetaTableBuilder<RedisClient>.subscribeMethod(
    worker: LuaAsync,
    registry: PubSubRegistry,
    pattern: Boolean
) {
    val name = if (pattern) "psubscribe" else "subscribe"
    val argName = if (pattern) "pattern" else "channel"

    method(name) { client ->
        val target = requireString(2, argName)
        val identifier = requireString(3, "identifier")

        checkType(4, LuaType.FUNCTION)
        push(4)

        val callback = referenceCreate()

        if (pattern) {
            registry.psubscribe(this, client, target, identifier, callback)
        } else {
            registry.subscribe(this, client, target, identifier, callback)
        }

        worker.execute {
            try {
                if (pattern) {
                    client.pubSubSync.psubscribe(target)
                } else {
                    client.pubSubSync.subscribe(target)
                }
            } catch (error: Exception) {
                error.printStackTrace()
            }
        }

        0
    }
}

private fun LuaMetaTableBuilder<RedisClient>.unsubscribeMethod(
    worker: LuaAsync,
    registry: PubSubRegistry,
    pattern: Boolean
) {
    val name = if (pattern) "punsubscribe" else "unsubscribe"
    val argName = if (pattern) "pattern" else "channel"

    method(name) { client ->
        val target = requireString(2, argName)
        val identifier = requireString(3, "identifier")

        val result = if (pattern) {
            registry.punsubscribe(this, client, target, identifier)
        } else {
            registry.unsubscribe(this, client, target, identifier)
        }

        if (result == PubSubRegistry.UnsubscribeResult.CHANNEL_EMPTY) {
            worker.execute {
                try {
                    if (pattern) {
                        client.pubSubSync.punsubscribe(target)
                    } else {
                        client.pubSubSync.unsubscribe(target)
                    }
                } catch (error: Exception) {
                    error.printStackTrace()
                }
            }
        }

        pushBool(result != PubSubRegistry.UnsubscribeResult.NOT_FOUND)

        1
    }
}