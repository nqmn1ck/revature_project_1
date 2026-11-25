package dao;
import model.ActivityLog;
import java.util.List;

public interface ActivityLogDAO {
    public ActivityLog selectActivityLogByEmployeeName(String employeeName);
    public List<ActivityLog> selectAllActivityLogs();

    public Boolean insertActivityLogByEmployeeName(String employeeName);
    public Boolean updateActivityLogByEmployeeName(ActivityLog log, String employeeName);
    public Boolean deleteActivityLogByEmployeeName(String employeeName);
}