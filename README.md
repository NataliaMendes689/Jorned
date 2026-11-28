# Jorned

Course work and self-study outside the degree, including projects from Alura,
Oracle Next Education (ONE) and MCIO.

![.NET](https://img.shields.io/badge/.NET-512BD4?style=flat-square&logo=dotnet&logoColor=white)
![Java](https://img.shields.io/badge/Java-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![JavaScript](https://img.shields.io/badge/JavaScript-F7DF1E?style=flat-square&logo=javascript&logoColor=black)
![SQL](https://img.shields.io/badge/SQL-4169E1?style=flat-square&logo=postgresql&logoColor=white)

## WCS architecture and engineering experience

Experience contributing to warehouse control system (WCS) software and its
supporting services, working with:

- C# and .NET services organized in layers, with clear domain, service,
  infrastructure and data responsibilities.
- REST and gRPC APIs, service integration and event-driven processing.
- Relational data and SQL, automated tests, and containerized workflows with
  Docker and Docker Compose.
- Supporting web applications and tools using TypeScript/JavaScript and Python.

This overview describes general engineering experience and intentionally omits
employer-specific system names, topology and deployment details.

## Repository structure

### `.NET`

- [`Alura`](.NET/Alura/) — course projects, including `Carreira`, `PetShop`,
  `ScreenSound`, `VideoFlix` and `AluraFilmes`. The [Carreira README](.NET/Alura/Carreira/README.md)
  documents the CursosOnline API.
- [`DIO`](.NET/DIO/) — C# study projects and examples. See the
  [examples guide](.NET/DIO/Examples/README.md).

### `Java`

- [`ReservaSalas`](Java/ReservaSalas/) — Java 21 and Spring Boot REST API for
  managing rooms, users and reservations. See its [README](Java/ReservaSalas/README.md)
  for requirements, API routes and Docker instructions.

### Other coursework

- [`Lógica de Programação - JavaScript`](Lógica%20de%20Programação%20-%20JavaScript/) —
  programming logic and browser projects using HTML, CSS and JavaScript.
- [`Programação Orientada a Objetos - Java`](Programação%20Orientada%20a%20Objetos%20-%20Java/) —
  introductory Java exercises. This coursework currently sits at the repository root,
  separate from the `Java` project collection.
- [`SQL`](SQL/) — introductory SQL exercises using Oracle-style types and syntax.
- [`MCIO`](MCIO/) — infrastructure learning materials.

## Running projects

Each project has its own requirements and run instructions:

- **Java reservation API:** from `Java/ReservaSalas`, run `mvn spring-boot:run`.
  Run its tests with `mvn test`.
- **.NET CursosOnline API:** follow the setup and configuration steps in
  [`.NET/Alura/Carreira/README.md`](.NET/Alura/Carreira/README.md).
- **Other coursework:** see the README in each project when available. Browser-based
  JavaScript exercises can be opened through their `index.html` file.

The SQL exercises use Oracle-style syntax such as `VARCHAR2` and `NUMBER`; adapt
the types if running them against PostgreSQL or SQL Server.
