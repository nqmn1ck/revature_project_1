package dao.mongo;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.bson.Document;
import org.bson.conversions.Bson;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Sorts;

import dao.ActivityLogDao;
import dao.LogFilter;
import exception.DataAccessException;
import model.ActionType;
import model.ActivityLog;



public class MongoActivityLogDao implements ActivityLogDao {

    private final MongoCollection<Document> logs;

    public MongoActivityLogDao(MongoCollection<Document> logs) {
        this.logs = logs;
    }

    public void ensureIndexes() {
        try {
            logs.createIndex(Indexes.compoundIndex(Indexes.ascending("accountId"), Indexes.descending("timestamp")));
            logs.createIndex(Indexes.compoundIndex(Indexes.ascending("employeeId"), Indexes.descending("timestamp")));
            logs.createIndex(Indexes.ascending("actionType"));
        } catch (MongoException e) {
            throw new DataAccessException("Could not create indexes on activity_logs.", e);
        }
    }

    @Override
    public ActivityLog save(ActivityLog entry) {
        try {
            Document doc = new Document("employeeId", entry.getEmployeeId())
                    .append("actionType", entry.getActionType().name())
                    .append("timestamp", Date.from(entry.getTimestamp()))
                    .append("details", entry.getDetails());
            if (entry.getAccountId() != null)  doc.append("accountId", entry.getAccountId());
            if (entry.getCustomerId() != null) doc.append("customerId", entry.getCustomerId());
            logs.insertOne(doc);
            return entry.withId(doc.getObjectId("_id").toHexString());
        } catch (MongoException e) {
            throw new DataAccessException("Could not save the activity log entry.", e);
        }
    }

    @Override
    public List<ActivityLog> search(LogFilter f) {
        List<Bson> conditions = new ArrayList<>();
        if (f.accountId() != null)  conditions.add(Filters.eq("accountId", f.accountId()));
        if (f.employeeId() != null) conditions.add(Filters.eq("employeeId", f.employeeId()));
        if (f.actionType() != null) conditions.add(Filters.eq("actionType", f.actionType().name()));
        if (f.from() != null)       conditions.add(Filters.gte("timestamp", Date.from(f.from())));
        if (f.to() != null)         conditions.add(Filters.lte("timestamp", Date.from(f.to())));
        Bson query = conditions.isEmpty() ? new Document() : Filters.and(conditions);

        try {
            return logs.find(query)
                    .sort(Sorts.descending("timestamp"))
                    .map(this::fromDocument)
                    .into(new ArrayList<>());
        } catch (MongoException e) {
            throw new DataAccessException("Could not search activity logs.", e);
        }
    }

    private ActivityLog fromDocument(Document d) {
        return new ActivityLog(
                d.getObjectId("_id").toHexString(),
                d.getInteger("employeeId"),
                ActionType.valueOf(d.getString("actionType")),
                d.getInteger("accountId"),   
                d.getInteger("customerId"),  
                d.getDate("timestamp").toInstant(),
                d.getString("details"));
    }
}
