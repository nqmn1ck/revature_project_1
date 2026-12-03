package ui;

import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

import dao.NoteFilter;
import exception.DataAccessException;
import model.AccountNote;
import model.FlagStatus;
import model.NoteCategory;
import service.AccountNoteService;
import service.AuthContext;
import service.OperationResult;

public class AccountNotesMenu extends BaseMenu {
    private final AuthContext ctx;
    private final AccountNoteService notes;

    public AccountNotesMenu(Scanner scanner, AuthContext ctx, AccountNoteService notes) {
        super(scanner);
        this.ctx = ctx;
        this.notes = notes;
    }

    @Override
    public void displayMenu() {
        System.out.println("\n===== ACCOUNT NOTES =====");
        System.out.println("1. Add a note");
        System.out.println("2. Flag suspicious activity");
        System.out.println("3. View notes for an account");
        System.out.println("4. Search / filter notes");
        System.out.println("5. Accounts with open suspicious flags");
        System.out.println("6. Resolve a suspicious flag");
        System.out.println("0. Back");
        System.out.print("Select an option: ");
    }

    @Override
    protected void handleSelection(int choice) {
        switch (choice) {
            case 1 -> addNote();
            case 2 -> flagSuspicious();
            case 3 -> printNotes(notes.getNotesForAccount(ctx, promptInt("Account id")));
            case 4 -> searchNotes();
            case 5 -> showOpenFlags();
            case 6 -> resolveFlag();
            case 0 -> { /* back to the employee menu */ }
            default -> System.out.println("Invalid selection.");
        }
    }

    private void addNote() {
        int accountId = promptInt("Account id");
        NoteCategory category = promptEnum(NoteCategory.class, "Category", false);
        String text = prompt("Note text");
        Integer transactionId = promptOptionalInt("Related transaction id");
        List<String> tags = parseTags(prompt("Tags, comma separated (blank for none)"));

        saveNote(() -> notes.addNote(ctx, accountId, category, text, transactionId, tags));
    }

    private void flagSuspicious() {
        int accountId = promptInt("Account id");
        String text = prompt("What did you notice?");
        Integer transactionId = promptOptionalInt("Related transaction id");

        saveNote(() -> notes.flagSuspiciousActivity(ctx, accountId, text, transactionId));
    }

    /** If MongoDB is down the note is NOT saved, so tell the employee to try again. */
    private void saveNote(java.util.function.Supplier<OperationResult<AccountNote>> save) {
        try {
            OperationResult<AccountNote> result = save.get();
            System.out.println("Note saved.");
            printWarnings(result);
        } catch (DataAccessException e) {
            System.out.println("The note could NOT be saved because the notes database is unavailable. "
                    + "Please re-enter it in a moment.");
        }
    }

    private void searchNotes() {
        System.out.println("Leave any filter blank to ignore it.");
        Integer accountId = promptOptionalInt("Account id");
        NoteCategory category = promptEnum(NoteCategory.class, "Category", true);
        Integer authorId = promptOptionalInt("Author (employee id)");
        var from = startOfDay(promptOptionalDate("From"));
        var to = endOfDay(promptOptionalDate("To"));

        printNotes(notes.searchNotes(ctx, new NoteFilter(accountId, category, authorId, from, to)));
    }

    private void showOpenFlags() {
        List<Integer> accounts = notes.getAccountsWithOpenFlags(ctx);
        if (accounts.isEmpty()) {
            System.out.println("No accounts have open suspicious-activity flags.");
        } else {
            System.out.println("Accounts with open flags: " + accounts);
        }
    }

    private void resolveFlag() {
        int accountId = promptInt("Account id");
        List<AccountNote> open = notes
                .searchNotes(ctx, new NoteFilter(accountId, NoteCategory.SUSPICIOUS_ACTIVITY, null, null, null))
                .stream()
                .filter(n -> n.getFlagStatus() == FlagStatus.OPEN)
                .toList();
        if (open.isEmpty()) {
            System.out.println("That account has no open flags.");
            return;
        }
        printNotes(open);
        String noteId = prompt("Id of the flag to resolve");
        printWarnings(notes.resolveFlag(ctx, noteId));
        System.out.println("Flag resolved.");
    }

    private void printNotes(List<AccountNote> list) {
        if (list.isEmpty()) {
            System.out.println("No notes found.");
            return;
        }
        System.out.println("(newest first)");
        for (AccountNote n : list) {
            System.out.println("\nNote id: " + n.getId());
            System.out.println(n);
        }
    }

    private List<String> parseTags(String input) {
        if (input.isBlank()) return List.of();
        return Arrays.asList(input.split(","));
    }
}