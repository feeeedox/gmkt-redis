package ovh.fedox.redis.client

import io.lettuce.core.RedisURI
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

    val isConnected: Boolean
        get() = connection.isOpen

    override fun close() {
        try {
            connection.close()
        } finally {
            client.shutdown()
        }
        registry.unregister(this)
    }

}
