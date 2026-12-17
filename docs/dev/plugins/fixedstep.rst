Fixed Step Plugin
=================

``FixedStep`` is the older FMI 2 fixed-step expansion plugin. Its
``fixedStep`` and ``fixedStepWithBuilder`` functions accept an array of
components, a step size, a start time and an end time. The generated MaBL
performs the simulation steps and exchanges connected values.

See ``plugins/fixedstep/src/main/java/org/intocps/maestro/plugin/FixedStep.java``
for the declarations and implementation. The newer ``JacobianStepBuilder``
also supports fixed-step generation, as well as variable-step and model
transfer variants; it is a separate plugin with different function signatures.