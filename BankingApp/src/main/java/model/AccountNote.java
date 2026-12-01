package model;

import java.time.Instant;
import java.util.List;  


public class AccountNote {
    private final String id;
    private final int accountId;
    private final int employeeId;
    private final NoteCategory category;
    private final String text;
    private final Instant createdAt;
    private final Integer relatedTransactionId; //Optional
    private final List<String> tags; 
    private final FlagStatus flagStatus;        // null unless category == SUSPICIOUS_ACTIVITY
    private final Integer resolvedByEmployeeId; // set when the flag is resolved
    private final Instant resolvedAt;

    public AccountNote(String id, int accountId, int employeeId, NoteCategory category, String text,
                       Instant createdAt, Integer relatedTransactionId, List<String> tags,
                       FlagStatus flagStatus, Integer resolvedByEmployeeId, Instant resolvedAt) {
        this.id = id;
        this.accountId = accountId;
        this.employeeId = employeeId;
        this.category = category;
        this.text = text;
        this.createdAt = createdAt;
        this.relatedTransactionId = relatedTransactionId;
        this.tags = tags != null ? List.copyOf(tags) : List.of();
        this.flagStatus = flagStatus;
        this.resolvedByEmployeeId = resolvedByEmployeeId;
        this.resolvedAt = resolvedAt;
    }

    public static AccountNote create(int accountId, int employeeId, NoteCategory category, String text,
                                     Integer relatedTransactionId, List<String> tags) {
        FlagStatus flag = category == NoteCategory.SUSPICIOUS_ACTIVITY ? FlagStatus.OPEN : null;
        return new AccountNote(null, accountId, employeeId, category, text, Instant.now(),
                relatedTransactionId, tags, flag, null, null);
    }

    public AccountNote withId(String newId) {
        return new AccountNote(newId, accountId, employeeId, category, text, createdAt,
                relatedTransactionId, tags, flagStatus, resolvedByEmployeeId, resolvedAt);
    }

    public String getId() { return id; }
    public int getAccountId() { return accountId; }
    public int getEmployeeId() { return employeeId; }
    public NoteCategory getCategory() { return category; }
    public String getText() { return text; }
    public Instant getCreatedAt() { return createdAt; }
    public Integer getRelatedTransactionId() { return relatedTransactionId; }
    public List<String> getTags() { return tags; }
    public FlagStatus getFlagStatus() { return flagStatus; }
    public Integer getResolvedByEmployeeId() { return resolvedByEmployeeId; }
    public Instant getResolvedAt() { return resolvedAt; }


    /**
     * String representation, to make it easier to read
     **/
    @Override
    public String toString() {
        return "[" + createdAt + "] acct " + accountId + " | " + category
                + (flagStatus != null ? " (" + flagStatus + ")" : "")
                + " | by employee " + employeeId
                + (relatedTransactionId != null ? " | txn " + relatedTransactionId : "")
                + (tags.isEmpty() ? "" : " | tags " + tags)
                + "\n    " + text;
    }
    
}
    

