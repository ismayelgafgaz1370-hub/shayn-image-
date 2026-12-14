package com.shayn.app.compute

class AIsHomeBackend(endpoint: String?, model: String? = null) : HttpOpenAiBackend(
    ComputeNode("ais-home", ComputeKind.AIS_HOME, endpoint = endpoint, model = model)
)

class MonkeyTroopBackend(endpoint: String?, model: String? = null) : HttpOpenAiBackend(
    ComputeNode("monkey-troop", ComputeKind.MONKEY_TROOP, endpoint = endpoint, model = model)
)

class JimboMeshBackend(endpoint: String?, model: String? = null) : HttpOpenAiBackend(
    ComputeNode("jimbo-mesh", ComputeKind.JIMBO_MESH, endpoint = endpoint, model = model)
)
