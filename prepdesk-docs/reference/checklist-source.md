# 8-week checklist (source text)

Transcribed from `10_Year_Interview_Preparation_8_Week_Checklist_DevOps_Updated.pdf`. Order and wording are unchanged. This is the seed for ROAD-01. Nothing here is an addition.

The PDF also has a paper tracking grid (weeks 1 to 8 against Java, Spring, Microservices, DB/SQL, DevOps, Design, Angular/Python and Mock). The Roadmap screen reproduces it as a progress grid.

## WEEK 1 — JAVA CORE + CODING

| Day | Topics / Tasks |
|---|---|
| Day 1 | • OOP principles<br>• SOLID principles<br>• String / StringBuilder / StringBuffer<br>• Coding: arrays |
| Day 2 | • equals() and hashCode()<br>• Immutable classes<br>• Java records<br>• Coding: strings |
| Day 3 | • ArrayList vs LinkedList<br>• HashMap internals<br>• HashSet / TreeSet<br>• Coding: HashMap |
| Day 4 | • Queue / Deque<br>• PriorityQueue<br>• Comparable vs Comparator<br>• Coding: sorting |
| Day 5 | • Streams<br>• map/filter/flatMap<br>• Collectors<br>• Coding: stream problems |
| Day 6 | • Exception handling<br>• Generics<br>• Optional<br>• Coding: mixed problem |
| Day 7 | • Weekly revision<br>• 20 Java interview questions<br>• 2 coding problems<br>• Speak: explain HashMap |

## WEEK 2 — CONCURRENCY + JVM + SPRING

| Day | Topics / Tasks |
|---|---|
| Day 8 | • Thread lifecycle<br>• Runnable / Callable<br>• ExecutorService<br>• Coding: thread basics |
| Day 9 | • synchronized<br>• Lock / ReentrantLock<br>• Atomic classes<br>• Deadlocks |
| Day 10 | • CompletableFuture<br>• ConcurrentHashMap<br>• Thread pools<br>• Coding: concurrency problem |
| Day 11 | • JVM memory<br>• Heap vs Stack<br>• Garbage collection basics<br>• Memory leak scenarios |
| Day 12 | • Spring IoC / DI<br>• Bean lifecycle<br>• Bean scopes<br>• Profiles/configuration |
| Day 13 | • Spring AOP<br>• Spring MVC flow<br>• Validation<br>• Global exception handling |
| Day 14 | • Weekly revision<br>• 25 Java/Spring questions<br>• 2 coding problems<br>• Mock: 30 minutes |

## WEEK 3 — SPRING BOOT + JPA + SECURITY

| Day | Topics / Tasks |
|---|---|
| Day 15 | • REST API design<br>• HTTP methods/status codes<br>• Pagination<br>• API versioning |
| Day 16 | • Spring Boot auto-configuration<br>• Actuator<br>• Configuration properties<br>• Profiles |
| Day 17 | • JPA entity lifecycle<br>• Lazy vs eager<br>• N+1 problem<br>• Fetch strategies |
| Day 18 | • Transactions<br>• Isolation levels<br>• Optimistic locking<br>• Pessimistic locking |
| Day 19 | • Cascade types<br>• orphanRemoval<br>• Hibernate performance<br>• Query optimization |
| Day 20 | • JWT<br>• OAuth2/OIDC concepts<br>• Authentication vs authorization<br>• API security |
| Day 21 | • Spring Boot revision<br>• 30 interview questions<br>• Explain one API end-to-end<br>• Mock interview |

## WEEK 4 — MICROSERVICES + REDIS + RABBITMQ

