package org.intocps.maestro;

import org.apache.commons.io.IOUtils;
import org.intocps.maestro.ast.display.PrettyPrinter;
import org.intocps.maestro.core.messages.ErrorReporter;
import org.intocps.maestro.framework.core.IRelation;
import org.intocps.maestro.interpreter.DefaultExternalValueFactory;
import org.intocps.maestro.interpreter.MableInterpreter;
import org.intocps.maestro.testutils.FmuTestModelRepository;
import org.intocps.maestro.testutils.RequiresFmu;
import org.intocps.maestro.testutils.TestFmu;
import org.intocps.maestro.typechecker.TypeChecker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

@RequiresFmu({TestFmu.MASS_SPRING_DAMPER_1, TestFmu.MASS_SPRING_DAMPER_2})
class InitializerCyclicFmuTest {
    @TempDir
    Path directory;

    @Test
    void initializesConnectedFmusWithACyclicDependency() throws Exception {
        Path fmuDirectory = Files.createDirectory(directory.resolve("FMUs with spaces"));
        Path first = fmuDirectory.resolve("MassSpringDamper1.fmu");
        createCyclicModel(FmuTestModelRepository.cachePath(TestFmu.MASS_SPRING_DAMPER_1), first);
        Path second = FmuTestModelRepository.cachePath(TestFmu.MASS_SPRING_DAMPER_2).toAbsolutePath();
        Path source = Path.of("src/test/resources/specifications/full/initialize_fixedstep_unfold_loop");

        for (String file : List.of("env.json", "config.json", "fixedstep_single_wt.mabl")) {
            String content = Files.readString(source.resolve(file))
                    .replace("target/online-cache/test-fmus/MassSpringDamper1.fmu", first.toUri().toASCIIString())
                    .replace("target/online-cache/test-fmus/MassSpringDamper2.fmu", second.toUri().toASCIIString());
            Files.writeString(directory.resolve(file), content);
        }

        var reporter = new ErrorReporter();
        var mabl = new Mabl(directory.toFile(), directory.toFile());
        mabl.setReporter(reporter);
        mabl.parse(List.of(directory.resolve("fixedstep_single_wt.mabl").toFile()));
        var dependencies = mabl.getSimulationEnv().getRelations("i2").stream()
                .filter(r -> r.getOrigin() == IRelation.InternalOrExternal.Internal && r.getSource().getName().equals("fk"))
                .flatMap(r -> r.getTargets().values().stream()).map(v -> v.getName()).collect(Collectors.toSet());
        assertEquals(Set.of("x1", "v1"), dependencies);
        mabl.expand();
        var types = mabl.typeCheck();
        assertEquals(0, reporter.getErrorCount());
        String expanded = PrettyPrinter.print(mabl.getMainSimulationUnit());
        assertEquals(1, expanded.split("bool hasConverged", -1).length - 1);
        new MableInterpreter(new DefaultExternalValueFactory(directory.toFile(), name -> TypeChecker.findModule(types.getValue(), name),
                IOUtils.toInputStream(mabl.getRuntimeDataAsJsonString(), StandardCharsets.UTF_8))).execute(mabl.getMainSimulationUnit());
    }

    @Test
    void retainsMultipleExternalTargetsOnTheSameInstance() throws Exception {
        Path first = FmuTestModelRepository.cachePath(TestFmu.MASS_SPRING_DAMPER_1).toAbsolutePath();
        Path second = FmuTestModelRepository.cachePath(TestFmu.MASS_SPRING_DAMPER_2).toAbsolutePath();
        Path source = Path.of("src/test/resources/specifications/full/initialize_fixedstep_unfold_loop");
        for (String file : List.of("env.json", "config.json", "fixedstep_single_wt.mabl")) {
            String content = Files.readString(source.resolve(file))
                    .replace("target/online-cache/test-fmus/MassSpringDamper1.fmu", first.toUri().toASCIIString())
                    .replace("target/online-cache/test-fmus/MassSpringDamper2.fmu", second.toUri().toASCIIString());
            if (file.equals("env.json")) {
                content = content.replace("\"{m2}.i2.x1\"\n    ],\n    \"{m1}.i1.v1\": [\n      \"{m2}.i2.v1\"",
                        "\"{m2}.i2.x1\", \"{m2}.i2.v1\"");
            }
            Files.writeString(directory.resolve(file), content);
        }
        var mabl = new Mabl(directory.toFile(), directory.toFile());
        mabl.setReporter(new ErrorReporter());
        mabl.parse(List.of(directory.resolve("fixedstep_single_wt.mabl").toFile()));
        var targets = mabl.getSimulationEnv().getRelations("i1").stream()
                .filter(r -> r.getOrigin() == IRelation.InternalOrExternal.External && r.getSource().getName().equals("x1"))
                .flatMap(r -> r.getTargets().values().stream()).map(v -> v.getName()).collect(Collectors.toSet());
        assertEquals(Set.of("x1", "v1"), targets);
    }

    private static void createCyclicModel(Path source, Path destination) throws IOException {
        boolean updated = false;
        try (ZipInputStream input = new ZipInputStream(Files.newInputStream(source));
             ZipOutputStream output = new ZipOutputStream(Files.newOutputStream(destination))) {
            ZipEntry entry;
            while ((entry = input.getNextEntry()) != null) {
                output.putNextEntry(new ZipEntry(entry.getName()));
                byte[] data = input.readAllBytes();
                if (entry.getName().equals("modelDescription.xml")) {
                    String xml = new String(data, StandardCharsets.UTF_8);
                    String changed = xml.replace("<Unknown index=\"5\" dependencies=\"\" />",
                            "<Unknown index=\"5\" dependencies=\"1\" />");
                    assertNotEquals(xml, changed);
                    data = changed.getBytes(StandardCharsets.UTF_8);
                    updated = true;
                }
                output.write(data);
                output.closeEntry();
            }
        }
        assertTrue(updated);
    }
}
