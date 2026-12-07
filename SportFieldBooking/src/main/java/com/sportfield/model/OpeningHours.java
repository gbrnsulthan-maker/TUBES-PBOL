package com.sportfield.model;
import java.time.LocalTime;
public record OpeningHours(int weekday, LocalTime opening, LocalTime closing, boolean closed) {
 public OpeningHours {
  if(weekday<1||weekday>7||opening==null||closing==null||!opening.isBefore(closing)||opening.getMinute()!=0||closing.getMinute()!=0)
   throw new IllegalArgumentException("Hari dan jam operasional tidak valid.");
 }
}
