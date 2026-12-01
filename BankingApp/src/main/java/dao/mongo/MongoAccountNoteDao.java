package dao.mongo;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.bson.Document;
import org.bson.conversions.Bson;
import org.bson.types.ObjectId;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;

import dao.AccountNoteDao;
import dao.NoteFilter;
import exception.DataAccessException;
import model.AccountNote;
import model.FlagStatus;
import model.NoteCategory;




public class MongoAccountNoteDao implements AccountNoteDao {

    private final MongoCollection<Document> notes;

    public MongoAccountNoteDao(MongoCollection<Document> notes) {
        this.notes = notes;
    }

    public void ensureIndexes() {
        try {
            
            // "all notes for account X, newest first"
            notes.createIndex(Indexes.compoundIndex(Indexes.ascending("accountId"), Indexes.descending("createdAt")));
            // "which accounts have open suspicious flags?"
            notes.createIndex(Indexes.compoundIndex(Indexes.ascending("category"), Indexes.ascending("flagStatus")));
            // "notes written by employee Y"
            notes.createIndex(Indexes.ascending("employeeId"));
        } catch (MongoException e) {
            throw new DataAccessException("Could not create indexes: " + e.getMessage(), e);
        }
    }

    @Override
    public AccountNote save(AccountNote note) {
        try {
            Document doc = toDocument(note);
            notes.insertOne(doc);
            return note.withId(doc.getObjectId("_id").toHexString());
        } catch (MongoException e) {
            throw new DataAccessException("Could not save note: " + e.getMessage(), e);        }
    }

     @Override
    public Optional<AccountNote> findById(String id) {
        if (!ObjectId.isValid(id)) {
            return Optional.empty();
        }
        try {
            Document doc = notes.find(Filters.eq("_id", new ObjectId(id))).first();
            return Optional.ofNullable(doc).map(this::fromDocument);
        } catch (MongoException e) {
            throw new DataAccessException("Could not read the account note.", e);
        }
    }
        
    
    @Override
    public List<AccountNote> search(NoteFilter f) {
        List<Bson> conditions = new ArrayList<>();
        if (f.accountId() != null)  conditions.add(Filters.eq("accountId", f.accountId()));
        if (f.category() != null)   conditions.add(Filters.eq("category", f.category().name()));
        if (f.employeeId() != null) conditions.add(Filters.eq("employeeId", f.employeeId()));
        if (f.from() != null)       conditions.add(Filters.gte("createdAt", Date.from(f.from())));
        if (f.to() != null)         conditions.add(Filters.lte("createdAt", Date.from(f.to())));
        Bson query = conditions.isEmpty() ? new Document() : Filters.and(conditions);

        try {
            return notes.find(query)
                    .sort(Sorts.descending("createdAt"))
                    .map(this::fromDocument)
                    .into(new ArrayList<>());
        } catch (MongoException e) {
            throw new DataAccessException("Could not search account notes.", e);
        }
    }

    @Override
    public List<Integer> findAccountIdsWithOpenFlags() {
        try {
            List<Integer> ids = notes.distinct("accountId",
                    Filters.and(Filters.eq("category", NoteCategory.SUSPICIOUS_ACTIVITY.name()),
                                Filters.eq("flagStatus", FlagStatus.OPEN.name())),
                    Integer.class).into(new ArrayList<>());
            ids.sort(null);
            return ids;
        } catch (MongoException e) {
            throw new DataAccessException("Could not look up open suspicious-activity flags.", e);
        }
    }

    @Override
    public boolean resolveFlag(String noteId, int resolvedByEmployeeId, Instant resolvedAt) {
        if (!ObjectId.isValid(noteId)) {
            return false;
        }
        try {
            var result = notes.updateOne(
                    Filters.and(Filters.eq("_id", new ObjectId(noteId)),
                                Filters.eq("flagStatus", FlagStatus.OPEN.name())),
                    Updates.combine(
                            Updates.set("flagStatus", FlagStatus.RESOLVED.name()),
                            Updates.set("resolvedByEmployeeId", resolvedByEmployeeId),
                            Updates.set("resolvedAt", Date.from(resolvedAt))));
            return result.getModifiedCount() > 0;
        } catch (MongoException e) {
            throw new DataAccessException("Could not resolve the flag.", e);
        }
    }

    private Document toDocument(AccountNote n) {
        Document d = new Document("accountId", n.getAccountId())
                .append("employeeId", n.getEmployeeId())
                .append("category", n.getCategory().name())
                .append("text", n.getText())
                .append("createdAt", Date.from(n.getCreatedAt()))
                .append("tags", n.getTags());
        if (n.getRelatedTransactionId() != null) d.append("relatedTransactionId", n.getRelatedTransactionId());
        if (n.getFlagStatus() != null)           d.append("flagStatus", n.getFlagStatus().name());
        return d;
    }

    private AccountNote fromDocument(Document d) {
        List<String> tags = d.getList("tags", String.class);
        String flag = d.getString("flagStatus");
        Date resolvedAt = d.getDate("resolvedAt");
        return new AccountNote(
                d.getObjectId("_id").toHexString(),
                d.getInteger("accountId"),
                d.getInteger("employeeId"),
                NoteCategory.valueOf(d.getString("category")),
                d.getString("text"),
                d.getDate("createdAt").toInstant(),
                d.getInteger("relatedTransactionId"),
                tags == null ? List.of() : tags,
                flag == null ? null : FlagStatus.valueOf(flag),
                d.getInteger("resolvedByEmployeeId"),
                resolvedAt == null ? null : resolvedAt.toInstant());
    }
}
