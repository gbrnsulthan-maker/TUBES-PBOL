package com.sportfield.repository;
import com.sportfield.model.*;
import java.sql.*;
import java.time.*;
import java.util.*;
public final class ScheduleRepository {
 public List<OpeningHours> list(Connection c,SportField field) throws SQLException {
  Map<Integer,OpeningHours> rows=new HashMap<>();
  try(var p=c.prepareStatement("SELECT * FROM field_schedules WHERE field_id=?")){
   p.setString(1,field.id());try(var r=p.executeQuery()){while(r.next()){
    int day=r.getInt("weekday");rows.put(day,new OpeningHours(day,LocalTime.parse(r.getString("opening")),LocalTime.parse(r.getString("closing")),r.getBoolean("closed")));
   }}
  }
  List<OpeningHours> result=new ArrayList<>();for(int day=1;day<=7;day++)result.add(rows.getOrDefault(day,new OpeningHours(day,field.opening(),field.closing(),false)));
  return List.copyOf(result);
 }
 public OpeningHours forDate(Connection c,SportField field,LocalDate date) throws SQLException {return list(c,field).get(date.getDayOfWeek().getValue()-1);}
 public void save(Connection c,String fieldId,OpeningHours hours) throws SQLException {
  try(var p=c.prepareStatement("INSERT INTO field_schedules VALUES (?,?,?,?,?) ON DUPLICATE KEY UPDATE opening=VALUES(opening),closing=VALUES(closing),closed=VALUES(closed)")){
   p.setString(1,fieldId);p.setInt(2,hours.weekday());p.setString(3,hours.opening().toString());p.setString(4,hours.closing().toString());p.setBoolean(5,hours.closed());p.executeUpdate();
  }
 }
}
