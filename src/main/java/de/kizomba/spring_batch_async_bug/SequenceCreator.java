package de.kizomba.spring_batch_async_bug;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SequenceCreator {

    @Autowired
    private MongoOperations mongoOperations;

    @EventListener(ApplicationReadyEvent.class)
    public void onStart() {
        for (String seq : List.of(
                "BATCH_JOB_INSTANCE_SEQ",
                "BATCH_JOB_EXECUTION_SEQ",
                "BATCH_STEP_EXECUTION_SEQ"
        )) {
            Query query = Query.query(Criteria.where("_id").is(seq));
            Update update = new Update().setOnInsert("count", 0L);
            mongoOperations.findAndModify(query, update,
                    FindAndModifyOptions.options().upsert(true),
                    org.bson.Document.class,
                    "BATCH_SEQUENCES");
        }
    }
}
