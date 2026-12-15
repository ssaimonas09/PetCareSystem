package lt.petcare.android;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.text.InputType;
import android.widget.Button;
import android.widget.CalendarView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import static lt.petcare.android.PetCareLabels.*;

import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Handles employee work schedules, lunch breaks, and vacation/time-off blocks. */
final class ScheduleScreen {
    private final WorkspaceActivity host;

    ScheduleScreen(WorkspaceActivity host) {
        this.host = host;
    }

    void schedule() {
        int id = host.myId();
        String root = "/api/employees/" + id;
        host.screen("schedule", "Mano darbo grafikas");
        LinearLayout page = host.page();
        Screens.button(page, "+ Darbo diena, valandos ir pertrauka", v -> scheduleForm(root));
        Screens.secondaryButton(page, "+ Atostogos / laisvadieniai (nuo – iki)", v -> vacationForm(root));
        Screens.sectionTitle(page, "DARBO DIENOS IR ATOSTOGOS");
        LinearLayout listSlot = new LinearLayout(host);
        listSlot.setOrientation(LinearLayout.VERTICAL);
        page.addView(listSlot);
        Screens.loading(listSlot, "Kraunamas darbo grafikas...");
        host.list(root + "/schedule", items -> host.list(root + "/blocks", blocks -> {
            listSlot.removeAllViews();
            List<JSONObject> schedules = new ArrayList<>();
            for (int i = 0; i < items.length(); i++) {
                JSONObject s = items.optJSONObject(i);
                if (s != null) schedules.add(s);
            }
            schedules.sort((a, b) -> {
                String da = a.optString("workDate", "");
                if (da.isEmpty() || "null".equals(da)) da = nextDateForDay(a.optInt("dayOfWeek"));
                String db = b.optString("workDate", "");
                if (db.isEmpty() || "null".equals(db)) db = nextDateForDay(b.optInt("dayOfWeek"));
                return da.compareTo(db);
            });
            if (schedules.isEmpty() && blocks.length() == 0) {
                LinearLayout empty = Screens.card(listSlot);
                Screens.label(empty, "Darbo grafikas dar nesudarytas.", false);
                return;
            }
            Set<Integer> mergedBlockIds = new HashSet<>();
            for (JSONObject s : schedules) {
                int day = s.optInt("dayOfWeek");
                String rawDate = s.optString("workDate", "");
                String workDate = (rawDate.isEmpty() || "null".equals(rawDate)) ? nextDateForDay(day) : rawDate;
                StringBuilder breakInfo = new StringBuilder();
                List<Integer> dayBreakIds = new ArrayList<>();
                for (int j = 0; j < blocks.length(); j++) {
                    JSONObject b = blocks.optJSONObject(j);
                    if (b == null) continue;
                    String st = b.optString("startAt", ""), en = b.optString("endAt", "");
                    if (st.length() >= 16 && en.length() >= 16) {
                        String d1 = st.substring(0, 10), t1 = st.substring(11, 16);
                        String d2 = en.substring(0, 10), t2 = en.substring(11, 16);
                        boolean fullDay = !d1.equals(d2) || ("00:00".equals(t1) && "23:59".equals(t2));
                        if (!fullDay && d1.equals(workDate)) {
                            if (breakInfo.length() > 0) breakInfo.append(", ");
                            breakInfo.append(t1).append("–").append(t2);
                            mergedBlockIds.add(b.optInt("id"));
                            dayBreakIds.add(b.optInt("id"));
                        }
                    }
                }
                boolean weekly = rawDate.isEmpty() || "null".equals(rawDate);
                String title = weekly ? "Kas savaitę • " + dayName(day) : workDate + " (" + dayName(day) + ")";
                String subtitle = shortTime(s.optString("startTime")) + "–" + shortTime(s.optString("endTime"))
                        + (breakInfo.length() > 0 ? "  •  pertrauka " + breakInfo : "")
                        + "  •  vietų: " + s.optInt("capacity");
                Screens.menuCard(listSlot, "🗓", title, subtitle, v -> {
                    if (dayBreakIds.isEmpty()) {
                        Screens.confirm(host, "Pašalinti darbo laiką?",
                                () -> host.changed("DELETE", root + "/schedule/" + s.optInt("id"), null, this::schedule));
                    } else {
                        new AlertDialog.Builder(host)
                                .setTitle(workDate + " (" + dayName(day) + ")")
                                .setItems(new String[]{"Pašalinti tik pertrauką", "Pašalinti visą darbo dieną"}, (d, which) -> {
                                    if (which == 0) host.changed("DELETE", root + "/blocks/" + dayBreakIds.get(0), null, this::schedule);
                                    else host.changed("DELETE", root + "/schedule/" + s.optInt("id"), null, this::schedule);
                                })
                                .show();
                    }
                });
            }
            for (int j = 0; j < blocks.length(); j++) {
                JSONObject b = blocks.optJSONObject(j);
                if (b == null || mergedBlockIds.contains(b.optInt("id"))) continue;
                String formatted = formatVacationBlock(Screens.str(b, "startAt"), Screens.str(b, "endAt"), Screens.str(b, "reason"));
                int nl = formatted.indexOf('\n');
                String title = nl > 0 ? formatted.substring(0, nl) : formatted;
                String subtitle = nl > 0 ? formatted.substring(nl + 1) : "";
                Screens.tintedMenuCard(listSlot, "☀", title, subtitle,
                        Screens.SURFACE_AMBER, 0xFFE8C480, 0xFFFCE2B3,
                        v -> Screens.confirm(host, "Pašalinti atostogas / nedarbo laiką?",
                                () -> host.changed("DELETE", root + "/blocks/" + b.optInt("id"), null, this::schedule)));
            }
        }));
    }

