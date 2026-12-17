Expansion Plugins
=================

Expansion plugins replace ``expand`` calls with MaBL statements during
specification generation. The plugin also declares the MaBL functions it
accepts, and may contribute runtime configuration. See :ref:`sec-expansion` for
a call example.

Built-in expansion plugins
--------------------------

* ``Initializer`` creates FMI initialization code from the simulation
  environment, connections and parameter configuration. It exposes
  ``initialize``, ``initialize_transfer`` and ``initialize23``; see
  :doc:`initializer`.
* ``FixedStep`` provides the older FMI 2 ``fixedStep`` and
  ``fixedStepWithBuilder`` expansions; see :doc:`fixedstep`.
* ``JacobianStepBuilder`` generates FMI 2 fixed- and variable-step simulation
  loops, including model transfer, optional rollback and logging.
  ``JacobianStepBuilder3`` provides the mixed FMI 2/FMI 3 variant.
* ``Sigver`` expands ``executeAlgorithm`` from a scenario master model.
* ``DebugLogging`` expands calls to enable or disable FMI 2 debug logging.
* ``TypeConverter`` generates conversions between boolean, integer and real
  values.
* ``SomePlugin`` and ``DemoBuilderPlugin`` are examples in ``plugins/demo``,
  not general-purpose simulation algorithms.

The topological sorting and verification suite modules provide supporting
algorithms and verification resources; they are not expansion calls in their
own right.

Implementing a plugin
---------------------

Implement ``IMaestroExpansionPlugin``, normally by extending
``BasicMaestroExpansionPlugin`` in ``plugins/api``. Provide a public no-argument
constructor, a name and version, and an imported MaBL module declaration with
the functions to expand. Annotate the class with ``@SimulationFramework`` to
select the supported framework.

Implement the appropriate ``expand`` or ``expandWithRuntimeAddition`` method
to generate statements, and use the provided error reporter or throw
``ExpandException`` for expansion failures. The builder overload receives a
shared FMI builder; the raw overload returns a statement list. Override
``requireConfig`` and ``parseConfig`` when the plugin needs configuration.
Runtime additions are merged into the runtime configuration by module name.
See ``plugins/demo`` for both raw and builder examples.

``PluginFactory`` scans the ``org.intocps.maestro`` package on the classpath
and instantiates matching plugins. Classes outside that package are not found by
this scan. The known multiple-classpath-entry limitation is tracked in #402;
test an external plugin with the actual deployment classpath.
