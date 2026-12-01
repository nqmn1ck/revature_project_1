package config;

import java.util.logging.Logger;

import org.bson.Document;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;

import dao.AccountNoteDao;
import dao.ActivityLogDao;
import dao.mongo.MongoAccountNoteDao;
import dao.mongo.MongoActivityLogDao;

/**
 * Creates the MongoDB client and hands out the DAO implementations.
 * Close it (try-with-resources or in a shutdown hook) when the app exits.
 */
public class MongoDaoFactory implements AutoCloseable {

    private static final Logger LOG = Logger.getLogger(MongoDaoFactory.class.getName());

    private final MongoClient client;
    private final MongoDatabase database;
    private final MongoAccountNoteDao noteDao;
    private final MongoActivityLogDao logDao;

    public MongoDaoFactory(AppConfig config) {
        this.client = MongoClients.create(config.mongoUri());
        this.database = client.getDatabase(config.mongoDatabase());
        this.noteDao = new MongoAccountNoteDao(database.getCollection("account_notes"));
        this.logDao = new MongoActivityLogDao(database.getCollection("activity_logs"));
    }

    public boolean initialize() {
        try {
            database.runCommand(new Document("ping", 1));
            noteDao.ensureIndexes();
            logDao.ensureIndexes();
            return true;
        } catch (RuntimeException e) {
            LOG.warning("MongoDB is not available; notes and logs are disabled: " + e.getMessage());
            return false;
        }
    }

    public AccountNoteDao accountNoteDao() { return noteDao; }
    public ActivityLogDao activityLogDao() { return logDao; }

    @Override
    public void close() {
        client.close();
    }
}