| Day | Topics / Tasks |
|---|---|
| Day 22 | • Microservices vs monolith<br>• Service boundaries<br>• API Gateway<br>• Service discovery |
| Day 23 | • Timeouts<br>• Retries<br>• Circuit breaker<br>• Bulkhead pattern |
| Day 24 | • Synchronous vs async<br>• RabbitMQ concepts<br>• Consumer failure<br>• DLQ/retry |
| Day 25 | • Idempotency<br>• Eventual consistency<br>• Saga pattern<br>• Distributed transactions |
| Day 26 | • Redis basics<br>• Cache-aside<br>• TTL<br>• Cache invalidation |
| Day 27 | • Distributed locking<br>• ShedLock concepts<br>• Rate limiting<br>• Production failure scenarios |
| Day 28 | • Microservices revision<br>• Architecture drawing<br>• Production incident explanation<br>• Mock interview |

## WEEK 5 — SQL + DATABASE + PERFORMANCE

| Day | Topics / Tasks |
|---|---|
| Day 29 | • INNER/LEFT/RIGHT joins<br>• Subqueries<br>• CTE<br>• GROUP BY/HAVING |
| Day 30 | • Window functions<br>• ROW_NUMBER<br>• RANK/DENSE_RANK<br>• Complex SQL practice |
| Day 31 | • Indexes<br>• Composite indexes<br>• Selectivity<br>• Covering indexes |
| Day 32 | • EXPLAIN plan<br>• Slow query diagnosis<br>• Query optimization<br>• Pagination performance |
| Day 33 | • Transactions<br>• Isolation levels<br>• Deadlocks<br>• Locks |
| Day 34 | • MySQL vs PostgreSQL<br>• Migration issues<br>• Connection pools<br>• HikariCP |
| Day 35 | • SQL mock<br>• 5 SQL problems<br>• DB architecture explanation<br>• Performance troubleshooting mock |

## WEEK 6 — DOCKER + KUBERNETES + JENKINS + CI/CD

| Day | Topics / Tasks |
|---|---|
| Day 36 | • Docker architecture<br>• Image vs container<br>• Dockerfile<br>• Docker build/run commands |
| Day 37 | • Multi-stage Docker builds<br>• Docker Compose<br>• Volumes<br>• Networks<br>• Environment variables |
| Day 38 | • Docker image optimization<br>• Health checks<br>• Logs/debugging<br>• CPU/memory limits<br>• Production best practices |
| Day 39 | • Kubernetes Pod<br>• Deployment<br>• ReplicaSet<br>• Service<br>• Namespace |
| Day 40 | • ConfigMap<br>• Secret<br>• Ingress<br>• Labels/selectors<br>• Liveness/readiness probes |
| Day 41 | • Resource requests/limits<br>• HPA<br>• Rolling deployment<br>• Rollback<br>• Persistent volumes |
| Day 42 | • Jenkins pipeline/Jenkinsfile<br>• Git → build → test → scan → Docker → registry → K8s<br>• Credentials/secrets<br>• CI/CD failure troubleshooting |

## WEEK 7 — PRODUCTION DEPLOYMENT + PROJECT + BEHAVIORAL

| Day | Topics / Tasks |
|---|---|
| Day 43 | • Production deployment flow<br>• Git → Jenkins → Docker → Kubernetes<br>• Environment promotion<br>• Approval gates |
| Day 44 | • Production deployment failure<br>• Pod troubleshooting<br>• CrashLoopBackOff<br>• ImagePullBackOff |
| Day 45 | • API unavailable after deployment<br>• Service/Ingress troubleshooting<br>• Readiness failures<br>• Rollback |
| Day 46 | • High CPU/memory<br>• OOMKilled<br>• Thread/connection pool issues<br>• Logs + metrics investigation |
| Day 47 | • Current project architecture<br>• Explain request flow<br>• Explain database flow<br>• Explain deployment |
| Day 48 | • Spring Boot migration story<br>• DB migration story<br>• Microservice migration<br>• Challenges/trade-offs |
| Day 49 | • Production incident STAR story<br>• Performance story<br>• Conflict/leadership story<br>• Why change company? |

## WEEK 8 — SYSTEM DESIGN + ANGULAR + PYTHON + MOCKS

