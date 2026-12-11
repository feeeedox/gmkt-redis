package ovh.fedox.redis.config

data class RedisConfig(
    var host: String = "localhost",
    var port: Int = 6379,
    var password: String? = null,
    var database: Int = 0,
    var name: String? = null
)