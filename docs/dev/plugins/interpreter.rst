Interpreter Plugins
===================

Interpreter plugins provide runtime module values for MaBL ``load`` calls.
The corresponding module declaration is needed for type checking; loading and
unloading a value invokes its lifecycle handler. The user-facing syntax and a
working example are described in :ref:`sec-runtime_plugins`.

Built-in handlers
-----------------

``DefaultExternalValueFactory`` registers common handlers and discovers
additional annotated handlers lazily under ``org.intocps.maestro``:

* ``FMI2``, ``FMI3`` and ``JFMI2`` load FMU implementations; ``FMI2`` and
  ``FMI3`` expose the corresponding FMI interfaces.
* ``DataWriter`` writes simulation data, while ``CSV`` reads CSV data.
* ``Logger`` and ``ConsolePrinter`` provide diagnostics and console output.
* ``Math``, ``BooleanLogic`` and ``ArrayUtil`` provide utility operations.
* ``MEnv`` reads named values from runtime JSON; see :ref:`menv_runtime`.
* ``VariableStep`` and ``DerivativeEstimator`` support step-size and derivative
  calculations; ``RealTime`` supports real-time execution.
* ``SimulationControl`` and ``ModelTransition`` support execution control and
  model transitions. ``JavaClasspathLoader`` supports Java-backed modules.

The handler name is the name passed to ``load``; the MaBL module declaration
determines which methods can be called. Declarations for the common modules are
under ``typechecker/src/main/resources/org/intocps/maestro/typechecker``.
Some handlers require runtime configuration or specific load arguments.

Implementing a handler
----------------------

Implement ``IValueLifecycleHandler`` (or extend ``BaseLifecycleHandler``),
annotate the class with ``@ValueLifecycle(name = "...")``, and implement
``instantiate`` to return the module value or an error. Implement ``destroy``
when unloading must release resources, and provide the matching MaBL module
declaration for type checking. For automatically discovered handlers the default
factory supports constructors taking ``(File, Function)``, ``(File)``, or no
arguments. Handlers needing other dependencies can instead be registered on the
factory explicitly. ``ConsolePrinterLifecycleHandler`` and
``ConsolePrinterValue`` are small examples.