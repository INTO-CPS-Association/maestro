Initialization and stabilisation
================================

The ``Initializer`` expansion enters the FMUs' initialization modes and
generates get/set operations in dependency order. For a cyclic group of
connected scalar variables, it reads initial output values and repeats the
group's operations until the outputs converge or the iteration limit is reached.
The output values from one pass are used by the next pass.

For real and float outputs, the convergence test is the runtime ``Math.isClose``
comparison:

.. code-block:: text

   abs(current - previous) <= absoluteTolerance + relativeTolerance * abs(previous)

Boolean, integer and string outputs must compare equal. All outputs in the group
must converge. A non-converging group causes an initialization error rather than
continuing with unverified values. Array-valued outputs in a cyclic group are
not currently supported.

Initializer configuration
-------------------------

The JSON object supplied through ``@Config`` may contain:

.. code-block:: json

   {
     "parameters": {},
     "stabilisation": true,
     "fixedPointIteration": 5,
     "absoluteTolerance": 0.1,
     "relativeTolerance": 0.1
   }

``fixedPointIteration`` is the maximum number of passes for each cyclic group
and defaults to 5. It must be positive. ``absoluteTolerance`` and
``relativeTolerance`` default to 0.2 and 0.1 respectively and must be finite
and non-negative.

When ``stabilisation`` is true, the initializer additionally repeats the
complete ordered set of initialization operations ``fixedPointIteration``
times; its default is false. Cyclic groups have their own bounded convergence
loop regardless of that flag. This initialization setting is distinct from
the stabilisation option used by the simulation step algorithm.

The ``parameters`` object contains any desired FMU start-value overrides,
keyed by fully qualified variable name. See
``maestro/src/test/resources/specifications/full/initialize_singleWaterTank``
for a complete initializer configuration and environment example.
