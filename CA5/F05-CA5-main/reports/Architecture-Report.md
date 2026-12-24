\# CA5 — Architecture Testing Report



\## 1. Introduction



The purpose of this section is to evaluate and improve the architecture of the ScreenLog application using ArchUnit and JUnit 5.



\## 2. Architecture Rules



| Rule | Purpose |

|---|---|

| Layered Architecture | Ensures dependencies follow the permitted direction between application layers. |

| Repository Naming Convention | Ensures repository classes follow a consistent naming convention. |

| Controller Package Convention | Ensures controllers are located in the appropriate package. |

| No Field Injection | Encourages constructor injection and explicit dependencies in service classes. |



\## 3. Identified Violations and Corrections



\### 3.1. Layered Architecture



`CatalogController` directly depended on `MediaTitleRepository` through a field, constructor parameter and method call.



To resolve this violation, the repository dependency was removed from the controller. A `getCatalogSize()` method was added to `CatalogService`, allowing the controller to retrieve the catalog size through the service layer.



\### 3.2. Repository Naming Convention



The `InMemoryMediaTitleStore` class did not end with `Repository`.



The class, source file and constructor were renamed to `InMemoryMediaTitleRepository`.



\### 3.3. Controller Package Convention



`CatalogMetricsController` was annotated with `@RestController` but was located in the `service` package.



The class was moved to the `web.controller` package, and its package declaration and imports were updated.



\### 3.4. No Field Injection



`FeaturedTitlesService` used `@Autowired` directly on its `mediaTitleRepository` field.



Field injection was replaced with constructor injection, and the repository field was declared as `final`.



\## 4. Test Results



The architecture tests were executed using the Maven Wrapper and Java 21.



| Result | Before corrections | After corrections |

|---|---:|---:|

| Total tests | 4 | 4 |

| Passed | 0 | 4 |

| Failed | 4 | 0 |

| Errors | 0 | 0 |

| Skipped | 0 | 0 |

| Build status | FAILURE | SUCCESS |

| Pass rate | 0% | 100% |



The execution logs are provided in `architecture-before.txt` and `architecture-after.txt`.



\## 5. Conclusion



All four identified architecture violations were corrected, and all ArchUnit tests passed after a clean build.



The changes improve separation of responsibilities, naming consistency and dependency management while retaining the existing application logic. Functional behavior will be further verified during end-to-end testing.

