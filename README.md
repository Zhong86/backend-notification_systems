## Architecture

```
[Producer Service]                    [Notification Service]
  e.g. Task Manager API                  - Consumer/worker (RabbitMQ)
        |                                - Template engine
        | publishes event                - Channel adapters (email, in-app, ...)
        v                                - Retry / DLQ handling
   [RabbitMQ]  ------------------------>  - Delivery log (Postgres)
                                          - (optional) API to fetch in-app notifications
```

Flow example: user registers in Task Manager → API publishes `user.registered` event → Notification Service consumes it → renders the "Welcome" template → sends via email provider → logs delivery status.

## Services / processes

| Service | Role | Needs a port? |
|---|---|---|
| `task-api` | Producer — existing REST API, publishes events | Yes |
| `notification-worker` | Consumes queue, sends notifications | No — just listens |
| `notification-api` | (optional) lets frontend fetch in-app notifications, manage preferences | Yes |
| `rabbitmq` | Message broker (infra) | Yes (management UI) |
| `postgres` | Notification service's own DB | Yes |

## Tech stack

- Queue: RabbitMQ
- DB: Postgres
- Email provider: Mailtrap (sandbox) or SendGrid free tier
- Local orchestration: Docker Compose
- Language/framework: same as existing REST projects, for consistency

## Build plan

### Phase 1 — Plumbing
- [ x ] RabbitMQ running via Docker Compose
- [ x ] Minimal producer script publishing a test event (e.g. `user.registered`)
- [ x ] Minimal consumer that logs received messages

### Phase 2 — Real consumer
- [ x ] `notification_templates` table + seed data (welcome email, password reset)
- [ x ] Consumer: lookup template by event type → render → send via email provider → write to `notification_log`

### Phase 3 — Reliability
- [ x ] Retry with backoff on failed sends
- [ x ] Idempotency check via event id before resending
- [ x ] Dead-letter queue for messages that exceed retry limit

### Phase 4 — Real producer integration
- [ x ] Connect an existing project (e.g. Task Manager) as the real event producer
- [ x ] Implement the outbox pattern: write event to `outbox_events` in the same transaction as the business data, poll and publish separately

### Phase 5 — Polish
- [ x ] `notification_preferences` — users can opt out per event type/channel
- [ x ] Basic observability: sent/failed counts, queue depth

### Phase 6 — Tests
- [ x ] TemplateRendererTest
- [ x ] NotificationConsumerTest

## Notes
#### Core Concepts
RabbitMQ uses Exchange, Queue, and Binding. 
- Exchange: mail sorting. Producers never send directly to queue, use exchange.
- Queue: mailbox where messages are until consumer reads.
- Binding: rule connecting exchange to a queue ("route messages matching X to mailbox Y).
- Producer: Sends queue
- Consumer: Uses and consumes queue

#### Flow
TopicExchange allows routing by pattern. Ex: user.* or task.*
Queue declares a queue based on 1st param, 2nd param is durable flag; queue survives a RabbitMQ restart. 
Binding connects TopicExchange & Queue. 
rabbitTemplate.convertAndSend() triggers the exchange then matches the binding & queue. When a queue is created, @RabbitListener listens and sends it to Consumer
Consumer will save logs in db and send email. 

#### Reliability
Retry with backoff -> Springboot retries based on interval (does not requeue RabbitMQ)
If fail past 3 times, it requeues back to RabbitMQ.
Idempotency -> Does not repeat events if already successfully processed - based on event ID. 
Dead Letter Queue -> Main queue is configured with special argument - x-dead-letter-exchange - pointing at seperate exchange. 
When retry attemps are out, Spring's defaut recoverer is RejectAndDontRequeueRecoverer. RabbitMQ reroutes the queue to that exchange instead of looping back.

RabbitMQConfig has x-dead-letter-exchange/routing-key when it fails. RabbitMQ will trigger dead-lettering for these conditions: 
- Message is rejected with requeue=false
- Message TTL expires
- Queue length limit exceeded and message is dropped
- Queue itself is deleted

#### Real Producer
Todo API is the one calling the notification. 
If RabbitMQ was done in Todo, operations of saving todo to DB and published events can be out of sync. 
Uses Outbox pattern -> never publish directly. 
1. Write event as row in the todo's (outbox_events) database. 
2. Seperate bg process reads unpublished rows and forwards to RabbitMQ.
Since outbox is saved in todo's db, they are now atomic - either both rows gets written or none. 
RabbitMQ is NOT dependent on server, so sending through Todo can trigger the listener in Notification.

#### Polish
Handling send/not send notif based on notification_preferences
Observability to see logs using management starter-actuator -> count of sent/failed/skipped. 

#### Tests
Unit tests run classes with no connection to external tools: DB or RabbitMQ. Need to determine branches from if statements. Test functions that has if statements. 
If it's a process (not standalone like TemplateRenderer), use: 
Mockito -> @Mock, ArgumentCaptor, when(), verify(), assertEquals().
- when() used to mimic a repo/service call
- verify() used to check if a service is ran in the func (in this case consume())
- assertEquals() checks the intended output with the actual output from test
