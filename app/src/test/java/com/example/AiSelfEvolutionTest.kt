package com.example

import com.example.data.model.AiCapabilityParser
import com.example.data.model.AiEvolutionReportData
import com.example.data.model.EvolutionMutation
import com.example.data.model.SelfEvolutionPillar
import org.junit.Assert.*
import org.junit.Test

class AiSelfEvolutionTest {

    @Test
    fun testAiEvolutionReportSerializationAndRevertLogic() {
        val mutationKept = EvolutionMutation(
            id = "MUT-01",
            pillar = SelfEvolutionPillar.SELF_EDITING_CONTROL_LOOP.name,
            targetComponent = "System Instruction Scaffolding",
            description = "Tested guardrail mutations",
            baselineScore = 85.0,
            candidateScore = 93.5,
            metricName = "Grounding Precision (%)",
            diffPreview = "+ Strict citation guardrail",
            decision = "KEPT",
            reasoning = "Score improved +8.5%"
        )

        val mutationReverted = EvolutionMutation(
            id = "MUT-02",
            pillar = SelfEvolutionPillar.NEURAL_ARCHITECTURE_SEARCH.name,
            targetComponent = "Model Cascade Routing",
            description = "Experimental aggressive fallback",
            baselineScore = 91.0,
            candidateScore = 86.0,
            metricName = "Reasoning Depth (%)",
            diffPreview = "+ Experimental cascade",
            decision = "REVERTED",
            reasoning = "Metric degraded -5.0%. Cleanly rolled back."
        )

        val report = AiEvolutionReportData(
            cycleId = "EVO-TEST-001",
            timestamp = System.currentTimeMillis(),
            activePillar = "ALL_3_PILLARS",
            currentAiVersion = "v2.5.1",
            nextAiVersion = "v2.5.2-evolved",
            mutations = listOf(mutationKept, mutationReverted),
            overallImprovementPercent = 0.085,
            status = "SUCCESS",
            summary = "1 kept, 1 reverted"
        )

        val json = AiCapabilityParser.serializeEvolutionReport(report)
        assertNotNull(json)
        assertTrue(json.contains("EVO-TEST-001"))
        assertTrue(json.contains("KEPT"))
        assertTrue(json.contains("REVERTED"))

        val parsed = AiCapabilityParser.parseEvolutionReport(json)
        assertNotNull(parsed)
        assertEquals("EVO-TEST-001", parsed?.cycleId)
        assertEquals(2, parsed?.mutations?.size)
        assertEquals("KEPT", parsed?.mutations?.get(0)?.decision)
        assertEquals("REVERTED", parsed?.mutations?.get(1)?.decision)
        assertTrue(parsed?.mutations?.get(1)?.candidateScore ?: 0.0 < parsed?.mutations?.get(1)?.baselineScore ?: 0.0)
    }
}
