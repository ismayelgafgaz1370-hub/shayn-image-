package com.shayn.app.compute

class AIsHomeBackend(
    endpoint: String?,
    model: String? = "deep",
    apiKey: String? = null
) : HttpOpenAiBackend(
    ComputeNode("ais-home", ComputeKind.AIS_HOME, endpoint = endpoint, model = model, trusted = false),
    apiKey = apiKey
)

class MonkeyTroopBackend(
    endpoint: String?,
    model: String? = null,
    apiKey: String? = null
) : HttpOpenAiBackend(
    ComputeNode("monkey-troop", ComputeKind.MONKEY_TROOP, endpoint = endpoint, model = model, trusted = false),
    apiKey = apiKey
)

class JimboMeshBackend(
    endpoint: String?,
    model: String? = null,
    apiKey: String? = null
) : HttpOpenAiBackend(
    ComputeNode("jimbo-mesh", ComputeKind.JIMBO_MESH, endpoint = endpoint, model = model, trusted = false),
    apiKey = apiKey
)
