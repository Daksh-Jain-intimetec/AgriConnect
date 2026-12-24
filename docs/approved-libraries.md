# Approved libraries (requirements 11.1)

Adding anything not on this list needs team approval and an entry here.

| Library | Used for |
|---------|----------|
| Java 21 | Language; records for value objects and DTOs |
| Spring Boot 3.5 web starter | REST controllers, dependency wiring |
| Spring Data JPA / Hibernate | Entity mapping (adapters only; domain stays framework-free) |
| MySQL Connector/J | Database driver |
| Spring Security + OAuth2 resource server | BCrypt hashing, JWT signing and verification |
| Flyway (+ flyway-mysql) | Versioned migrations |
| JUnit 5 | Tests. Mockito is excluded in `pom.xml`; tests use hand-written fakes in `src/test/.../support` |
| React, React DOM | UI |
| React Router | Routing |
| Vite | Build and dev server |
| Vitest, React Testing Library, jsdom | Front-end tests |

Deliberately not used: Lombok, MapStruct, Mockito, Testcontainers, Axios, Redux, UI kits, ML libraries,
Swagger codegen, Playwright, report/PDF/Excel libraries.

Excel exports are written by `reporting/domain/XlsxWriter` using `java.util.zip` from the JDK, so no spreadsheet library is needed. Icons are inline SVG in `frontend/src/components/Icon.jsx`, so no icon library is needed either.
