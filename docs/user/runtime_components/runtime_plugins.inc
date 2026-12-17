.. _sec-runtime_plugins:

Runtime Plugins
---------------

Runtime modules supply functions to the interpreter. Import the module
declaration, load an instance, call its functions, and unload it when finished.
For example:

.. code-block:: c

    import ConsolePrinter;
    // Inside the simulation block:
    ConsolePrinter console = load("ConsolePrinter");
    console.println("Value: %d", 42);
    unload(console);

See the complete :ref:`ConsolePrinter_mabl-spec` example and
:doc:`../dev/plugins/interpreter` for the built-in handlers and extension API.
Unlike expansion plugins, runtime modules must be available to the interpreter
when the generated specification executes.
