<p align="center"><img src="docs/assets/banner.png" alt="sample-clojure-make-kanban: A sample kanban board app built with Clojure and ClojureScript" width="880"></p>

<p align="center"><strong>A sample kanban board app built with Clojure and ClojureScript</strong></p>

<p align="center"><a href="https://github.com/conao3/sample-clojure-make-kanban/actions/workflows/ci.yml"><img src="https://github.com/conao3/sample-clojure-make-kanban/actions/workflows/ci.yml/badge.svg?branch=master" alt="CI"></a> <a href="https://github.com/conao3/sample-clojure-make-kanban/stargazers"><img src="https://img.shields.io/github/stars/conao3/sample-clojure-make-kanban?style=flat" alt="GitHub stars"></a></p>

<p align="center"><a href="#tech-stack">Tech Stack</a> | <a href="#getting-started">Getting Started</a> | <a href="#project-structure">Project Structure</a> | <a href="#license">License</a></p>

<h1>sample-clojure-make-kanban</h1>

A sample Kanban board application built with Clojure and ClojureScript. This project demonstrates building a full-stack web application with a GraphQL API and reactive frontend.

## Overview

This repository contains a step-by-step tutorial for building a kanban board from scratch. The `sections` directory contains progressive stages of development:

- **section01** - Initial project setup and basic structure
- **section02** - Full-stack implementation with GraphQL API
- **section99** - Final production-ready version

## Tech Stack

### Backend

- [Clojure](https://clojure.org/) - Primary language
- [http-kit](https://github.com/http-kit/http-kit) - HTTP server
- [Reitit](https://github.com/metosin/reitit) - Routing
- [Lacinia](https://github.com/walmartlabs/lacinia) - GraphQL implementation
- [Component](https://github.com/stuartsierra/component) - Lifecycle management
- [next.jdbc](https://github.com/seancorfield/next-jdbc) + [HoneySQL](https://github.com/seancorfield/honeysql) - Database access
- [PostgreSQL](https://www.postgresql.org/) - Database

### Frontend

- [ClojureScript](https://clojurescript.org/) - Primary language
- [Reagent](https://reagent-project.github.io/) - React wrapper
- [Apollo Client](https://www.apollographql.com/docs/react/) - GraphQL client

## Requirements

- [Nix](https://nixos.org/) with flakes enabled (recommended)
- Or manually: JDK 25+, Clojure CLI, Node.js 26+, pnpm, [sqldef](https://github.com/sqldef/sqldef) (`psqldef`)
- [Docker](https://www.docker.com/) with Compose, for PostgreSQL

## Getting Started

Start each section below from the repository root.

### Using Nix

```bash
nix develop
```

This provides all required development tools including GraalVM, Clojure, Node.js, pnpm, and sqldef.

### Preparing PostgreSQL

section02 stores its tasks in PostgreSQL. Start it on port 15432 and wait until it accepts connections:

```bash
cd sections/section02
docker compose up -d
until docker compose exec postgres pg_isready -h localhost -U kanban; do sleep 1; done
```

The container comes with the `kanban` database. Create `kanban_test` for the tests, then apply `schema.sql` to both databases:

```bash
docker compose exec postgres createdb -U kanban kanban_test
make db-migrate
```

`docker compose down` stops PostgreSQL and keeps the data. Add `-v` to delete the data too.

To connect to another PostgreSQL server, apply `schema.sql` there and set `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, and `DB_PASSWORD` for the application.

### Building the Frontend

Install the npm packages and build the bundle into `resources-dev/public/dist/js`:

```bash
cd sections/section02
pnpm install --frozen-lockfile
clojure -M:dev -m figwheel.main -bo dev
```

### Running the Application

Start the REPL in the section directory:

```bash
cd sections/section02
clj -M:dev:nrepl:repl
```

Start the system from the REPL:

```clojure
(require '[dev])
(dev/go)
```

Open http://localhost:8090/index.html to see the board. The GraphQL API is at `/api/graphql`:

```bash
curl http://localhost:8090/api/graphql \
  -H 'Content-Type: application/json' \
  -d '{"query": "{ tasks { id taskId title status createdAt updatedAt } }"}'
```

Set `PORT` when starting the REPL to listen on a port other than 8090:

```bash
PORT=8091 clj -M:dev:nrepl:repl
```

<img src="images/kanban-board.png" width="840" alt="Kanban board of section02 with a task form and the Todo, Doing, and Done columns">

The section02 board, captured with sample data.

### Running Tests

The section02 tests use the `kanban_test` database from [Preparing PostgreSQL](#preparing-postgresql).

```bash
cd sections/section02
clj -M:dev:test
```

### Building for Production

```bash
cd sections/section02
clj -T:build uber
```

## Project Structure

```
sections/
  section01/           # Basic setup
  section02/           # Full implementation
    src/
      conao3/kanban/
        cljs/          # ClojureScript frontend
        handler.clj    # HTTP handlers
        router.clj     # Route definitions
        system.clj     # Component system
        resolver/      # GraphQL resolvers
    test/              # Test files
    resources/         # Static assets & config
  section99/           # Production version
```

## License

See [LICENSE](LICENSE) for details.
