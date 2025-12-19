package de.kizomba.spring_batch_async_bug;

import org.springframework.batch.core.configuration.annotation.EnableBatchProcessing;
import org.springframework.batch.core.configuration.annotation.EnableMongoJobRepository;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.MongoTransactionManager;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
@EnableBatchProcessing(taskExecutorRef = "batchTaskExecutor")
@EnableMongoJobRepository(transactionManagerRef = "batchTransactionManager")
public class MyJobConfiguration {

    @Bean
    public TaskExecutor batchTaskExecutor() {
        ThreadPoolTaskExecutor t = new ThreadPoolTaskExecutor();
        t.setThreadNamePrefix("batch-");
        t.setCorePoolSize(1);
        t.setMaxPoolSize(1);
        t.setQueueCapacity(1000);
        t.setWaitForTasksToCompleteOnShutdown(false);
        t.setAwaitTerminationSeconds(0);
        t.initialize();
        return t;
    }

    @Bean
    public MongoTransactionManager batchTransactionManager(MongoDatabaseFactory mongoDatabaseFactory) {
        return new MongoTransactionManager(mongoDatabaseFactory);
    }

    @Bean
    public Job job(JobRepository jobRepository) {
        return new JobBuilder("myJob", jobRepository)
                .start(playerLoad(jobRepository))
                .build();
    }

    private Step playerLoad(JobRepository jobRepository) {
        return new StepBuilder("playerLoad", jobRepository)
                .tasklet((contribution, chunkContext) -> {
                    System.out.println("Executing playerLoad");
                    return RepeatStatus.FINISHED;
                })
                .build();
    }
}
