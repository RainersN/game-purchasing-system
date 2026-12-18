# Game purchasing system Apache Kafka task

## Problem statement

A large portion of video games that are produced need to be paid for. This system hosts the game files themselves behind a paywall. When a user pays for a game, they unlock it and can thus download it on their system. Users who haven't paid can only read a description and subsequently choose to buy or not buy the game. In this task, a game file is represented by a small text file.

## Service responsibility

1. userService (port 8081) - Handles user registration, login, logout and user data storage (POST /signup, POST /login, POST /logout). Passwords are stored as BCrypt hashes.
2. gameService (port 8082) - Handles actions related to viewing games, downloading owned games and making sure users can only access owned games (GET /games, GET /ownedgames?userId=, GET /download?userId=&gameId=). It also consumes the PaymentCompleted events.
3. paymentService (port 8083) - Handles users purchasing games (POST /purchases). If successful produces a new event with Apache Kafka.
4. notificationService (no HTTP port) - Consumes the PaymentCompleted events and logs "Email sent" for each one. There is no real email, so this only stands in for sending a confirmation.
5. client (port 3000) - Static HTML/JS pages: login and signup, a games page with a "Buy" button per game and a payment pop-up, and a "My games" page with download links. It is not a service and has no logic of its own beyond calling the three services with an API.

Each service has its own database: userService has `users`, gameService has one database with the tables `games` and `owned_games`, and paymentService and notificationService have none.

All services are separate Maven projects with their own Dockerfile. docker-compose.yml starts Kafka, both databases and the four services. The services can also be run from the IDE instead.

## Events

- gamePurchases - produced by paymentService for every successful payment (event - PaymentCompleted) and consumed by gameService to unlock that game and by notificationService to log that an email was sent. The topic has one partition and the message key is the userId. Each consumer has its own consumer group (`gameService` and `notificationService`), so each of them receives every event.
- gamePurchases.DLT - the dead-letter topic. gameService sends an event here when it still cannot process it after the retries, or when it can never be processed (see Unprocessable events), so the event is kept instead of lost.

Fields:
- purchaseId (string) - unique ID of the purchase
- userId (integer) - the user who paid
- gameId (integer) - the game that was bought
- timestamp (integer) - Unix time in seconds

Example JSON:

```json
{
  "purchaseId": "b7e1c2a4-3f5d-4c8e-9a1b-6d2f0e7c4a91",
  "userId": 12,
  "gameId": 35,
  "timestamp": 1795525360
}
```

## Architecture diagram

![Game purchasing system architecture diagram](GamePurchasingSystemDiagram_Fixed_v5.drawio.png)

## Main flow

1. User signs up (POST /signup) and attempts to log-in (POST /login)
2. Provided credentials are correct, the user is logged in and the client receives the user's userId
3. User finds a game they want to purchase (GET /games). Games the user already owns show a disabled "Owned" button instead of "Buy"
4. The user clicks "Buy" on the games page and confirms in the pop-up, and the client sends POST /purchases with userId and gameId to paymentService. Cancelling the pop-up sends the same request with simulateFailure set to true
5. paymentService processes the simulated payment. If it fails, the client receives an HTTP 402 error message and no event is published
6. Payment is successful and paymentService produces a PaymentCompleted event
7. gameService consumes the event and the game is now owned by the user. notificationService also consumes it and logs "Email sent"
8. User downloads the game from their "My games" section (GET /ownedgames, then GET /download)
9. User logs out (POST /logout)

## Assumptions and simplifications

- Identifying users: After login the client keeps the userId (in the browser's sessionStorage) and sends it in every request (purchase, owned games, download). There are no tokens or sessions and no real security. The services simply trust it.
- Logout: There is no server-side session, so /logout just returns OK and the client forgets the userId. Without a userId the client pages redirect to the login page.
- Simulated payment: There is no real payment provider. A payment succeeds by default and fails when the request contains simulateFailure=true, so the failure case can be tested. On failure the client gets an HTTP 402 with an error message, no event is published and nothing is stored.
- Request validation: userService and paymentService validate request bodies (for example username and password length, and that userId and gameId are present). An invalid request gets an HTTP 400 with the usual error JSON (timestamp, status, error, message, path).
- Errors: 401 for a wrong username or password, 409 for a username that is already taken, 402 for a failed payment, 503 if paymentService cannot reach Kafka (the payment is not completed, so the user can try again), and 403 for downloading a game the user does not own. The ownership check comes before the game lookup, so downloading a game that does not exist also returns 403.
- Invalid IDs: paymentService does not know which users and games exist, and services do not call each other, so a purchase for a non-existent game still produces a PaymentCompleted event. gameService checks that the game exists (findById) and throws UnprocessableEventException when it does not, so the event is sent to the dead-letter topic. A non-existent userId cannot be detected by gameService, because it has no access to users. The row is inserted but is harmless, since nobody can log in as that user.
- Buying a game twice: The client disables "Buy" for games the user owns. This is only a convenience, the real protection is the unique constraint described in design question 3.
- Download: GET /download (with userId and gameId) returns a small text file standing in for the game, only if `owned_games` has a row for that user and game. Otherwise, it returns HTTP 403.
- Payment records: paymentService has no database on purpose. Only successful purchases are saved, as rows in `owned_games`.
- Unprocessable events: A message that is not valid JSON, an event with missing fields, and an event for a game that does not exist can never succeed, so gameService does not retry them. They go to gamePurchases.DLT straight away, where they can be inspected. Duplicate purchases are not errors and are simply ignored.
- CORS: Every service only accepts browser requests from the client's origin (http://localhost:3000).
- Notifications: notificationService does not send real email, it logs a line. The event has no email address and services do not call each other, so the line names the userId. It does not use a database. A message it cannot read is logged and skipped, without a dead-letter topic, because nothing depends on it.
- Testing: Each service has unit tests (JUnit 5 and Mockito). There are no integration tests.

## Design questions

1. What triggers paymentService? - The client's POST /purchases request.
2. What data is in the event? - Can gameService do its work using only the event? purchaseId, userId, gameId and timestamp. Yes, it only needs userId and gameId to add a row to `owned_games`.
3. What happens if the same event arrives twice? - Could a user own the same game twice? No. `owned_games` has a unique constraint on (user_id, game_id) and on purchase_id, so the database rejects the second insert with an error. gameService does not check first: it inserts, catches that error, logs "already owned" and carries on.
4. What happens if gameService is down when the payment completes? - Kafka keeps the event in the topic. When gameService restarts it continues from its last committed offset and processes it. Until then the user has paid (the client got a success response) but the game is not yet in their owned games. It appears once gameService is back. If gameService is running but its database is down, it retries the event 3 times, one second apart, then sends it to the gamePurchases.DLT topic. The purchase is kept there, but the game does not appear for the user until the event is replayed from that topic by hand.
5. Where is each purchase saved in a database? - As a row in `owned_games` in gameService's database. paymentService has no database, so failed payments and payment history are not saved.
6. What happens when two services consume the same event? - Each service has its own consumer group, and Kafka keeps a separate offset per group. Both receive every event, and one being slow or down does not affect the other. If notificationService is down, the events wait in the topic and its "Email sent" lines appear when it starts again, so confirmations can be late. After a restart it can log an event twice, because Kafka delivers at least once.
