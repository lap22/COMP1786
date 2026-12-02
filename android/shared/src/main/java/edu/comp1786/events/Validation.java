package edu.comp1786.events;

import java.time.*;
import java.time.format.*;
import java.util.Locale;

public final class Validation {
    private Validation() { }
    public static String isoDate(String input) {
        return LocalDate.parse(input,DateTimeFormatter.ofPattern("dd/MM/uuuu",Locale.ROOT).withResolverStyle(ResolverStyle.STRICT)).toString();
    }
    public static String displayDate(String iso) { return LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("dd/MM/uuuu",Locale.ROOT)); }
    public static boolean time(String input) {
        try { LocalTime.parse(input,DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT).withResolverStyle(ResolverStyle.STRICT)); return true; }
        catch(DateTimeException e) { return false; }
    }
    public static boolean phone(String value) { return value.matches("\\+?[0-9][0-9 ()-]{5,23}") && value.replaceAll("\\D","").length()>=7 && value.replaceAll("\\D","").length()<=15; }
}
