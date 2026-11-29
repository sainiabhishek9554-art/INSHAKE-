package com.example.system.max.memory

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlin.math.sqrt

/**
 * Node in the Dynamic AI Knowledge Graph.
 */
data class KnowledgeNode(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val category: String, // "PERSON", "PROJECT", "PREFERENCE", "DEVICE", "LOCATION", "TOPIC"
    val embedding: FloatArray = FloatArray(32),
    val confidence: Float = 0.95f,
    val accessCount: Int = 1,
    val timestamp: Long = System.currentTimeMillis()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is KnowledgeNode) return false
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()
}

/**
 * Directed Edge in the Dynamic AI Knowledge Graph.
 */
data class KnowledgeEdge(
    val sourceId: String,
    val targetId: String,
    val relationship: String, // "OWNS", "COLLABORATES_WITH", "PREFERS", "LOCATED_AT", "PART_OF"
    val weight: Float = 1.0f,
    val lastVerified: Long = System.currentTimeMillis()
)

/**
 * Result of Vector Semantic RAG Retrieval.
 */
data class VectorSearchResult(
    val node: KnowledgeNode,
    val similarityScore: Float,
    val connectedNodes: List<KnowledgeNode>
)

/**
 * Local Vector RAG & Dynamic Knowledge Graph Engine.
 * Provides on-device vector embedding generation, cosine similarity vector search,
 * and relational graph inference for zero-latency episodic memory.
 */
class MaxVectorKnowledgeGraphEngine private constructor(private val context: Context) {

