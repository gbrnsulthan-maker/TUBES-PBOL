package com.sportfield.repository;
import com.sportfield.model.Category;
import java.sql.*;
import java.util.*;
public final class CategoryRepository {
 public List<Category> list(Connection c) throws SQLException {
  List<Category> rows=new ArrayList<>();
  try(var p=c.prepareStatement("SELECT * FROM categories ORDER BY name"); var r=p.executeQuery()) {
   while(r.next()) rows.add(new Category(r.getString("name"),r.getBoolean("active")));
  } return List.copyOf(rows);
 }
 public boolean active(Connection c,String name) throws SQLException {
  try(var p=c.prepareStatement("SELECT active FROM categories WHERE name=?")) {p.setString(1,name);try(var r=p.executeQuery()){return r.next()&&r.getBoolean(1);}}
 }
 public void save(Connection c,String oldName,String name,boolean active) throws SQLException {
  String sql=oldName==null?"INSERT INTO categories(name,active) VALUES (?,?)":"UPDATE categories SET name=?,active=? WHERE name=?";
  try(var p=c.prepareStatement(sql)){p.setString(1,name);p.setBoolean(2,active);if(oldName!=null)p.setString(3,oldName);p.executeUpdate();}
 }
}
