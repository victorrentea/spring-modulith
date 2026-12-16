# spring-modulith: rules for coding agents

A modular monolith: each top-level package under `victor.training.modulith` is a module
(catalog, customer, inventory, order, payment, shipping, notification; `shared` is a shared kernel).

Each module is also a **Maven module** (a folder with its own `pom.xml`), still deployed as ONE app:

- `app` depends on all the others: it holds `ModulithApp`, the configuration and all the tests.
- A module's `pom.xml` lists only the modules whose classes it uses directly. Adding one is an
  architecture decision, not a quick fix for a compilation error. Maven refuses cycles.
- Maven does not hide `impl` packages, and dependencies are transitive: the architecture tests
  are still needed.

## Encapsulate every module as much as possible

- A module's **root package is its public face**: only what OTHER modules need to reference lives
  there: its `XxxInternalApi` (the single entry point other modules call), the events it publishes,
  the `XxxSpi` interfaces it needs others to implement, and the DTOs/enums those carry.
- **Everything else is hidden** in sub-packages (`impl`, `in.rest`, `out.infra`, ...): entities,
  repositories, REST controllers, webhooks, Feign clients and their config, services, initial data.
- Name the entry point `<Module>InternalApi` (e.g. `OrderInternalApi`, `InventoryInternalApi`),
  never `XxxService`.
- Other modules talk to a module only through its root package; never import another module's
  sub-packages. No cycles: if two modules need each other,
  invert one dependency: the core module defines an interface ending in `Spi` in ITS root package, and
  the supporting module (replaceable, possibly one of many) implements it in its `impl`
  (e.g. `order.PaymentSpi`, implemented by payment).
- Each module enables only its own Feign clients (its own `@EnableFeignClients(clients = ...)` config).

`ArchSpringModulithTest` and `ArchUnitTest` enforce this: run them after every change.

## Done means

- `mvn clean test` (without `-q`: it hides compiler warnings) is green.
- Zero compiler warnings: the build fails on any (`-Xlint:all` + `failOnWarning` in `pom.xml`).
