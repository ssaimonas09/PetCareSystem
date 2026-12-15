package lt.petcare.android;

import org.json.JSONArray;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/** Pure Lithuanian domain labels, icons, and date/time formatting helpers for Android screens. */
public final class PetCareLabels {
    private PetCareLabels() {}

    public static final String[] WEEKDAYS = {
            "Pirmadienis", "Antradienis", "Trečiadienis", "Ketvirtadienis",
            "Penktadienis", "Šeštadienis", "Sekmadienis"
    };

    public static final String[] SPECIES_CODES = {"DOG", "CAT", "RODENT", "BIRD", "REPTILE", "RABBIT", "OTHER"};
    public static final String[] SPECIES_NAMES = {"Šuo", "Katė", "Graužikas", "Paukštis", "Roplys", "Triušis", "Kita"};
    public static final String[] SIZE_CODES = {"SMALL", "MEDIUM", "LARGE"};
    public static final String[] SIZE_NAMES = {"Mažas", "Vidutinis", "Didelis"};

    public static final String[] SERVICE_TYPE_CODES = {"", "WALKING", "PET_SITTING", "BOARDING", "GROOMING", "TRAINING", "DAYCARE", "VET"};
    public static final String[] SERVICE_TYPE_NAMES = {
            "Visi tipai", "Vedžiojimas", "Priežiūra namuose", "Gyvūnų viešbutis",
            "Kirpimas ir higiena", "Dresūra", "Dienos priežiūra", "Veterinarinė priežiūra"
    };
    public static final String[] LOCATION_TYPE_CODES = {"", "OUTDOOR", "INDOOR", "AT_CLIENT_HOME", "AT_PROVIDER", "BOTH"};
    public static final String[] LOCATION_TYPE_NAMES = {
            "Visos vietos", "Lauke", "Patalpose", "Kliento namuose",
            "Paslaugų teikėjo patalpose", "Lauke arba patalpose"
    };

    public static String dayName(int day) {
        return day >= 1 && day <= 7 ? WEEKDAYS[day - 1] : ("Diena " + day);
    }

    public static String nextDateForDay(int day) {
        if (day < 1 || day > 7) return "";
        LocalDate d = LocalDate.now();
        while (d.getDayOfWeek().getValue() != day) d = d.plusDays(1);
        return d.toString();
    }

    public static String shortTime(String time) {
        return time != null && time.length() >= 5 ? time.substring(0, 5) : (time == null ? "" : time);
    }

    public static String speciesIcon(String species) {
        switch (species == null ? "" : species) {
            case "DOG": return "🐶";
            case "CAT": return "🐱";
            case "BIRD": return "🐦";
            case "RABBIT": return "🐰";
            case "RODENT": return "🐹";
            case "REPTILE": return "🦎";
            default: return "🐾";
        }
    }

    public static String speciesLabel(String species) {
        if (species == null) return "";
        switch (species) {
            case "DOG": return "Šuo";
            case "CAT": return "Katė";
            case "RODENT": return "Graužikas";
            case "BIRD": return "Paukštis";
            case "REPTILE": return "Roplys";
            case "RABBIT": return "Triušis";
            case "OTHER": return "Kita";
            default: return species;
        }
    }

    public static String sizeLabel(String size) {
        if (size == null) return "";
        switch (size) {
            case "SMALL": return "Mažas";
            case "MEDIUM": return "Vidutinis";
            case "LARGE": return "Didelis";
            default: return size;
        }
    }

    public static String serviceTypeLabel(String type) {
        if (type == null || type.trim().isEmpty()) return "Paslauga";
        switch (type.trim().toUpperCase(Locale.ROOT)) {
            case "WALKING": return "Vedžiojimas";
            case "PET_SITTING":
            case "SITTING": return "Priežiūra namuose";
            case "BOARDING": return "Gyvūnų viešbutis";
            case "GROOMING": return "Kirpimas ir higiena";
            case "TRAINING": return "Dresūra";
            case "DAYCARE": return "Dienos priežiūra";
            case "VET":
            case "VETERINARY": return "Veterinarinė priežiūra";
            default: return type;
        }
    }

    public static String locationTypeLabel(String location) {
        if (location == null || location.trim().isEmpty()) return "Nenurodyta";
        switch (location.trim().toUpperCase(Locale.ROOT)) {
            case "OUTDOOR": return "Lauke";
            case "INDOOR": return "Patalpose";
            case "AT_CLIENT_HOME":
            case "CLIENT_HOME": return "Kliento namuose";
            case "AT_PROVIDER":
            case "PROVIDER_FACILITY":
            case "FACILITY": return "Paslaugų teikėjo patalpose";
            case "BOTH": return "Lauke arba patalpose";
            default: return location;
        }
    }

    public static String statusLabel(String status) {
        if (status == null) return "";
        switch (status) {
            case "CONFIRMED": return "Patvirtinta";
            case "IN_PROGRESS": return "Vykdoma dabar";
            case "COMPLETED": return "Užbaigta";
            case "CANCELLED": return "Atšaukta";
            case "REJECTED": return "Atmesta";
            case "PENDING": return "Laukiama patvirtinimo";
            default: return status;
        }
    }

    public static String statusIcon(String status) {
        switch (status == null ? "" : status) {
            case "CONFIRMED": return "✓";
            case "IN_PROGRESS": return "▶";
            case "COMPLETED": return "★";
            case "CANCELLED":
            case "REJECTED": return "✕";
            default: return "◷";
        }
    }

    public static String joinTranslatedArray(JSONArray arr, boolean isSpecies) {
        if (arr == null || arr.length() == 0) return "Nenurodyta";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < arr.length(); i++) {
            if (i > 0) sb.append(", ");
            String code = arr.optString(i);
            sb.append(isSpecies ? speciesLabel(code) : sizeLabel(code));
        }
        return sb.toString();
    }

    public static String formatVacationBlock(String startAt, String endAt, String reason) {
        if (startAt != null && startAt.length() >= 16 && endAt != null && endAt.length() >= 16) {
            String d1 = startAt.substring(0, 10), t1 = startAt.substring(11, 16);
            String d2 = endAt.substring(0, 10), t2 = endAt.substring(11, 16);
            try {
                LocalDate date1 = LocalDate.parse(d1);
                LocalDate date2 = LocalDate.parse(d2);
                if (date2.isAfter(date1) && "00:00".equals(t2)) date2 = date2.minusDays(1);
                long days = ChronoUnit.DAYS.between(date1, date2) + 1;
                if (!d1.equals(d2) || ("00:00".equals(t1) && "23:59".equals(t2))) {
                    return "Atostogos: " + d1 + " – " + date2 + " (" + days + " d.)\n" + reason;
                }
                String day = dayName(date1.getDayOfWeek().getValue());
                return "Pertrauka: " + d1 + " (" + day + ")  •  " + t1 + "–" + t2 + "\n" + reason;
            } catch (Exception ignored) {}
        }
        return Screens.formatDateTime(startAt) + " – " + Screens.formatDateTime(endAt) + " • " + reason;
    }
}
