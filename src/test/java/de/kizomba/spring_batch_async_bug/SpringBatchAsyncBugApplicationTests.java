package de.kizomba.spring_batch_async_bug;

import org.junit.jupiter.api.Test;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.parameters.InvalidJobParametersException;
import org.springframework.batch.core.job.parameters.JobParameter;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.launch.JobExecutionAlreadyRunningException;
import org.springframework.batch.core.launch.JobInstanceAlreadyCompleteException;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.launch.JobRestartException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.context.ImportTestcontainers;

import java.util.Set;
import java.util.UUID;

@SpringBootTest
@ImportTestcontainers(MongoDBTestContainerConfiguration.class)
class SpringBatchAsyncBugApplicationTests {

    @Autowired
    JobOperator jobOperator;

    @Autowired
    Job job;

	@Test
	void reproduceAsyncBug() throws JobInstanceAlreadyCompleteException, InvalidJobParametersException, JobExecutionAlreadyRunningException, JobRestartException {
        jobOperator.start(job, new JobParameters(Set.of(
                new JobParameter<>("param", UUID.randomUUID().toString(), String.class, true))));
	}

}
