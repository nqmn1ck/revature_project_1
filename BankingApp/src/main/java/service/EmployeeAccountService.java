package service;

import exception.ValidationException;
import model.ActionType;
import model.NoteCategory;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;


public class EmployeeAccountService {

    public record WireTransferOutcome(int transactionId, boolean noteSaved) { }

    private final BankingGateway banking;
    private final NoteService noteService;
    private final ActivityLogService logService;

    public EmployeeAccountService(BankingGateway banking, NoteService noteService, ActivityLogService logService) {
        this.banking = banking;
        this.noteService = noteService;
        this.logService = logService;
    }

    public OperationResult<WireTransferOutcome> wireTransfer(AuthContext ctx, int fromAccountId, int toAccountId,
                                                             BigDecimal amount, String requestedBy, String reason) {
        Permissions.requireEmployee(ctx);
        if (amount == null || amount.signum() <= 0) {
            throw new ValidationException("The transfer amount must be greater than zero.");
        }
        if (fromAccountId == toAccountId) {
            throw new ValidationException("The source and destination accounts must be different.");
        }
        if (requestedBy == null || requestedBy.isBlank()) {
            throw new ValidationException("Please record who requested this wire transfer.");
        }
        if (reason == null || reason.isBlank()) {
            throw new ValidationException("A reason for the wire transfer is required.");
        }
        String noteText = NoteService.validateNoteText(
                "Requested by: " + requestedBy.trim() + ". Reason: " + reason.trim());
        requireAccount(fromAccountId);
        requireAccount(toAccountId);

        // 2. system of record: PostgreSQL (throws on frozen account / insufficient funds)
        int txnId = banking.wireTransfer(fromAccountId, toAccountId, amount, ctx.userId());

        // 3. best-effort MongoDB side effects
        List<String> warnings = new ArrayList<>();
        boolean noteSaved = trySaveNote(ctx, fromAccountId, NoteCategory.WIRE_TRANSFER, noteText, txnId,
                List.of("wire"), warnings,
                "Wire transfer #" + txnId + " COMPLETED, but its required note could not be saved. "
                        + "Please re-enter the note now (category WIRE_TRANSFER, transaction " + txnId + ").");
        if (!logService.record(ctx.userId(), ActionType.WIRE_TRANSFER, fromAccountId, null,
                "Wire " + amount + " from " + fromAccountId + " to " + toAccountId + ", transaction " + txnId)) {
            warnings.add(ActivityLogService.LOG_WARNING);
        }
        return new OperationResult<>(new WireTransferOutcome(txnId, noteSaved), warnings);
    }

    public OperationResult<Void> freezeAccount(AuthContext ctx, int accountId, String reason) {
        Permissions.requireEmployee(ctx);
        requireAccount(accountId);

        banking.freezeAccount(accountId);

        List<String> warnings = new ArrayList<>();
        String details = (reason == null || reason.isBlank()) ? "No reason given" : reason.trim();
        if (!logService.record(ctx.userId(), ActionType.FREEZE_ACCOUNT, accountId, null, details)) {
            warnings.add(ActivityLogService.LOG_WARNING);
        }
        return new OperationResult<>(null, warnings);
    }

    public OperationResult<Void> unfreezeAccount(AuthContext ctx, int accountId, String outcomeNote) {
        Permissions.requireEmployee(ctx);
        String noteText = NoteService.validateNoteText(outcomeNote); // validate BEFORE changing anything
        requireAccount(accountId);

        banking.unfreezeAccount(accountId);

        List<String> warnings = new ArrayList<>();
        trySaveNote(ctx, accountId, NoteCategory.GENERAL, "Unfrozen after review: " + noteText, null,
                List.of("unfreeze"), warnings,
                "Account " + accountId + " was UNFROZEN, but the outcome note could not be saved. "
                        + "Please re-enter the note now (category GENERAL).");
        if (!logService.record(ctx.userId(), ActionType.UNFREEZE_ACCOUNT, accountId, null, noteText)) {
            warnings.add(ActivityLogService.LOG_WARNING);
        }
        return new OperationResult<>(null, warnings);
    }

    /**
     * Saves a note AFTER a banking change has already been committed. Any failure here is
     * converted into a warning, because the banking change must stand no matter what.
     */
    private boolean trySaveNote(AuthContext ctx, int accountId, NoteCategory category, String text, Integer txnId,
                                List<String> tags, List<String> warnings, String failureMessage) {
        try {
            OperationResult<?> result = noteService.addNote(ctx, accountId, category, text, txnId, tags);
            warnings.addAll(result.warnings());
            return true;
        } catch (RuntimeException e) {
            warnings.add(failureMessage);
            return false;
        }
    }

    private void requireAccount(int accountId) {
        if (accountId <= 0 || !banking.accountExists(accountId)) {
            throw new ValidationException("Account " + accountId + " does not exist.");
        }
    }
}
