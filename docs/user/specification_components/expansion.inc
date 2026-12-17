.. _sec-expansion:

Expansion
---------

An expansion call is replaced by generated MaBL before interpretation. Import
the plugin and call its declared function with ``expand``. For example, after
creating the component array and time variables:

.. code-block:: none

    import Initializer;
    import FixedStep;
    // Inside the simulation block, with components and times already defined:
    @Config("@file: config.json");
    Initializer.expand initialize(components, START_TIME, END_TIME, true);
    FixedStep.expand fixedStep(components, STEP_SIZE, START_TIME, END_TIME);

The initializer needs an FMI framework configuration containing the FMUs and
connections. See the complete example at
``maestro/src/test/resources/specifications/full/initialize_fixedstep_singleWaterTank``
and :doc:`../dev/plugins/expansion` for the plugin catalogue and extension API.
Use ``--dump-intermediate`` with ``import`` or ``interpret`` to inspect
intermediate specifications.
