# demo-app

[![CI](https://github.com/JamesHoare1/Spring-Boot-App-with-Claude/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/JamesHoare1/Spring-Boot-App-with-Claude/actions/workflows/ci.yml)

Spring Boot 4.2 · Kotlin 2.4 (JVM 27) · PostgreSQL 18 (Docker Compose) · Flyway · JPA

## Prerequisites (macOS)

```sh
brew install openjdk colima docker docker-compose
sudo ln -sfn /opt/homebrew/opt/openjdk/libexec/openjdk.jdk /Library/Java/JavaVirtualMachines/openjdk.jdk
mkdir -p ~/.docker && echo '{"cliPluginsExtraDirs":["/opt/homebrew/lib/docker/cli-plugins"]}' > ~/.docker/config.json
colima start
```

For Testcontainers with Colima, add to `~/.zshrc`:

```sh
export DOCKER_HOST="unix://$HOME/.colima/default/docker.sock"
export TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock
```

## Run

```sh
./mvnw spring-boot:run      # starts Postgres from compose.yaml automatically
```

```sh
curl localhost:8080/actuator/health
curl -X POST localhost:8080/api/products -H 'Content-Type: application/json' \
     -d '{"name":"Pen","description":"Blue ink","price":1.50}'
curl localhost:8080/api/products
curl -X PUT localhost:8080/api/products/1 -H 'Content-Type: application/json' \
     -d '{"name":"Gel Pen","price":2.25}'
curl -X DELETE localhost:8080/api/products/1
```

## Test

```sh
./mvnw verify               # integration tests against a Testcontainers Postgres 18
```

## API

| Method | Path                 | Result                    |
|--------|----------------------|---------------------------|
| GET    | /api/products        | 200, list                 |
| GET    | /api/products/{id}   | 200, or 404 ProblemDetail |
| POST   | /api/products        | 201 + Location, or 400    |
| PUT    | /api/products/{id}   | 200, 400 or 404           |
| DELETE | /api/products/{id}   | 204 or 404                |
