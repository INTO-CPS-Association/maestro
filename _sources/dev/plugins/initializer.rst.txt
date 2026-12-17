Initializer Plugin
==================

``Initializer`` generates initialization statements for the FMU instances
and connections in the FMI simulation environment. It sets applicable initial
values and parameters, enters initialization mode, orders connection-related
operations using the dependency graph, and exits initialization mode.
``initialize`` accepts FMI 2 components, ``initialize23`` accepts FMI 2 and
FMI 3 instances, and ``initialize_transfer`` supports model transfer.

The ``@Config`` associated with the expansion supplies a JSON object. The
``parameters`` object maps fully qualified variable names such as
``{x1}.crtlInstance.maxlevel`` to values. ``stabilisation``,
``fixedPointIteration``, ``absoluteTolerance`` and ``relativeTolerance`` are
also read by the initializer. The matching environment must describe the
referenced FMUs and connections. An example configuration and specification are
in ``maestro/src/test/resources/specifications/full/initialize_singleWaterTank``.

The implementation is ``plugins/initializer/src/main/kotlin/Initializer.kt``;
its tests and supporting dependency-ordering code are in the same module.