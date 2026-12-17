Plugins
========

Maestro has two distinct extension mechanisms. Expansion plugins generate MaBL
statements before execution; interpreter plugins provide values and functions
when the resulting specification runs. A plugin used during expansion need not
be present at runtime, but runtime modules used by its generated code must be.
The pages below describe the built-in plugins and their extension points.

.. toctree::
   :glob:
   :maxdepth: 2

   *

   