    private void vacationForm(String root) {
        ScrollView scroll = new ScrollView(host);
        LinearLayout column = new LinearLayout(host);
        column.setOrientation(LinearLayout.VERTICAL);
        int pad = Screens.dp(host, 18);
        column.setPadding(pad, Screens.dp(host, 10), pad, Screens.dp(host, 4));
        scroll.addView(column);

        LocalDate initialStart = LocalDate.now().plusDays(7);
        LocalDate initialEnd = initialStart.plusDays(6);
        LocalDate[] startDate = {initialStart};
        LocalDate[] endDate = {initialEnd};

        Screens.label(column, "Atostogų pradžia (nuo)", false);
        Button startBtn = Screens.secondaryButton(column, "", null);
        Screens.label(column, "Atostogų pabaiga (iki)", false);
        Button endBtn = Screens.secondaryButton(column, "", null);

        Runnable updateLabels = () -> {
            long days = ChronoUnit.DAYS.between(startDate[0], endDate[0]) + 1;
            startBtn.setText("📅 Nuo: " + startDate[0] + " (" + dayName(startDate[0].getDayOfWeek().getValue()) + ")");
            endBtn.setText("📅 Iki: " + endDate[0] + " (" + dayName(endDate[0].getDayOfWeek().getValue()) + ") • " + Math.max(1, days) + " d.");
        };
        updateLabels.run();

        long todayMillis = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
        startBtn.setOnClickListener(v -> {
            DatePickerDialog dp = new DatePickerDialog(host, (view, y, m, d) -> {
                startDate[0] = LocalDate.of(y, m + 1, d);
                if (endDate[0].isBefore(startDate[0])) endDate[0] = startDate[0].plusDays(6);
                updateLabels.run();
            }, startDate[0].getYear(), startDate[0].getMonthValue() - 1, startDate[0].getDayOfMonth());
            dp.getDatePicker().setMinDate(todayMillis);
            dp.show();
        });

        endBtn.setOnClickListener(v -> {
            DatePickerDialog dp = new DatePickerDialog(host, (view, y, m, d) -> {
                endDate[0] = LocalDate.of(y, m + 1, d);
                if (endDate[0].isBefore(startDate[0])) startDate[0] = endDate[0];
                updateLabels.run();
            }, endDate[0].getYear(), endDate[0].getMonthValue() - 1, endDate[0].getDayOfMonth());
            dp.getDatePicker().setMinDate(todayMillis);
            dp.show();
        });

        Screens.label(column, "Greitas trukmės pasirinkimas", false);
        LinearLayout quickRow = new LinearLayout(host);
        quickRow.setOrientation(LinearLayout.HORIZONTAL);
        Button oneDay = new Button(host);
        oneDay.setText("1 diena");
        oneDay.setAllCaps(false);
        oneDay.setOnClickListener(v -> { endDate[0] = startDate[0]; updateLabels.run(); });
        Button oneWeek = new Button(host);
        oneWeek.setText("1 savaitė (7 d.)");
        oneWeek.setAllCaps(false);
        oneWeek.setOnClickListener(v -> { endDate[0] = startDate[0].plusDays(6); updateLabels.run(); });
        quickRow.addView(oneDay, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        quickRow.addView(oneWeek, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        column.addView(quickRow);

        EditText reasonInput = Screens.field(column, "Priežastis", "Atostogos");
        AlertDialog dialog = new AlertDialog.Builder(host)
                .setTitle("Atostogos / laisvadieniai")
                .setView(scroll)
                .setPositiveButton("Išsaugoti", null)
                .setNegativeButton("Atšaukti", null)
                .create();
        dialog.setOnShowListener(di -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String reason = reasonInput.getText().toString().trim();
            if (reason.isEmpty()) reason = "Atostogos";
            if (reason.length() > 80) {
                Screens.notice(host, "Priežastis per ilga (maks. 80 simbolių)");
                return;
            }
            dialog.dismiss();
            host.changed("POST", root + "/blocks",
                    Api.json("startAt", startDate[0] + "T00:00:00", "endAt", endDate[0].plusDays(1) + "T00:00:00", "reason", reason),
                    this::schedule);
        }));
        dialog.show();
    }