    companion object {
        private const val TAG = "MaxVectorGraph"
        private const val GRAPH_STORAGE_FILE = "max_vector_knowledge_graph.json"

        @Volatile
        private var INSTANCE: MaxVectorKnowledgeGraphEngine? = null

        fun getInstance(context: Context): MaxVectorKnowledgeGraphEngine {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: MaxVectorKnowledgeGraphEngine(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _nodes = MutableStateFlow<List<KnowledgeNode>>(emptyList())
    val nodes: StateFlow<List<KnowledgeNode>> = _nodes.asStateFlow()

    private val _edges = MutableStateFlow<List<KnowledgeEdge>>(emptyList())
    val edges: StateFlow<List<KnowledgeEdge>> = _edges.asStateFlow()

    private val _totalMemoryVectors = MutableStateFlow(0)
    val totalMemoryVectors: StateFlow<Int> = _totalMemoryVectors.asStateFlow()

    private val _lastSearchLatencyMs = MutableStateFlow(0L)
    val lastSearchLatencyMs: StateFlow<Long> = _lastSearchLatencyMs.asStateFlow()

    init {
        loadGraphFromStorage()
        if (_nodes.value.isEmpty()) {
            seedDefaultKnowledgeGraph()
        }
    }

    /**
     * Synthesizes a 32-dimensional on-device pseudo-embedding for fast cosine ranking.
     */
    private fun computeLocalEmbedding(text: String): FloatArray {
        val vector = FloatArray(32)
        val normalized = text.lowercase().trim()
        val bytes = normalized.toByteArray()
        for (i in bytes.indices) {
            val idx = i % 32
            vector[idx] += (bytes[i].toInt() and 0xFF) / 255.0f
        }
        // Normalize L2 norm
        var sumSq = 0f
        for (v in vector) sumSq += v * v
        val norm = sqrt(sumSq.toDouble()).toFloat().coerceAtLeast(0.0001f)
        for (i in vector.indices) {
            vector[i] /= norm
        }
        return vector
    }

    private fun cosineSimilarity(v1: FloatArray, v2: FloatArray): Float {
        var dot = 0f
        val len = minOf(v1.size, v2.size)
        for (i in 0 until len) {
            dot += v1[i] * v2[i]
        }
        return dot.coerceIn(-1f, 1f)
    }

    /**
     * Performs instant vector semantic search over stored memories and graph relations.
     */
    fun searchSemanticMemory(query: String, topK: Int = 4): List<VectorSearchResult> {
        val start = System.currentTimeMillis()
        val queryEmbedding = computeLocalEmbedding(query)

        val currentNodes = _nodes.value
        val currentEdges = _edges.value

        val ranked = currentNodes.map { node ->
            val score = cosineSimilarity(queryEmbedding, node.embedding)
            val connectedIds = currentEdges.filter { it.sourceId == node.id }.map { it.targetId }
            val connected = currentNodes.filter { connectedIds.contains(it.id) }
            VectorSearchResult(node, score, connected)
        }.sortedByDescending { it.similarityScore }
            .take(topK)

        _lastSearchLatencyMs.value = System.currentTimeMillis() - start
        return ranked
    }

    /**
     * Ingests a new entity and automatically connects it to existing context.
     */
    fun ingestMemoryEntity(label: String, category: String, relatedLabel: String? = null, relationship: String = "RELATES_TO") {
        scope.launch {
            val embedding = computeLocalEmbedding(label)
            val newNode = KnowledgeNode(
                label = label,
                category = category,
                embedding = embedding
            )

            val updatedNodes = _nodes.value.toMutableList()
            updatedNodes.add(newNode)

            val updatedEdges = _edges.value.toMutableList()
            if (!relatedLabel.isNullOrBlank()) {
                val existingRelated = updatedNodes.firstOrNull { it.label.equals(relatedLabel, ignoreCase = true) }
                if (existingRelated != null) {
                    updatedEdges.add(KnowledgeEdge(newNode.id, existingRelated.id, relationship))
                }
            }

            _nodes.value = updatedNodes
            _edges.value = updatedEdges
            _totalMemoryVectors.value = updatedNodes.size
            saveGraphToStorage()
        }
    }

    private fun seedDefaultKnowledgeGraph() {
        val defaultNodes = listOf(
            KnowledgeNode(id = "user_node", label = "Master Operator", category = "PERSON", embedding = computeLocalEmbedding("Master Operator User")),
            KnowledgeNode(id = "max_node", label = "MAX AI Co-Pilot", category = "AI_CORE", embedding = computeLocalEmbedding("MAX AI Co-Pilot Assistant")),
            KnowledgeNode(id = "inshake_node", label = "INSHAKE Cyber System", category = "PROJECT", embedding = computeLocalEmbedding("INSHAKE Cyber System")),
            KnowledgeNode(id = "telecom_node", label = "Smart Telecom Screening", category = "DEVICE", embedding = computeLocalEmbedding("Smart Telecom Screening Call Receptionist")),
            KnowledgeNode(id = "arduino_node", label = "Arduino Hardware Bridge", category = "HARDWARE", embedding = computeLocalEmbedding("Arduino Hardware Bridge USB Serial")),
            KnowledgeNode(id = "satellite_node", label = "Orbital Satellite Tracking", category = "SPACE", embedding = computeLocalEmbedding("Orbital Satellite Tracking GPS Telemetry"))
        )

        val defaultEdges = listOf(
            KnowledgeEdge("user_node", "inshake_node", "COMMANDS"),
            KnowledgeEdge("inshake_node", "max_node", "EXECUTES_THROUGH"),
            KnowledgeEdge("max_node", "telecom_node", "MANAGES"),
            KnowledgeEdge("max_node", "arduino_node", "CONTROLS_USB"),
            KnowledgeEdge("max_node", "satellite_node", "MONITORS_ORBIT")
        )

        _nodes.value = defaultNodes
        _edges.value = defaultEdges
        _totalMemoryVectors.value = defaultNodes.size
        saveGraphToStorage()
    }

    private fun saveGraphToStorage() {
        try {
            val root = JSONObject()
            val nodesArr = JSONArray()
            _nodes.value.forEach { n ->
                nodesArr.put(JSONObject().apply {
                    put("id", n.id)
                    put("label", n.label)
                    put("category", n.category)
                    put("confidence", n.confidence.toDouble())
                    put("timestamp", n.timestamp)
                })
            }
            val edgesArr = JSONArray()
            _edges.value.forEach { e ->
                edgesArr.put(JSONObject().apply {
                    put("sourceId", e.sourceId)
                    put("targetId", e.targetId)
                    put("relationship", e.relationship)
                    put("weight", e.weight.toDouble())
                })
            }
            root.put("nodes", nodesArr)
            root.put("edges", edgesArr)

            val file = File(context.filesDir, GRAPH_STORAGE_FILE)
            file.writeText(root.toString())
        } catch (e: Exception) {
            Log.e(TAG, "Error saving knowledge graph", e)
        }
    }

    private fun loadGraphFromStorage() {
        try {
            val file = File(context.filesDir, GRAPH_STORAGE_FILE)
            if (!file.exists()) return
            val jsonText = file.readText()
            val root = JSONObject(jsonText)

            val loadedNodes = mutableListOf<KnowledgeNode>()
            val nodesArr = root.optJSONArray("nodes") ?: JSONArray()
            for (i in 0 until nodesArr.length()) {
                val obj = nodesArr.getJSONObject(i)
                val label = obj.getString("label")
                loadedNodes.add(
                    KnowledgeNode(
                        id = obj.getString("id"),
                        label = label,
                        category = obj.optString("category", "TOPIC"),
                        embedding = computeLocalEmbedding(label),
                        confidence = obj.optDouble("confidence", 0.95).toFloat(),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }

            val loadedEdges = mutableListOf<KnowledgeEdge>()
            val edgesArr = root.optJSONArray("edges") ?: JSONArray()
            for (i in 0 until edgesArr.length()) {
                val obj = edgesArr.getJSONObject(i)
                loadedEdges.add(
                    KnowledgeEdge(
                        sourceId = obj.getString("sourceId"),
                        targetId = obj.getString("targetId"),
                        relationship = obj.getString("relationship"),
                        weight = obj.optDouble("weight", 1.0).toFloat()
                    )
                )
            }

            _nodes.value = loadedNodes
            _edges.value = loadedEdges
            _totalMemoryVectors.value = loadedNodes.size
        } catch (e: Exception) {
            Log.e(TAG, "Error loading knowledge graph", e)
        }
    }
}
