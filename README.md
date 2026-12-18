# Game purchasing system

A small microservice project for learning Apache Kafka. Users sign up, log in, browse games and buy them. A successful payment produces a `PaymentCompleted` event on a Kafka topic, and game-service consumes it to unlock the game, which the user can then download, and notification-service consumes it to log a confirmation. See [docs/DESIGN.md](docs/DESIGN.md) for the design and the architecture diagram.

## How it works

1. The client logs the user in through user-service and keeps the returned `userId`.
2. The user presses "Buy" on a game. The client sends `POST /purchases` to payment-service.
3. payment-service simulates the payment. On success it publishes a `PaymentCompleted` event to the `gamePurchases` topic and returns the `purchaseId`.
4. game-service consumes the event and stores the purchase in its `owned_games` table.
5. notification-service also consumes the event, with its own consumer group, and logs "Email sent".
6. The game appears under "My games", where it can be downloaded.

The services never call each other. Kafka is the only link between payment-service and the services that consume its events.

## Structure

| Folder | What it is | Port |
|---|---|---|
| `client/` | Static HTML/JS pages | 3000 |
| `user-service/` | Signup, login, logout (database `users`) | 8081 |
| `game-service/` | Games, owned games, download, Kafka consumer (database `games`) | 8082 |
| `payment-service/` | Purchases, produces Kafka events (no database) | 8083 |
| `notification-service/` | Consumes `PaymentCompleted` and logs "Email sent" (no database) | none |
| `docker-compose.yml` | Kafka (9092), users-db (5433), game-db (5434) and the four services | |
| `docs/` | Design document and architecture diagram | |

Each service is its own Maven project (Spring Boot 3.5, Java 17+) and runs on its own.

## How to run

You need Docker, and Python (or Node) for the client. Java 17+ and Maven (or IntelliJ) are only needed if you run the services outside Docker.

### 1. Running everything with Docker:

1. From the project root, build and start Kafka, both databases and the four services:
   ```
   docker compose up --build -d
   ```
   The first build downloads all the Maven dependencies and can take a while. Later builds are much faster.
2. Serve the client on port 3000 (the services only accept requests from this origin):
   ```
   cd client
   python -m http.server 3000
   ```
3. Open http://localhost:3000/login.html, sign up, log in, press "Buy" on a game and confirm. After a moment the game appears under "My games", where you can download it.

Service logs: `docker compose logs -f game-service` (or `user-service`, `payment-service`, `notification-service`). After changing a service's code, rebuild it with `docker compose up --build -d <service>`.

### 2. Running services separately and the rest of the infrastructure with Docker:

1. Start only Kafka and the databases:
   ```
   docker compose up -d kafka users-db game-db
   ```
2. Start the four services. In IntelliJ, add each `pom.xml` as a Maven project (right-click it, "Add as Maven Project") and run `UserServiceApplication`, `GameServiceApplication`, `PaymentServiceApplication` and `NotificationServiceApplication`. Or from a terminal, one per window:
   ```
   cd user-service && mvn spring-boot:run
   cd game-service && mvn spring-boot:run
   cd payment-service && mvn spring-boot:run
   cd notification-service && mvn spring-boot:run
   ```
3. Serve the client and open the page as in option 1 (steps 2 and 3).

Don't run a service in Docker and in IntelliJ at the same time, because the ports clash.

To stop everything: `docker compose down` (add `-v` to also delete the database data).

### Configuration

The defaults match `docker-compose.yml`, so nothing needs to be set for a local run. Each setting can be overridden with an environment variable.

In Docker, `docker-compose.yml` sets the database URLs and `KAFKA_BOOTSTRAP_SERVERS` (`kafka:9093`) for the containers.

| Variable | Used by | Default |
|---|---|---|
| `USERS_DB_URL`, `USERS_DB_USER`, `USERS_DB_PASSWORD` | user-service | `jdbc:postgresql://localhost:5433/users`, `users`, `users` |
| `GAMES_DB_URL`, `GAMES_DB_USER`, `GAMES_DB_PASSWORD` | game-service | `jdbc:postgresql://localhost:5434/games`, `games`, `games` |
| `KAFKA_BOOTSTRAP_SERVERS` | game-service, payment-service, notification-service | `localhost:9092` |
| `CLIENT_ORIGIN` | all three services (CORS) | `http://localhost:3000` |

The service URLs the client talks to are set at the top of `client/js/api.js`.

### Checking the Kafka event

After confirming a payment, the payment-service log shows the event with its partition and offset, and the game-service log shows that it was received. You can also read the topic:

```
docker exec -it kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic gamePurchases --from-beginning --property print.key=true
```

Events that game-service could not process (for example, because its database was down) end up in the dead-letter topic after the retries:

```
docker exec -it kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic gamePurchases.DLT --from-beginning
```

If the page still shows old behavior after a code change, hard reload it (Ctrl+Shift+R).

## How to test

### Unit tests

Each service has its own unit tests (no database or Kafka needed). Run them per service:

```
cd user-service && mvn test
cd game-service && mvn test
cd payment-service && mvn test
cd notification-service && mvn test
```

### Manual tests

Start everything as described in "How to run" first. Open http://localhost:3000/login.html. To follow the events, keep the game-service log open (`docker compose logs -f game-service`) and, if you want to see the topic, run:

```
docker exec -it kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic gamePurchases --from-beginning --property print.key=true
```

#### Happy path

| Step | Expected |
|---|---|
| Sign up with a new username (3-30 characters) and a password of at least 6 characters, then log in | You land on the games page and see 9 game cards, each with a "Buy" button |
| Press "Buy" on a game and confirm in the pop-up | A success message appears and the button changes to a disabled "Owned" |
| Look at the payment-service log and the topic | The `PaymentCompleted` event is shown with a partition and offset |
| Look at the game-service log | "User ... now owns game ..." |
| Look at the notification-service log | "Email sent to user ...: purchase ... of game ... is complete" |
| Open "My games" | The game is listed with a download link |
| Press the download link | A small text file is downloaded |
| Reload the games page | The bought game still shows "Owned", the others show "Buy" |
| Log out | You return to the login page. Opening `games.html` again redirects to the login page |

#### Failure paths

| What to do | Expected |
|---|---|
| Sign up with a username that already exists | "Username is already taken" (HTTP 409) |
| Sign up with a username shorter than 3 characters or a password shorter than 6 | A validation message (HTTP 400), no user is created |
| Log in with a wrong password | "Invalid username or password" (HTTP 401) |
| Press "Buy", then "Cancel" in the pop-up | "Payment failed" (HTTP 402). The button stays "Buy", no event appears on the topic and nothing is stored |
| Open `http://localhost:8082/download?userId=<your id>&gameId=<a game you do not own>` in the browser | HTTP 403 "You do not own this game" |
| Open `games.html` without logging in | You are redirected to the login page |
| Stop Kafka (`docker stop kafka`), press "Buy" and confirm | An error message (HTTP 503), the button stays "Buy" and nothing is stored. After `docker start kafka` the purchase works again |
| Stop game-service (`docker stop game-service`, or stop it in IntelliJ), buy a game, then start it again | The purchase shows success, but the game is not under "My games" yet. After game-service starts it reads the waiting event from Kafka and the game appears |
| Stop notification-service (`docker stop notification-service`), buy a game, then start it again | The purchase works normally. After the start, notification-service logs the missed "Email sent" line |
| Stop the games database (`docker stop game-db`) and buy a game | The game-service log shows the event failing 3 times, one second apart, then being sent to `gamePurchases.DLT`. The game does not appear. Start the database again with `docker start game-db`, then read the event from the dead-letter topic with the dead-letter command from "Checking the Kafka event". |

#### Events sent by hand

These check how game-service reacts to events that the normal flow does not produce. Start a producer, paste one line, press Enter, then stop it with Ctrl+C:

```
docker exec -it kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic gamePurchases
```

| Line to paste | Expected |
|---|---|
| `{"purchaseId":"manual-1","userId":1,"gameId":1,"timestamp":1795525360}` (using a real userId), pasted twice | First: the log shows "User ... now owns game ...". Second: the log shows "already owns game ..., ignoring purchase", and Hibernate also prints a duplicate-key ERROR (SQLState 23505). Nothing appears in `gamePurchases.DLT` |
| `{"purchaseId":"manual-2","userId":1,"gameId":9999,"timestamp":1795525360}` | The log shows "Received PaymentCompleted" once and nothing after it. No retries. The line appears in `gamePurchases.DLT` |
| `this is not json` | Nothing appears in the game-service log. The line appears in `gamePurchases.DLT` |
| `{"purchaseId":"manual-3","userId":1,"gameId":1}` (no timestamp) | The log shows "Received PaymentCompleted" once and no "now owns" line. The line appears in `gamePurchases.DLT` |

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
- **Unprocessable events:** a message that isn't valid JSON, an event with a missing field (`purchaseId`, `userId`, `gameId` or `timestamp`) and an event for a game that doesn't exist can never succeed. game-service doesn't retry them and sends them straight to `gamePurchases.DLT`. Nothing is logged at ERROR for this, so check the dead-letter topic to see them.
- **game-service down during a payment:** the event stays in Kafka. The consumer group is `gameService` with `auto-offset-reset: earliest`, so the purchase is processed when the service starts again and the game then appears in "My games".
- **Two consumers:** game-service and notification-service use separate consumer groups, so each gets every event and neither affects the other. notification-service only logs a line. There is no real email, and the line names the user ID because the event has no email address.
- **Simulated payment:** in the client, confirming the pop-up sends a normal payment and cancelling it sends the payment with `simulateFailure: true`.
- **No real security:** the client sends the `userId` with every request and the services trust it. See "Assumptions and simplifications" in DESIGN.md.
- **Failed events**: if game-service cannot process an event (for example, the database is down), it retries 3 times, one second apart, then sends the event to gamePurchases.DLT. Replaying from that topic is manual.