    private void scheduleForm(String root) {
        ScrollView scroll = new ScrollView(host);
        LinearLayout column = new LinearLayout(host);
        column.setOrientation(LinearLayout.VERTICAL);
        int pad = Screens.dp(host, 18);
        column.setPadding(pad, Screens.dp(host, 10), pad, Screens.dp(host, 4));
        scroll.addView(column);

        LocalDate initialDate = LocalDate.parse(nextDateForDay(1));
        LocalDate[] selectedDate = {initialDate};
        int[] selectedDayOfWeek = {initialDate.getDayOfWeek().getValue()};
        TextView selectedDayLabel = Screens.label(column, "Pasirinkta diena: " + initialDate + " (" + dayName(selectedDayOfWeek[0]) + ")", false);

        CalendarView calendar = new CalendarView(host);
        calendar.setMinDate(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
        calendar.setDate(initialDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(), false, true);
        calendar.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            LocalDate picked = LocalDate.of(year, month + 1, dayOfMonth);
            selectedDate[0] = picked;
            selectedDayOfWeek[0] = picked.getDayOfWeek().getValue();
            selectedDayLabel.setText("Pasirinkta diena: " + picked + " (" + dayName(selectedDayOfWeek[0]) + ")");
        });
        column.addView(calendar, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        android.widget.CheckBox weekly = new android.widget.CheckBox(host);
        weekly.setText("Kartoti kiekvieną savaitę pasirinktą savaitės dieną");
        column.addView(weekly);
        Screens.label(column, "Darbo valandos (00:00 – vidurnaktis)", false);
        LinearLayout workHoursRow = new LinearLayout(host);
        workHoursRow.setOrientation(LinearLayout.HORIZONTAL);
        EditText startInput = styledInlineTimeInput("09:00");
        EditText endInput = styledInlineTimeInput("17:00");
        LinearLayout.LayoutParams leftP = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        leftP.rightMargin = Screens.dp(host, 8);
        LinearLayout.LayoutParams rightP = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        workHoursRow.addView(startInput, leftP);
        workHoursRow.addView(endInput, rightP);
        column.addView(workHoursRow);

        Screens.label(column, "Pietų pertrauka (nuo – iki, nebūtina)", false);
        LinearLayout breakRow = new LinearLayout(host);
        breakRow.setOrientation(LinearLayout.HORIZONTAL);
        EditText breakStartInput = styledInlineTimeInput("12:00");
        EditText breakEndInput = styledInlineTimeInput("13:00");
        LinearLayout.LayoutParams bLeftP = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        bLeftP.rightMargin = Screens.dp(host, 8);
        LinearLayout.LayoutParams bRightP = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        breakRow.addView(breakStartInput, bLeftP);
        breakRow.addView(breakEndInput, bRightP);
        column.addView(breakRow);

        EditText capInput = Screens.field(column, "Priimamų gyvūnų skaičius vienu metu", "2");
        capInput.setInputType(InputType.TYPE_CLASS_NUMBER);

        AlertDialog dialog = new AlertDialog.Builder(host)
                .setTitle("Darbo diena ir valandos")
                .setView(scroll)
                .setPositiveButton("Išsaugoti", null)
                .setNegativeButton("Atšaukti", null)
                .create();
        dialog.setOnShowListener(di -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                if (selectedDate[0].isBefore(LocalDate.now())) {
                    Screens.notice(host, "Pasirinkite šiandienos arba būsimą darbo dieną");
                    return;
                }
                int dayOfWeek = selectedDayOfWeek[0];
                String workDate = selectedDate[0].toString();
                String startTime = startInput.getText().toString().trim();
                String endTime = endInput.getText().toString().trim();
                String breakStart = shortTime(breakStartInput.getText().toString().trim());
                String breakEnd = shortTime(breakEndInput.getText().toString().trim());
                int capacity = Integer.parseInt(capInput.getText().toString().trim());
                if (capacity <= 0 || capacity > 100 || startTime.isEmpty() || endTime.isEmpty()) {
                    Screens.notice(host, "Patikrinkite darbo valandas, pertrauką ir vietų skaičių");
                    return;
                }
                LocalTime wStart = LocalTime.parse(startTime);
                LocalTime wEnd = LocalTime.parse(endTime);
                if (!wEnd.equals(LocalTime.MIDNIGHT) && !wEnd.isAfter(wStart)) {
                    Screens.notice(host, "Patikrinkite darbo valandas, pertrauką ir vietų skaičių");
                    return;
                }
                boolean hasBreakStart = !breakStart.isEmpty();
                boolean hasBreakEnd = !breakEnd.isEmpty();
                if (hasBreakStart != hasBreakEnd) {
                    Screens.notice(host, "Patikrinkite darbo valandas, pertrauką ir vietų skaičių");
                    return;
                }
                if (hasBreakStart) {
                    LocalTime bStart = LocalTime.parse(breakStart);
                    LocalTime bEnd = LocalTime.parse(breakEnd);
                    if (!bEnd.isAfter(bStart) || bStart.isBefore(wStart) || (!wEnd.equals(LocalTime.MIDNIGHT) && bEnd.isAfter(wEnd))) {
                        Screens.notice(host, "Patikrinkite darbo valandas, pertrauką ir vietų skaičių");
                        return;
                    }
                }
                dialog.dismiss();
                JSONObject hours = Api.json("dayOfWeek", dayOfWeek, "startTime", startTime,
                        "endTime", endTime, "capacity", capacity);
                if (!weekly.isChecked()) hours.put("workDate", workDate);
                if (hasBreakStart) {
                    hours.put("breakStart", breakStart);
                    hours.put("breakEnd", breakEnd);
                }
                host.changed("POST", root + "/schedule", hours, this::schedule);
            } catch (Exception e) {
                Screens.notice(host, "Patikrinkite darbo valandas, pertrauką ir vietų skaičių");
            }
        }));
        dialog.show();
    }

    private EditText styledInlineTimeInput(String initial) {
        EditText input = new EditText(host);
        input.setHint(initial);
        input.setText(initial);
        input.setSingleLine(true);
        input.setTextSize(15);
        input.setTextColor(Screens.TEXT_PRIMARY);
        input.setHintTextColor(Screens.TEXT_HINT);
        input.setBackground(Screens.roundedRect(host, Screens.SURFACE_CARD, Screens.BORDER_INPUT, 1, 12));
        input.setPadding(Screens.dp(host, 12), Screens.dp(host, 10), Screens.dp(host, 12), Screens.dp(host, 10));
        input.setMinHeight(Screens.dp(host, 48));
        return input;
    }
}
