package dao;
import model.AccountNote;
import java.util.List;

public interface AccountNoteDAO {
    public AccountNote selectAccountNoteByEmployeeName(String employeeName);
    public List<AccountNote> selectAllAccountNotes();

    public Boolean insertAccountNoteByEmployeeName(String employeeName);
    public Boolean updateAccountNoteByEmployeeName(AccountNote note, String employeeName);
    public Boolean deleteAccountNoteByEmployeeName(String employeeName);
}
