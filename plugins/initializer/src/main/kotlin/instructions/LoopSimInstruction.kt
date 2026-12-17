package org.intocps.maestro.plugin.initializer.instructions

import org.intocps.maestro.ast.node.PStm
import org.intocps.maestro.ast.MableAstFactory
import org.intocps.maestro.ast.node.AFloatNumericPrimitiveType
import org.intocps.maestro.ast.node.ARealNumericPrimitiveType
import org.intocps.maestro.framework.fmi2.api.FmiBuilder
import org.intocps.maestro.framework.fmi2.api.mabl.BooleanBuilderFmi2Api
import org.intocps.maestro.framework.fmi2.api.mabl.MathBuilderFmi2Api
import org.intocps.maestro.framework.fmi2.api.mabl.PredicateFmi2Api
import org.intocps.maestro.framework.fmi2.api.mabl.scoping.DynamicActiveBuilderScope
import org.intocps.maestro.framework.fmi2.api.mabl.variables.IntVariableFmi2Api
import org.intocps.maestro.framework.fmi2.api.mabl.variables.DoubleVariableFmi2Api
import org.intocps.maestro.framework.fmi2.api.mabl.variables.ArrayVariableFmi2Api
import org.intocps.maestro.framework.fmi2.api.mabl.variables.VariableFmi2Api
import org.intocps.maestro.framework.fmi2.api.mabl.values.IntExpressionValue
import org.intocps.maestro.plugin.ExpandException

class LoopSimInstruction(
    scope: DynamicActiveBuilderScope,
    private val maxStepAcceptAttempts: FmiBuilder.IntVariable<PStm>,
    private val absoluteTolerance: FmiBuilder.DoubleVariable<PStm>,
    private val relativeTolerance: FmiBuilder.DoubleVariable<PStm>,
    simulationActions: List<CoSimInstruction>,
    private val readInitialOutputs: () -> List<VariableFmi2Api<*>>,
    private val booleanLogic: BooleanBuilderFmi2Api,
    private val math: MathBuilderFmi2Api
) : ComplexCoSimInstruction(simulationActions, scope) {


    override fun perform() {
        val dynamicScope = scope as DynamicActiveBuilderScope
        val outputs = readInitialOutputs()
        if (outputs.any { it is ArrayVariableFmi2Api<*> }) {
            throw ExpandException("Initialization convergence for array-valued outputs is not supported")
        }
        val remaining = dynamicScope.copy("remainingIterations", maxStepAcceptAttempts as IntVariableFmi2Api)
        val converged = dynamicScope.store("hasConverged", false)
        val loop = dynamicScope.enterWhile(
            converged.toPredicate().not().and(remaining.toMath().greaterThan(IntExpressionValue.of(0)))
        )
        val previous = outputs.map { dynamicScope.copy("previousOutput", it) }
        simulationActions.forEach { it.perform() }
        val comparisons = outputs.zip(previous).map { (current, old) ->
            if (current.type is ARealNumericPrimitiveType) {
                math.checkConvergence(current, old, absoluteTolerance, relativeTolerance)
            } else if (current.type is AFloatNumericPrimitiveType) {
                math.checkConvergence(
                    DoubleVariableFmi2Api(null, null, null, null, current.exp),
                    DoubleVariableFmi2Api(null, null, null, null, old.exp),
                    absoluteTolerance, relativeTolerance
                )
            } else {
                PredicateFmi2Api(MableAstFactory.newEqual(current.exp, old.exp))
            }
        }
        converged.setValue(booleanLogic.allTrue("convergence", comparisons))
        remaining.decrement()
        loop.leave()
        dynamicScope.enterIf(converged.toPredicate().not()).enterThen().apply {
            add(MableAstFactory.newError(MableAstFactory.newAStringLiteralExp("Initialization did not converge")))
            leave()
        }
    }
}