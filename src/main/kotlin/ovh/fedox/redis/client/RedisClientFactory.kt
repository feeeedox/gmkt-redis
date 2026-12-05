package ovh.fedox.redis.client

import ovh.fedox.redis.config.RedisConfig

class RedisClientFactory(
    private val registry: RedisClientRegistry
) {

    fun create(config: RedisConfig): RedisClient {
        val client = RedisClient(config, registry)

        return registry.register(client)
    }

}