| Day | Topics / Tasks |
|---|---|
| Day 50 | • System design framework<br>• Requirements<br>• Capacity estimation<br>• API/data design |
| Day 51 | • Design URL shortener<br>• Database choice<br>• Caching<br>• Scaling |
| Day 52 | • Design notification service<br>• Queue<br>• Retry/DLQ<br>• Failure handling |
| Day 53 | • Angular components<br>• RxJS<br>• Reactive forms<br>• HTTP interceptors<br>• Performance |
| Day 54 | • Python data structures<br>• Decorators/generators<br>• FastAPI basics<br>• Automation script |
| Day 55 | • Full technical mock<br>• Docker/Kubernetes/Jenkins mock<br>• System design mock<br>• Review weak areas |
| Day 56 | • Manager/behavioral mock<br>• Final revision<br>• Project deep dive<br>• Interview-ready check |

## WEEKLY REVIEW (same for every week)

| Criterion | Check |
|---|---|
| Completed | At least 80% of the week's topics |
| Revision | Major topics can be explained without notes |
| Hands-on | Coding / commands / architecture practice completed |
| Speaking | Interview answers practiced aloud |
| Weak areas | Weak topics identified for revision |
| Mock | Weekly mock/revision completed |

Each review page also has space for weak topics and notes.

## DEVOPS + PRODUCTION INTERVIEW SCENARIOS

| # | Scenario |
|---|---|
| 1 | Production deployment failed — explain your investigation from Jenkins to Kubernetes. |
| 2 | Pod is in CrashLoopBackOff — identify the likely causes and debugging steps. |
| 3 | Pod is in ImagePullBackOff — explain how you would troubleshoot it. |
| 4 | Docker image works locally but fails in Kubernetes — investigate configuration/environment differences. |
| 5 | Deployment is successful but API is unavailable — check Service, Ingress, readiness and networking. |
| 6 | Jenkins pipeline fails during Docker build or Kubernetes deployment — explain your approach. |
| 7 | One Kubernetes pod has high CPU or memory — investigate and resolve. |
| 8 | Pod is OOMKilled — explain how you identify the cause and prevent recurrence. |
| 9 | New deployment causes database connection pool exhaustion — investigate. |
| 10 | How do you perform rolling deployment and rollback? |
| 11 | How do you manage secrets and environment-specific configuration? |
| 12 | How do you monitor production after deployment? |

## FINAL INTERVIEW-READY CHECKLIST

| # | Readiness item |
|---|---|
| 1 | Confident 2–3 minute self-introduction |
| 2 | Current project architecture explained end-to-end |
| 3 | Biggest technical contribution prepared |
| 4 | At least 2 production incidents prepared using STAR |
| 5 | Performance optimization story prepared |
| 6 | Migration/upgrade story prepared |
| 7 | Medium-level Java coding problems practiced |
| 8 | Java collections and concurrency understood deeply |
| 9 | Spring Boot microservice design practiced |
| 10 | Microservice failure-handling patterns understood |
| 11 | Docker image/container concepts understood |
| 12 | Can write and explain a production Dockerfile |
| 13 | Kubernetes Deployment/Service/Ingress understood |
| 14 | Kubernetes probes, resources, HPA and rollback understood |
| 15 | Can troubleshoot CrashLoopBackOff and ImagePullBackOff |
| 16 | Jenkins pipeline/Jenkinsfile understood |
| 17 | Can explain complete CI/CD pipeline |
| 18 | Can explain production deployment and rollback |
| 19 | Can troubleshoot production using logs/metrics |
| 20 | System design completed within 35–45 minutes |
| 21 | Complex SQL and index concepts practiced |
| 22 | Angular architecture and RxJS prepared |
| 23 | Practical Python scripting/API prepared |
| 24 | 6 STAR behavioral stories ready |
| 25 | Reason for company change prepared |
| 26 | 4 technical mock interviews completed |
| 27 | 2 system-design mocks completed |
| 28 | Docker/Kubernetes/Jenkins production mock completed |
| 29 | All major weak areas revised |

The last page records interview date, target role and final confidence from 1 to 10.
