# spring-modulith: rules for coding agents

A modular monolith: each top-level package under `victor.training.modulith` is a module
(catalog, customer, inventory, order, payment, shipping, notification; `shared` is a shared kernel).

## Encapsulate every module as much as possible

- A module's **root package is its public face**: only what OTHER modules need to reference lives
  there: its `XxxInternalApi` (the single entry point other modules call), the events it publishes,
  the `XxxSpi` interfaces it needs others to implement, and the DTOs/enums those carry.
- **Everything else is hidden** in sub-packages (`impl`, `in.rest`, `out.infra`, ...): entities,
  repositories, REST controllers, webhooks, Feign clients and their config, services, initial data.
- Name the entry point `<Module>InternalApi` (e.g. `PaymentInternalApi`, `InventoryInternalApi`),
  never `XxxService`.
- Other modules talk to a module only through its root package; never import another module's
  sub-packages. No cycles: to call back a module that already
  calls you, invert the dependency: define an interface ending in `Spi` in YOUR root package and let the
  other module implement it in its `impl` (e.g. `PaymentResultSpi`, implemented by order).
- Each module enables only its own Feign clients (its own `@EnableFeignClients(clients = ...)` config).

`ArchSpringModulithTest` and `ArchUnitTest` enforce this: run them after every change.

## Done means

- `mvn clean test` (without `-q`: it hides compiler warnings) is green.
- Zero compiler warnings: the build fails on any (`-Xlint:all` + `failOnWarning` in `pom.xml`).
