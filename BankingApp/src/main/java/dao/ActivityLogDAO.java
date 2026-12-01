package dao;

import java.util.List;

import model.ActivityLog;


public interface ActivityLogDAO {
    ActivityLog save(ActivityLog entry);
    List<ActivityLog> search(LogFilter f);
}