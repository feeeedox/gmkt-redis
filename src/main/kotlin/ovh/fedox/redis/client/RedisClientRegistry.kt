package ovh.fedox.redis.client

class RedisClientRegistry {

    private val clients = mutableSetOf<RedisClient>()

    fun register(client: RedisClient): RedisClient {
        clients.add(client)
        return client
    }

    fun unregister(client: RedisClient) {
        clients.remove(client)
    }

    fun closeAll() {
        val registered = clients.toList()
        clients.clear()

        registered.forEach { client ->
            runCatching { client.close() }
                .onFailure { it.printStackTrace() }
        }
    }

    fun findByName(name: String): RedisClient? {
        return clients.firstOrNull { it.config.name == name }
    }

}
