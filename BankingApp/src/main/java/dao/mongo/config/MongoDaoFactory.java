
package dao.mongo.config;


import java.util.logging.Logger;

import org.bson.Document;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;

import dao.AccountNoteDAO;
import dao.ActivityLogDAO;
import dao.mongo.AccountNoteDAOImpl;
import dao.mongo.ActivityLogDAOImpl;
import exception.ConfigurationException;

public class MongoDaoFactory implements AutoCloseable {

    private static final Logger LOG = Logger.getLogger(MongoDaoFactory.class.getName());

    private static class Holder {
        private static final MongoDaoFactory INSTANCE = new MongoDaoFactory();
    }

    private final MongoClient client;
    private final MongoDatabase database;
    private final AccountNoteDAOImpl noteDao;
    private final ActivityLogDAOImpl logDao;


    private MongoDaoFactory() {
        String mongoUrl = System.getenv("MONGO_URL");
        if (mongoUrl == null || mongoUrl.isEmpty()) {
            throw new ConfigurationException("MONGO_URL environment variable is not set.");
        }
        String mongoDatabaseName = System.getenv("MONGO_DATABASE");
        if (mongoDatabaseName == null || mongoDatabaseName.isEmpty()) {
            throw new ConfigurationException("MONGO_DATABASE environment variable is not set.");
        }

        this.client = MongoClients.create(mongoUrl);
        this.database = client.getDatabase(mongoDatabaseName);
        this.noteDao = new AccountNoteDAOImpl(database.getCollection("account_notes"));
        this.logDao = new ActivityLogDAOImpl(database.getCollection("activity_logs"));
    }

    public static MongoDaoFactory getInstance() {
        return Holder.INSTANCE;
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

    public AccountNoteDAO accountNoteDao() { return noteDao; }
    public ActivityLogDAO activityLogDao() { return logDao; }

    @Override
    public void close() {
        client.close();
    }
}