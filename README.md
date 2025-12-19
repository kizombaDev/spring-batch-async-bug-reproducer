# Reproducer: DataIntegrityViolationException (Mongo WriteConflict) in Spring Batch Mongo JobRepository

Summary
- Goal: Reproduce a DataIntegrityViolationException (WriteConflict, code 112) when updating the JobExecution status in Spring Batch's Mongo JobRepository.
- Tech stack: Java 21, Spring Boot 4.0.1, Spring Batch (Mongo repository), Spring Data MongoDB, Testcontainers (MongoDB 7.0).
- Trigger: Starting a Spring Batch job via JobOperator and TaskExecutorJobLauncher.

## What is being reproduced?
When running the test, Spring Batch's Mongo JobRepository is updated. A `findAndReplace` call in `MongoJobExecutionDao.updateJobExecution(...)` fails with a MongoDB write conflict:

- Exception: `org.springframework.dao.DataIntegrityViolationException`
- Mongo error: `WriteConflict (code 112)` with label `TransientTransactionError`
- Context: Using the Mongo JobRepository with transactions (MongoTransactionManager) and starting the job through the TaskExecutor launcher.

Expected behavior: The job status is updated in Mongo without errors and the job completes normally.
Observed behavior: The test fails with a DataIntegrityViolationException (WriteConflict).

## Project layout (relevant classes)
- `MyJobConfiguration`
  - `@EnableBatchProcessing(taskExecutorRef = "batchTaskExecutor")`
  - `@EnableMongoJobRepository(transactionManagerRef = "batchTransactionManager")`
  - Defines a `ThreadPoolTaskExecutor` (1 thread) and a `MongoTransactionManager`.
  - Provides a minimal job `myJob` with a single tasklet step.
- `MongoDbConfiguration`
  - Provides `MongoOperations` (MongoTemplate) and applies `setMapKeyDotReplacement("_")`.
- `SequenceCreator`
  - On application startup, creates the required sequences (`BATCH_*_SEQ`) in the `BATCH_SEQUENCES` collection (upsert).
- `application.yaml`
  - Disables automatic job startup (`spring.batch.job.enabled: false`).
- `SpringBatchAsyncBugApplicationTests`
  - Starts the job via `JobOperator.start(...)` using a unique, identifying `JobParameter`.
  - Uses Testcontainers with MongoDB 7.0.

## Versions and dependencies
- Java: 21
- Spring Boot: 4.0.1 (parent in `pom.xml`)
- Spring Batch: managed by Spring Boot BOM (Mongo JobRepository enabled)
- MongoDB: Testcontainers image `mongo:7.0`

Relevant `pom.xml` entries (simplified):
- `spring-boot-starter-batch`
- `spring-boot-starter-data-mongodb`
- `spring-boot-testcontainers` (test)
- `testcontainers-mongodb` (test)
- `testcontainers-junit-jupiter` (test)
- `spring-boot-starter-batch-test` (test)

## How to reproduce
Prerequisites
- Docker (e.g., Docker Desktop) running locally.
- Java 21 and Maven available.

Command (Windows/PowerShell):
```
.\mvnw.cmd -q -Dtest=SpringBatchAsyncBugApplicationTests#reproduceAsyncBug test
```

Expected result: The error log shown below appears; the test fails or logs the write conflict.

