package ovh.fedox.redis.registry

import gmod.ILua
import gmod.LuaReference
import ovh.fedox.redis.client.RedisClient
import java.util.concurrent.ConcurrentLinkedQueue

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

    private val pending = ConcurrentLinkedQueue<PubSubMessage>()
    private val pendingPatterns = ConcurrentLinkedQueue<PubSubPatternMessage>()

    fun enqueueMessage(
        client: RedisClient,
        channel: String,
        message: String
    ) {
        pending.offer(PubSubMessage(client, channel, message))
    }

    fun enqueuePatternMessage(
        client: RedisClient,
        pattern: String,
        channel: String,
        message: String
    ) {
        pendingPatterns.offer(PubSubPatternMessage(client, pattern, channel, message))
    }

    fun drain(lua: ILua) {
        repeat(32) {
            val message = pending.poll() ?: return@repeat

            dispatchMessage(
                lua,
                message.client,
                message.channel,
                message.message
            )
        }

        repeat(32) {
            val patternMsg = pendingPatterns.poll() ?: return@repeat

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
        val channels = subscriptions.getOrPut(client) {
            mutableMapOf()
        }

        val listeners = channels.getOrPut(channel) {
            mutableMapOf()
        }

        listeners.put(identifier, callback)?.let {
            lua.referenceFree(it)
        }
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
        val channels = subscriptions[client]
            ?: return UnsubscribeResult.NOT_FOUND

        val listeners = channels[channel]
            ?: return UnsubscribeResult.NOT_FOUND

        val callback = listeners.remove(identifier)
            ?: return UnsubscribeResult.NOT_FOUND

        lua.referenceFree(callback)

        if (listeners.isNotEmpty()) {
            return UnsubscribeResult.REMOVED
        }

        channels.remove(channel)

        if (channels.isEmpty()) {
            subscriptions.remove(client)
        }

        return UnsubscribeResult.CHANNEL_EMPTY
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

        pending.removeIf { it.client === client }
        pendingPatterns.removeIf { it.client === client }
    }

    fun clear(lua: ILua) {
        pending.clear()
        pendingPatterns.clear()

        freeAllSubscriptions(subscriptions, lua)
        freeAllSubscriptions(patternSubscriptions, lua)
    }

    private fun addSubscription(
        target: MutableMap<RedisClient, MutableMap<String, MutableMap<String, LuaReference>>>,
        lua: ILua,
        client: RedisClient,
        key: String,
        identifier: String,
        callback: LuaReference
    ) {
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