package org.intocps.maestro;

import org.antlr.v4.runtime.CharStreams;
import org.intocps.maestro.ast.NodeCollector;
import org.intocps.maestro.ast.display.PrettyPrinter;
import org.intocps.maestro.ast.node.AImportedModuleCompilationUnit;
import org.intocps.maestro.ast.node.ARootDocument;
import org.intocps.maestro.core.messages.ErrorReporter;
import org.intocps.maestro.framework.fmi2.api.mabl.MablApiBuilder;
import org.intocps.maestro.framework.fmi2.api.mabl.scoping.DynamicActiveBuilderScope;
import org.intocps.maestro.interpreter.DefaultExternalValueFactory;
import org.intocps.maestro.interpreter.ErrorException;
import org.intocps.maestro.interpreter.MableInterpreter;
import org.intocps.maestro.parser.MablParserUtil;
import org.intocps.maestro.plugin.ExpandException;
import org.intocps.maestro.plugin.initializer.instructions.CoSimInstruction;
import org.intocps.maestro.plugin.initializer.instructions.LoopSimInstruction;
import org.intocps.maestro.typechecker.TypeChecker;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Vector;

import static org.intocps.maestro.ast.MableAstFactory.*;
import static org.junit.jupiter.api.Assertions.*;

class InitializerConvergenceTest {
    @Test
    void convergesUsingConfiguredTolerance() throws Exception {
        assertDoesNotThrow(() -> execute(3, 0.3, 0.0, 2));
    }

    @Test
    void convergesOnLastAllowedIteration() throws Exception {
        assertDoesNotThrow(() -> execute(2, 0.3, 0.0, 2));
    }

    @Test
    void convergesUsingRelativeTolerance() throws Exception {
        assertDoesNotThrow(() -> execute(2, 0.0, 0.5, 2));
    }

    @Test
    void failsWhenIterationLimitIsExhausted() {
        ErrorException error = assertThrows(ErrorException.class, () -> execute(1, 0.3, 0.0, 1));
        assertTrue(error.getMessage().contains("Initialization did not converge"));
    }

    @Test
    void failsWhenNoIterationsAreAllowed() {
        ErrorException error = assertThrows(ErrorException.class, () -> execute(0, 0.3, 0.0, 0));
        assertTrue(error.getMessage().contains("Initialization did not converge"));
    }

    @Test
    void detectsChangingFloatOutput() throws Exception {
        assertThrows(ErrorException.class, () -> execute(1, 0.0, 0.0, 1, true));
        assertDoesNotThrow(() -> execute(2, 0.0, 0.0, 2, true));
    }

    @Test
    void rejectsArrayOutputs() {
        MablApiBuilder builder = new MablApiBuilder(new MablApiBuilder.MablSettings());
        DynamicActiveBuilderScope scope = builder.getDynamicScope();
        var max = scope.store("maxIterations", 2);
        var absolute = scope.store("absoluteTolerance", 0.0);
        var relative = scope.store("relativeTolerance", 0.0);
        var output = scope.store("output", new Double[]{1.0, 2.0});
        var loop = new LoopSimInstruction(scope, max, absolute, relative, List.of(),
                () -> List.of(output), builder.getBooleanBuilder(), builder.getMathBuilder());
        assertThrows(ExpandException.class, loop::perform);
    }

    private void execute(int maxIterations, double tolerance, double relativeTolerance, int expectedIterations) throws Exception {
        execute(maxIterations, tolerance, relativeTolerance, expectedIterations, false);
    }

    private void execute(int maxIterations, double tolerance, double relativeTolerance, int expectedIterations, boolean floatOnly) throws Exception {
        MablApiBuilder.MablSettings settings = new MablApiBuilder.MablSettings();
        settings.fmiErrorHandlingEnabled = false;
        MablApiBuilder builder = new MablApiBuilder(settings);
        DynamicActiveBuilderScope scope = builder.getDynamicScope();
        var max = scope.store("maxIterations", maxIterations);
        var absolute = scope.store("absoluteTolerance", tolerance);
        var relative = scope.store("relativeTolerance", relativeTolerance);
        var output = scope.store("output", 1.0);
        var floatOutput = scope.store("floatOutput", 1.0f);
        var state = scope.store("state", "starting");
        var enabled = scope.store("enabled", false);
        var iterations = scope.store("iterations", 0);
        var math = builder.getMathBuilder();
        var booleanLogic = builder.getBooleanBuilder();

        CoSimInstruction update = new CoSimInstruction() {
            @Override
            public void perform() {
                scope.add(newAAssignmentStm(iterations.getDesignatorClone(), newPlusExp(iterations.getExp().clone(), newAIntLiteralExp(1))));
                if (!floatOnly) {
                    scope.add(newAAssignmentStm(output.getDesignatorClone(), newMultiplyExp(output.getExp(), newARealLiteralExp(0.5))));
                    scope.add(newAAssignmentStm(state.getDesignatorClone(), newAStringLiteralExp("steady")));
                    scope.add(newAAssignmentStm(enabled.getDesignatorClone(), newABoolLiteralExp(true)));
                }
                scope.add(newAAssignmentStm(floatOutput.getDesignatorClone(), newAIntLiteralExp(0)));
            }

            @Override
            public boolean isSimple() {
                return true;
            }
        };
        new LoopSimInstruction(scope, max, absolute, relative, List.of(update),
                () -> List.of(output, floatOutput, state, enabled), booleanLogic, math).perform();
        scope.add(newIf(newNotEqual(iterations.getExp().clone(), newAIntLiteralExp(expectedIterations)),
                newError(newAStringLiteralExp("Incorrect iteration count")), null));

        String text = PrettyPrinter.print(builder.build());
        ARootDocument doc = MablParserUtil.parse(CharStreams.fromString(text));
        ErrorReporter reporter = new ErrorReporter();
        TypeChecker checker = new TypeChecker(reporter);
        List<AImportedModuleCompilationUnit> modules = new ArrayList<>();
        for (String module : TypeChecker.getRuntimeModules()) {
            var resource = TypeChecker.getRuntimeModule(module);
            if (resource != null) {
                var parsed = MablParserUtil.parse(CharStreams.fromStream(resource));
                NodeCollector.collect(parsed, AImportedModuleCompilationUnit.class).ifPresent(modules::addAll);
            }
        }
        ARootDocument declarations = new ARootDocument();
        declarations.setContent(modules);
        assertTrue(checker.typeCheck(List.of(doc, declarations), new Vector<>()),
                () -> "Type checking failed: " + reporter.getErrors() + "\n" + text);
        new MableInterpreter(new DefaultExternalValueFactory(new File("target"), checker::findModule, null)).execute(doc);
    }
}