## Error output (excerpt)
```
Mockito is currently self-attaching to enable the inline-mock-maker. This will no longer work in future releases of the JDK. Please add Mockito as an agent to your build as described in Mockito's documentation: https://javadoc.io/doc/org.mockito/mockito-core/latest/org.mockito/org/mockito/Mockito.html#0.3
WARNING: A Java agent has been loaded dynamically (C:\Users\t01524a\.m2\repository\net\bytebuddy\byte-buddy-agent\1.17.8\byte-buddy-agent-1.17.8.jar)
WARNING: If a serviceability tool is in use, please run with -XX:+EnableDynamicAgentLoading to hide this warning
WARNING: If a serviceability tool is not in use, please run with -Djdk.instrument.traceUsage for more information
WARNING: Dynamic loading of agents will be disallowed by default in a future release
OpenJDK 64-Bit Server VM warning: Sharing is only supported for boot loader classes because bootstrap classpath has been appended
2025-12-19T14:03:55.599+01:00  INFO 23040 --- [spring-batch-async-bug] [        batch-1] o.s.b.c.l.s.TaskExecutorJobLauncher      : Job: [SimpleJob: [name=myJob]] launched with the following parameters: [{JobParameter{name='param', value=443b8b52-0246-4e07-b8c0-73a3dbcbcdc6, type=class java.lang.String, identifying=true}}]

org.springframework.dao.DataIntegrityViolationException: Command execution failed on MongoDB server with error 112 (WriteConflict): 'Caused by :: Write conflict during plan execution and yielding is disabled. :: Please retry your operation or multi-document transaction.' on server localhost:37567. The full response is {"errorLabels": ["TransientTransactionError"], "ok": 0.0, "errmsg": "Caused by :: Write conflict during plan execution and yielding is disabled. :: Please retry your operation or multi-document transaction.", "code": 112, "codeName": "WriteConflict", "$clusterTime": {"clusterTime": {"$timestamp": {"t": 1766149435, "i": 7}}, "signature": {"hash": {"$binary": {"base64": "AAAAAAAAAAAAAAAAAAAAAAAAAAA=", "subType": "00"}}, "keyId": 0}}, "operationTime": {"$timestamp": {"t": 1766149435, "i": 5}}}
	at org.springframework.data.mongodb.core.MongoExceptionTranslator.doTranslateException(MongoExceptionTranslator.java:140)
	at org.springframework.data.mongodb.core.MongoExceptionTranslator.translateExceptionIfPossible(MongoExceptionTranslator.java:72)
	at org.springframework.data.mongodb.core.MongoTemplate.potentiallyConvertRuntimeException(MongoTemplate.java:3175)
	at org.springframework.data.mongodb.core.MongoTemplate.executeFindOneInternal(MongoTemplate.java:3044)
	at org.springframework.data.mongodb.core.MongoTemplate.doFindAndReplace(MongoTemplate.java:2976)
	at org.springframework.data.mongodb.core.MongoTemplate.findAndReplace(MongoTemplate.java:1215)
	at org.springframework.data.mongodb.core.MongoTemplate.findAndReplace(MongoTemplate.java:1183)
	at org.springframework.data.mongodb.core.MongoOperations.findAndReplace(MongoOperations.java:1171)
	at org.springframework.data.mongodb.core.MongoOperations.findAndReplace(MongoOperations.java:1147)
	at org.springframework.data.mongodb.core.MongoOperations.findAndReplace(MongoOperations.java:1102)
	at org.springframework.batch.core.repository.dao.mongodb.MongoJobExecutionDao.updateJobExecution(MongoJobExecutionDao.java:92)
	...
Caused by: com.mongodb.MongoCommandException: Command execution failed on MongoDB server with error 112 (WriteConflict): 'Caused by :: Write conflict during plan execution and yielding is disabled. :: Please retry your operation or multi-document transaction.'
	at com.mongodb.internal.operation.BaseFindAndModifyOperation.execute(BaseFindAndModifyOperation.java:80)
	at com.mongodb.client.internal.MongoCollectionImpl.findOneAndReplace(MongoCollectionImpl.java:747)
	...
```

Note: The initial Mockito “agent” warnings are side effects of the test environment and not the root cause. The relevant error is the MongoDB `WriteConflict` occurring while updating the batch metadata.

## Minimal test flow
1. `@SpringBootTest` loads the context with MongoDB via Testcontainers.
2. `SequenceCreator` creates the required sequences.
3. `JobOperator.start(...)` starts `myJob` with a unique parameter.
4. While updating the JobExecution in Mongo, a `WriteConflict` occurs, leading to a `DataIntegrityViolationException`.

## Expectation/Note
- Expected: No `WriteConflict`; updating batch metadata in MongoDB should be robust.
- Actual: `WriteConflict (112)` in `findAndReplace` inside `MongoJobExecutionDao.updateJobExecution(...)`.

This README summarizes the reproducer, environment, and observed failure, and shows how to trigger it via the included test.
