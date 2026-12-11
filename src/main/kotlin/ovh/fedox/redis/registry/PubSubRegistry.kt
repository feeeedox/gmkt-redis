package ovh.fedox.redis.registry

import gmod.ILua
import gmod.LuaReference
import gmod.util.LuaRegistrations
import ovh.fedox.redis.client.RedisClient
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.time.Duration

private const val MESSAGES_PER_TICK = 32

private data class PubSubMessage(
    val client: RedisClient,
    val channel: String,
    val message: String
)

private data class PubSubPatternMessage(
    val client: RedisClient,
    val pattern: String,
    val channel: String,
    val message: String
)

class PubSubRegistry {

    enum class UnsubscribeResult {
        NOT_FOUND,
        REMOVED,
        CHANNEL_EMPTY
    }

    private val subscriptions = mutableMapOf<
            RedisClient,
            MutableMap<String, MutableMap<String, LuaReference>>
            >()

    private val patternSubscriptions = mutableMapOf<
            RedisClient,
            MutableMap<String, MutableMap<String, LuaReference>>
            >()

    private class Delivery {
        val registrations = LuaRegistrations("gmkt-redis")
        val pending = ConcurrentLinkedQueue<PubSubMessage>()
        val pendingPatterns = ConcurrentLinkedQueue<PubSubPatternMessage>()
    }

    @Volatile
    private var delivery: Delivery? = null

    fun enqueueMessage(
        client: RedisClient,
        channel: String,
        message: String
    ) {
        delivery?.pending?.offer(PubSubMessage(client, channel, message))
    }

    fun enqueuePatternMessage(
        client: RedisClient,
        pattern: String,
        channel: String,
        message: String
    ) {
        delivery?.pendingPatterns?.offer(PubSubPatternMessage(client, pattern, channel, message))
    }

    private fun drain(lua: ILua, active: Delivery) {
        for (index in 0 until MESSAGES_PER_TICK) {
            if (delivery !== active) return
            val message = active.pending.poll() ?: break

            dispatchMessage(
                lua,
                message.client,
                message.channel,
                message.message
            )
        }

        for (index in 0 until MESSAGES_PER_TICK) {
            if (delivery !== active) return
            val patternMsg = active.pendingPatterns.poll() ?: break

            dispatchPatternMessage(
                lua,
                patternMsg.client,
                patternMsg.pattern,
                patternMsg.channel,
                patternMsg.message
            )
        }
    }

    fun subscribe(
        lua: ILua,
        client: RedisClient,
        channel: String,
        identifier: String,
        callback: LuaReference
    ) {
        addSubscription(subscriptions, lua, client, channel, identifier, callback)
    }

    fun psubscribe(
        lua: ILua,
        client: RedisClient,
        pattern: String,
        identifier: String,
        callback: LuaReference
    ) {
        addSubscription(patternSubscriptions, lua, client, pattern, identifier, callback)
    }

    fun unsubscribe(
        lua: ILua,
        client: RedisClient,
        channel: String,
        identifier: String
    ): UnsubscribeResult {
        return removeSubscription(subscriptions, lua, client, channel, identifier)
    }

    fun punsubscribe(
        lua: ILua,
        client: RedisClient,
        pattern: String,
        identifier: String
    ): UnsubscribeResult {
        return removeSubscription(patternSubscriptions, lua, client, pattern, identifier)
    }

    fun subscriptions(client: RedisClient): Map<String, List<String>> {
        return subscriptions[client]?.mapValues { (_, listeners) ->
            listeners.keys.toList()
        } ?: emptyMap()
    }

    fun patternSubscriptions(client: RedisClient): Map<String, List<String>> {
        return patternSubscriptions[client]?.mapValues { (_, listeners) ->
            listeners.keys.toList()
        } ?: emptyMap()
    }

    fun clearClient(lua: ILua, client: RedisClient) {
        freeClientSubscriptions(subscriptions, lua, client)
        freeClientSubscriptions(patternSubscriptions, lua, client)

        if (subscriptions.isEmpty() && patternSubscriptions.isEmpty()) {
            stopDelivery(lua)
        } else {
            delivery?.let { active ->
                active.pending.removeIf { it.client === client }
                active.pendingPatterns.removeIf { it.client === client }
            }
        }
    }

