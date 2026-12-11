package ovh.fedox.redis.lua.meta.client

import gmod.LuaType
import gmod.util.*
import ovh.fedox.redis.client.RedisClient
import ovh.fedox.redis.lua.submitCommand
import ovh.fedox.redis.registry.PubSubRegistry

internal fun LuaMetaTableBuilder<RedisClient>.pubSubMethods(worker: LuaAsync, registry: PubSubRegistry) {

    method("subscribe") { client ->
        val channel = requireString(2, "channel")
        val identifier = requireString(3, "identifier")

        checkType(4, LuaType.FUNCTION)
        push(4)

        val callback = referenceCreate()

        registry.subscribe(this, client, channel, identifier, callback)

        worker.execute {
            try {
                client.pubSubSync.subscribe(channel)
            } catch (error: Exception) {
                error.printStackTrace()
            }
        }

        0
    }

    method("publish") { client ->
        val channel = requireString(2, "channel")
        val message = requireString(3, "message")

        submitCommand(
            worker = worker,
            callbackIndex = 4,
            work = {
                client.sync.publish(channel, message)
            },
            pushValue = { pushNumber(it.toDouble()) }
        )
    }

    method("unsubscribe") { client ->
        val channel = requireString(2, "channel")
        val identifier = requireString(3, "identifier")

        val result = registry.unsubscribe(
            this, client, channel, identifier
        )

        if (result == PubSubRegistry.UnsubscribeResult.CHANNEL_EMPTY) {
            worker.execute {
                try {
                    client.pubSubSync.unsubscribe(channel)
                } catch (error: Exception) {
                    error.printStackTrace()
                }
            }
        }

        pushBool(result != PubSubRegistry.UnsubscribeResult.NOT_FOUND)

        1
    }

    method("psubscribe") { client ->
        val pattern = requireString(2, "pattern")
        val identifier = requireString(3, "identifier")

        checkType(4, LuaType.FUNCTION)
        push(4)

        val callback = referenceCreate()

        registry.psubscribe(this, client, pattern, identifier, callback)

        worker.execute {
            try {
                client.pubSubSync.psubscribe(pattern)
            } catch (error: Exception) {
                error.printStackTrace()
            }
        }

        0
    }

    method("punsubscribe") { client ->
        val pattern = requireString(2, "pattern")
        val identifier = requireString(3, "identifier")

        val result = registry.punsubscribe(
            this, client, pattern, identifier
        )

        if (result == PubSubRegistry.UnsubscribeResult.CHANNEL_EMPTY) {
            worker.execute {
                try {
                    client.pubSubSync.punsubscribe(pattern)
                } catch (error: Exception) {
                    error.printStackTrace()
                }
            }
        }

        pushBool(result != PubSubRegistry.UnsubscribeResult.NOT_FOUND)

        1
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
