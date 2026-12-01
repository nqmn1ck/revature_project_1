package dao;

import java.util.List;

import model.ActivityLog;


public interface ActivityLogDao {
    ActivityLog save(ActivityLog entry);
    List<ActivityLog> search(LogFilter f);
}