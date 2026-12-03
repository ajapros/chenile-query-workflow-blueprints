# Workflow MCP compatibility module

This module adds `workflow-service` and `chenile-mcp` dependencies. It defines no
Java APIs. Since Chenile 2.1.37, StmBodyTypeSelector supplies workflow event
variants through the polymorph contracts in chenile-core. MCP tools and their
schemas are derived from those variants.

Remove the obsolete ProcessIdPolymorph and StmAuthoritiesBuilder beans when
migrating. See https://chenile.org/developer/polymorphic-contracts/ for migration
instructions. The empty compatibility API surface is intentional; consumers can
retain their existing workflow-mcp JAR dependency.
