package io.appfactory.ohmbench.domain.engine

import io.appfactory.ohmbench.domain.model.BatteryLifeResult
import io.appfactory.ohmbench.domain.model.PcbTraceResult
import kotlin.math.PI
import kotlin.math.pow

object PcbBatteryEngine {
    private const val K_EXTERNAL = 0.048
    private const val K_INTERNAL = 0.024
    private const val B_EXP = 0.44
    private const val C_EXP = 0.725
    private const val MIL_TO_MM = 0.0254
    private const val OZ_TO_MIL_THICKNESS = 1.378

    fun solvePcbTrace(
        currentAmps: Double,
        tempRiseC: Double = 10.0,
        copperWeightOz: Double = 1.0,
        viaDrillMm: Double = 0.3,
    ): PcbTraceResult? {
        val valid = allPositive(currentAmps, tempRiseC, copperWeightOz, viaDrillMm)
        return if (!valid) {
            null
        } else {
            val thicknessMil = copperWeightOz * OZ_TO_MIL_THICKNESS
            val extArea = (currentAmps / (K_EXTERNAL * tempRiseC.pow(B_EXP))).pow(1.0 / C_EXP)
            val intArea = (currentAmps / (K_INTERNAL * tempRiseC.pow(B_EXP))).pow(1.0 / C_EXP)
            val extWidthMil = extArea / thicknessMil
            val intWidthMil = intArea / thicknessMil
            val viaDrillMil = viaDrillMm / MIL_TO_MM
            val viaBarrelAreaMilSq = PI * (viaDrillMil + 1.0)
            val viaCurrentA = K_EXTERNAL * tempRiseC.pow(B_EXP) * viaBarrelAreaMilSq.pow(C_EXP)
            PcbTraceResult(
                externalWidthMil = extWidthMil,
                externalWidthMm = extWidthMil * MIL_TO_MM,
                internalWidthMil = intWidthMil,
                internalWidthMm = intWidthMil * MIL_TO_MM,
                crossSectionMilSq = extArea,
                viaCurrentCapacityA = viaCurrentA,
            )
        }
    }

    fun solveBatteryLife(
        capacityMah: Double,
        activeCurrentMa: Double,
        sleepCurrentMa: Double = 0.0,
        activeDutyPercent: Double = 100.0,
        efficiencyFactor: Double = 0.85,
    ): BatteryLifeResult? {
        val valid = allPositive(capacityMah, activeCurrentMa) && sleepCurrentMa.isFinite() && sleepCurrentMa >= 0.0
        val duty = activeDutyPercent.coerceIn(1.0, 100.0) / 100.0
        val eff = efficiencyFactor.coerceIn(0.5, 1.0)
        val avgCurrentMa = activeCurrentMa * duty + sleepCurrentMa * (1.0 - duty)
        return if (!valid || avgCurrentMa <= 0.0) {
            null
        } else {
            val effectiveMah = capacityMah * eff
            val hours = effectiveMah / avgCurrentMa
            BatteryLifeResult(
                estimatedHours = hours,
                estimatedDays = hours / 24.0,
                effectiveCapacityMah = effectiveMah,
            )
        }
    }

    private fun allPositive(vararg values: Double): Boolean = values.all { it.isFinite() && it > 0.0 }
}
