# Game purchasing system

A small microservice project for learning Apache Kafka. Users log in, browse games and buy them. A successful payment produces a PaymentCompleted event on a Kafka topic. See [docs/DESIGN.md](docs/DESIGN.md) for the design and the diagram.

## Structure

| Folder | What it is | Port |
|---|---|---|
| client/ | Static HTML/JS pages | 3000 |
| user-service/ | Signup, login, logout (database users) | 8081 |
| game-service/ | Game list (database games) | 8082 |
| payment-service/ | Purchases, produces Kafka events (no database) | 8083 |
| docker-compose.yml | Kafka (9092), users-db (5433), game-db (5434) | |

Each service is its own Maven project and runs on its own.

## How to run

You need Java 17+, Maven (or IntelliJ), Docker, and Python (or Node) for the client.

1. Start Kafka and the databases from the project root:
   ```
   docker compose up -d
   ```
2. Start the three services. In IntelliJ, add each pom.xml as a Maven project (right-click it, "Add as Maven Project") and run UserServiceApplication, GameServiceApplication and PaymentServiceApplication. Or from a terminal:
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
4. Open http://localhost:3000/login.html, sign up, log in, and press "Buy" on a game.

To stop everything: `docker compose down` (add `-v` to also delete the database data).

### Checking the Kafka event

After confirming a payment, the payment-service log shows the event with its partition and offset. You can also read the topic:

```
docker exec -it kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic gamePurchases --from-beginning --property print.key=true
```

If the page still shows old behavior after a code change, hard reload it (Ctrl+Shift+R).

## What is done

- **user-service:** POST /signup, POST /login (returns userId), POST /logout. Passwords are stored as BCrypt hashes.
- **game-service:** GET /games. Nine games are loaded into the database on startup.
- **payment-service:** POST /purchases. On success, it sends a PaymentCompleted event to the gamePurchases topic (JSON, keyed by userId). With simulateFailure: true it returns HTTP 402 and sends nothing. It returns 503 if Kafka can't be reached.
- **client:** login/signup page, a games page with a card and "Buy" button per game, and a payment pop-up. Confirming sends a normal payment, cancelling sends it as a failed payment. Games are only visible while logged in. "My games" is a placeholder.

## To do

- **game-service consumes PaymentCompleted:** add a Kafka consumer (group gameService) for the gamePurchases topic.
- **ownedGames table:** userId as a plain value, gameId as a foreign key to games, purchaseId, and a unique constraint on (userId, gameId).
- **Duplicate events:** insert, catch the unique-constraint error, log "already owned" and carry on.
- **Invalid IDs:** if the gameId doesn't exist, log a warning and skip the event.
- **GET /ownedgames:** list a user's games, and replace the "under construction" page with it.
- **GET /download:** return a small text file if the user owns the game, otherwise HTTP 403. Add download buttons to the client.
- **User ID in requests:** the client sends userId with /ownedgames and /download.

Other:

- Update DESIGN.md for what was added since (the 503 response, the download details).
- Hide or disable "Buy" for games the user already owns.
- Dockerfiles for the three services and adding them to docker-compose.yml.
- Tests.
