package com.example.earthquakes.map

object MapProviderFactory {
    private val registry = mutableMapOf<MapType, () -> IMapProvider>()

    fun register(mapType: MapType, providerCreator: () -> IMapProvider) {
        registry[mapType] = providerCreator
    }

    fun create(mapType: MapType): IMapProvider {
        return registry[mapType]?.invoke()
            ?: throw IllegalArgumentException("未注册的地图类型: $mapType")
    }

    fun availableProviders(): List<MapType> = registry.keys.toList()

    /**
     * Clears all registered providers. For testing only.
     */
    fun clearRegistry() {
        registry.clear()
    }
}