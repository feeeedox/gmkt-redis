package ovh.fedox.redis.client

import ovh.fedox.redis.config.RedisConfig
import ovh.fedox.redis.registry.PubSubRegistry

class RedisClientFactory(
    private val registry: RedisClientRegistry,
    private val pubSubRegistry: PubSubRegistry
) {

    fun create(config: RedisConfig): RedisClient {
        config.name?.let { name ->
            require(name.isNotBlank()) {
                "Connection name must not be blank"
            }

            val existing = registry.findByName(name)

            if (existing != null) {
                require(existing.config == config) {
                    "Connection '$name' already exists with a different configuration"
                }

                return existing
            }
        }

        val client = RedisClient(config, registry)

        client.registerListener(
            onMessage = { channel, message ->
                pubSubRegistry.enqueueMessage(client, channel, message)
            },
            onPatternMessage = { pattern, channel, message ->
                pubSubRegistry.enqueuePatternMessage(client, pattern, channel, message)
            }
        )

        return registry.register(client)
    }
}