    fun clear(lua: ILua) {
        try {
            stopDelivery(lua)
        } finally {
            freeAllSubscriptions(subscriptions, lua)
            freeAllSubscriptions(patternSubscriptions, lua)
        }
    }

    private fun stopDelivery(lua: ILua) {
        val active = delivery ?: return
        delivery = null
        active.registrations.close(lua)
    }

    private fun addSubscription(
        target: MutableMap<RedisClient, MutableMap<String, MutableMap<String, LuaReference>>>,
        lua: ILua,
        client: RedisClient,
        key: String,
        identifier: String,
        callback: LuaReference
    ) {
        if (delivery == null) {
            val active = Delivery()
            try {
                active.registrations.every(lua, "pubsub", Duration.ZERO) {
                    drain(this, active)
                }
            } catch (error: Exception) {
                lua.referenceFree(callback)
                throw error
            }
            delivery = active
        }

        val keys = target.getOrPut(client) {
            mutableMapOf()
        }

        val listeners = keys.getOrPut(key) {
            mutableMapOf()
        }

        listeners.put(identifier, callback)?.let {
            lua.referenceFree(it)
        }
    }

    private fun removeSubscription(
        target: MutableMap<RedisClient, MutableMap<String, MutableMap<String, LuaReference>>>,
        lua: ILua,
        client: RedisClient,
        key: String,
        identifier: String
    ): UnsubscribeResult {
        val keys = target[client]
            ?: return UnsubscribeResult.NOT_FOUND

        val listeners = keys[key]
            ?: return UnsubscribeResult.NOT_FOUND

        val callback = listeners.remove(identifier)
            ?: return UnsubscribeResult.NOT_FOUND

        lua.referenceFree(callback)

        if (listeners.isNotEmpty()) {
            return UnsubscribeResult.REMOVED
        }

        keys.remove(key)

        if (keys.isEmpty()) {
            target.remove(client)
        }

        if (subscriptions.isEmpty() && patternSubscriptions.isEmpty()) {
            stopDelivery(lua)
        }

        return UnsubscribeResult.CHANNEL_EMPTY
    }

    private fun freeClientSubscriptions(
        target: MutableMap<RedisClient, MutableMap<String, MutableMap<String, LuaReference>>>,
        lua: ILua,
        client: RedisClient
    ) {
        target.remove(client)?.values?.forEach { listeners ->
            listeners.values.forEach(lua::referenceFree)
        }
    }

    private fun freeAllSubscriptions(
        target: MutableMap<RedisClient, MutableMap<String, MutableMap<String, LuaReference>>>,
        lua: ILua
    ) {
        target.values.forEach { keys ->
            keys.values.forEach { listeners ->
                listeners.values.forEach(lua::referenceFree)
            }
        }
        target.clear()
    }

    private fun dispatchMessage(
        lua: ILua,
        client: RedisClient,
        channel: String,
        message: String
    ) {
        val listeners = subscriptions[client]
            ?.get(channel)
            ?.toMap() ?: return

        listeners.forEach { (identifier, callback) ->
            if (subscriptions[client]?.get(channel)?.get(identifier) != callback) {
                return@forEach
            }

            val initialTop = lua.top

            try {
                lua.referencePush(callback)
                lua.pushString(channel)
                lua.pushString(message)
                lua.call(2)
            } catch (error: Exception) {
                System.err.println(
                    "[gmkt-redis] PubSub callback failed: ${error.message}"
                )
            } finally {
                lua.setTop(initialTop)
            }
        }
    }

    private fun dispatchPatternMessage(
        lua: ILua,
        client: RedisClient,
        pattern: String,
        channel: String,
        message: String
    ) {
        val listeners = patternSubscriptions[client]
            ?.get(pattern)
            ?.toMap() ?: return

        listeners.forEach { (identifier, callback) ->
            if (patternSubscriptions[client]?.get(pattern)?.get(identifier) != callback) {
                return@forEach
            }

            val initialTop = lua.top

            try {
                lua.referencePush(callback)
                lua.pushString(channel)
                lua.pushString(message)
                lua.pushString(pattern)
                lua.call(3)
            } catch (error: Exception) {
                System.err.println(
                    "[gmkt-redis] Pattern PubSub callback failed: ${error.message}"
                )
            } finally {
                lua.setTop(initialTop)
            }
        }
    }
}
