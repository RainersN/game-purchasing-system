# Game purchasing system

A small microservice project for learning Apache Kafka. Users sign up, log in, browse games and buy them. A successful payment produces a `PaymentCompleted` event on a Kafka topic, and game-service consumes it to unlock the game, which the user can then download. See [docs/DESIGN.md](docs/DESIGN.md) for the design and the architecture diagram.

## How it works

1. The client logs the user in through user-service and keeps the returned `userId`.
2. The user presses "Buy" on a game. The client sends `POST /purchases` to payment-service.
3. payment-service simulates the payment. On success it publishes a `PaymentCompleted` event to the `gamePurchases` topic and returns the `purchaseId`.
4. game-service consumes the event and stores the purchase in its `owned_games` table.
5. The game appears under "My games", where it can be downloaded.

The services never call each other. Kafka is the only link between payment-service and game-service.

## Structure

| Folder | What it is | Port |
|---|---|---|
| `client/` | Static HTML/JS pages | 3000 |
| `user-service/` | Signup, login, logout (database `users`) | 8081 |
| `game-service/` | Games, owned games, download, Kafka consumer (database `games`) | 8082 |
| `payment-service/` | Purchases, produces Kafka events (no database) | 8083 |
| `docker-compose.yml` | Kafka (9092), users-db (5433), game-db (5434) | |
| `docs/` | Design document and architecture diagram | |

Each service is its own Maven project (Spring Boot 3.5, Java 17+) and runs on its own.

## How to run

You need Java 17+, Maven (or IntelliJ), Docker, and Python (or Node) for the client.

1. Start Kafka and the databases from the project root:
   ```
   docker compose up -d
   ```
2. Start the three services. In IntelliJ, add each `pom.xml` as a Maven project (right-click it, "Add as Maven Project") and run `UserServiceApplication`, `GameServiceApplication` and `PaymentServiceApplication`. Or from a terminal, one per window:
   ```
   cd user-service && mvn spring-boot:run
   cd game-service && mvn spring-boot:run
   cd payment-service && mvn spring-boot:run
   ```
3. Serve the client on port 3000 (the services only accept requests from this origin):
   ```
   cd client
   python -m http.server 3000
   ```
4. Open http://localhost:3000/login.html, sign up, log in, press "Buy" on a game and confirm. After a moment the game appears under "My games", where you can download it.

To stop everything: `docker compose down` (add `-v` to also delete the database data).

### Configuration

The defaults match `docker-compose.yml`, so nothing needs to be set for a local run. Each setting can be overridden with an environment variable.

| Variable | Used by | Default |
|---|---|---|
| `USERS_DB_URL`, `USERS_DB_USER`, `USERS_DB_PASSWORD` | user-service | `jdbc:postgresql://localhost:5433/users`, `users`, `users` |
| `GAMES_DB_URL`, `GAMES_DB_USER`, `GAMES_DB_PASSWORD` | game-service | `jdbc:postgresql://localhost:5434/games`, `games`, `games` |
| `KAFKA_BOOTSTRAP_SERVERS` | game-service, payment-service | `localhost:9092` |
| `CLIENT_ORIGIN` | all three services (CORS) | `http://localhost:3000` |

The service URLs the client talks to are set at the top of `client/js/api.js`.

### Checking the Kafka event

After confirming a payment, the payment-service log shows the event with its partition and offset, and the game-service log shows that it was received. You can also read the topic:

```
docker exec -it kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic gamePurchases --from-beginning --property print.key=true
```

If the page still shows old behavior after a code change, hard reload it (Ctrl+Shift+R).

## API

Errors from all three services use Spring Boot's standard JSON body, and the client shows its `message` field.

### user-service (8081)

| Endpoint | Description | Responses |
|---|---|---|
| `POST /signup` | Body `{username, password}`. Username 3-30 characters, password at least 6. Passwords are stored as BCrypt hashes. | 201 with `{userId, username}`, 400 invalid input, 409 username taken |
| `POST /login` | Body `{username, password}`. | 200 with `{userId, username}`, 401 wrong username or password (same message for both) |
| `POST /logout` | Returns OK. There is no server-side session, so the client just forgets the `userId`. | 200 |

### game-service (8082)

| Endpoint | Description | Responses |
|---|---|---|
| `GET /games` | All games. Nine are loaded into the database on startup. | 200 |
| `GET /ownedgames?userId=` | The games the user owns. | 200 |
| `GET /download?userId=&gameId=` | A small text file standing in for the game. | 200, 403 if the user doesn't own the game |

### payment-service (8083)

| Endpoint | Description | Responses |
|---|---|---|
| `POST /purchases` | Body `{userId, gameId, simulateFailure}`. On success it publishes a `PaymentCompleted` event and returns `{purchaseId}`. | 200, 400 missing `userId` or `gameId`, 402 simulated failure (nothing is published), 503 Kafka can't be reached |

### The `gamePurchases` topic

`PaymentCompleted` is sent as JSON, keyed by `userId`. The topic is created by payment-service on startup (1 partition, 1 replica).

```json
{
  "purchaseId": "b7e1c2a4-3f5d-4c8e-9a1b-6d2f0e7c4a91",
  "userId": 12,
  "gameId": 35,
  "timestamp": 1795525360
}
```

`timestamp` is Unix time in seconds.

## Behavior worth knowing

- **Duplicate events:** `owned_games` has a unique constraint on `(user_id, game_id)`. game-service inserts, catches the constraint error, logs "already owned" and carries on, so a user never owns a game twice.
- **Unknown game:** payment-service doesn't know which games exist, so a purchase for a missing `gameId` still produces an event. game-service logs a warning and skips it. Unreadable messages and events with missing fields are skipped the same way.
- **game-service down during a payment:** the event stays in Kafka. The consumer group is `gameService` with `auto-offset-reset: earliest`, so the purchase is processed when the service starts again and the game then appears in "My games".
- **Simulated payment:** in the client, confirming the pop-up sends a normal payment and cancelling it sends the payment with `simulateFailure: true`.
- **No real security:** the client sends the `userId` with every request and the services trust it. See "Assumptions and simplifications" in DESIGN.md.

## To do

- Update `DESIGN.md` for what was added since.
- Disable "Buy" for games the user already owns.
- Failed events in game-service: if the database is down while an event is processed, the listener retries a few times and then skips the event.
- Dockerfiles for the three services and adding them to `docker-compose.yml`.