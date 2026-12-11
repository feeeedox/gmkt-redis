package ovh.fedox.redis.client

import io.lettuce.core.RedisURI
import io.lettuce.core.pubsub.RedisPubSubListener
import io.lettuce.core.pubsub.StatefulRedisPubSubConnection
import ovh.fedox.redis.config.RedisConfig
import io.lettuce.core.RedisClient as LettuceRedisClient

class RedisClient(val config: RedisConfig, val registry: RedisClientRegistry) : AutoCloseable {

    private val uri = RedisURI.Builder
        .redis(config.host, config.port)
        .withDatabase(config.database)
        .apply {
            config.password?.let {
                withPassword(it.toCharArray())
            }
        }
        .build()

    val client = LettuceRedisClient.create(uri)

    private val connection = client.connect()

    val async = connection.async()
    val sync = connection.sync()

    private val pubSubConnection: StatefulRedisPubSubConnection<String, String> = client.connectPubSub()
    val pubSubSync = pubSubConnection.sync()

    val isConnected: Boolean
        get() = connection.isOpen

    fun registerListener(
        onMessage: (channel: String, message: String) -> Unit,
        onPatternMessage: (pattern: String, channel: String, message: String) -> Unit
    ) {
        pubSubConnection.addListener(object : RedisPubSubListener<String, String> {
            override fun message(channel: String, message: String) {
                onMessage(channel, message)
            }

            override fun message(pattern: String, channel: String, message: String) {
                onPatternMessage(pattern, channel, message)
            }

            override fun subscribed(channel: String, count: Long) {}
            override fun unsubscribed(channel: String, count: Long) {}
            override fun psubscribed(pattern: String, count: Long) {}
            override fun punsubscribed(pattern: String, count: Long) {}
        })
    }

    override fun close() {
        try {
            connection.use { connection ->
                pubSubConnection.close()
            }
        } finally {
            try {
                client.shutdown()
            } finally {
                registry.unregister(this)
            }
        }
    }

}
