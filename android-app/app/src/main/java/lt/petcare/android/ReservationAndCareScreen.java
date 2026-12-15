package lt.petcare.android;

import android.app.AlertDialog;
import android.text.InputType;
import android.text.method.DigitsKeyListener;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import static lt.petcare.android.PetCareLabels.*;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Handles reservations, chat messages, reviews, care progress tracking, incidents, and photos. */
final class ReservationAndCareScreen {
    private final WorkspaceActivity host;
    private AlertDialog activeReasonDialog;

    ReservationAndCareScreen(WorkspaceActivity host) {
        this.host = host;
    }

    void dismissDialogs() {
        if (activeReasonDialog != null && activeReasonDialog.isShowing()) {
            activeReasonDialog.dismiss();
        }
        activeReasonDialog = null;
    }

    void reservations() {
        host.screen("reservations", host.client() ? "Mano rezervacijos" : "Mano paskirti darbai");
        LinearLayout page = host.page();
        Screens.sectionTitle(page, "REZERVACIJŲ SĄRAŠAS");
        LinearLayout listSlot = new LinearLayout(host);
        listSlot.setOrientation(LinearLayout.VERTICAL);
        page.addView(listSlot);
        Screens.loading(listSlot, "Kraunamos rezervacijos...");
        host.list("/api/reservations", items -> {
            listSlot.removeAllViews();
            if (items.length() == 0) {
                LinearLayout empty = Screens.card(listSlot);
                Screens.label(empty, "Rezervacijų kol kas nėra.", false);
                return;
            }
            for (int i = 0; i < items.length(); i++) {
                JSONObject booking = items.optJSONObject(i);
                if (booking == null) continue;
                String status = booking.optString("status");
                String title = booking.optString("serviceName", "Paslauga #" + booking.optInt("serviceId"));
                String subtitle = booking.optString("date") + " " + shortTime(booking.optString("time"))
                        + "  •  " + statusLabel(status)
                        + "  •  #" + booking.optInt("id");
                String listReason = Screens.str(booking, "statusReason").replaceAll("\\s+", " ").trim();
                if (!listReason.isEmpty() && ("CANCELLED".equals(status) || "REJECTED".equals(status))) {
                    if (listReason.length() > 85) {
                        listReason = listReason.substring(0, 85) + "…";
                    }
                    subtitle += "\nPriežastis: " + listReason;
                }
                int fill = Screens.SURFACE_CARD;
                int border = Screens.BORDER_SOFT;
                int iconBg = Screens.SURFACE_AMBER;
                if ("IN_PROGRESS".equals(status)) { fill = Screens.SURFACE_TEAL; border = 0xFFB2DFDB; iconBg = 0xFFC8E6E2; }
                else if ("CANCELLED".equals(status) || "REJECTED".equals(status)) { fill = Screens.SURFACE_DANGER; border = Screens.BORDER_DANGER; iconBg = 0xFFFAD2CF; }
                else if ("CONFIRMED".equals(status) || "COMPLETED".equals(status)) { fill = Screens.SURFACE_MINT; border = 0xFFB8DCCB; iconBg = 0xFFCFE8DC; }
                Screens.tintedMenuCard(listSlot, statusIcon(status), title, subtitle, fill, border, iconBg,
                        v -> reservationDetails(booking));
            }
        });
    }

    void reservationDetails(JSONObject reservation) {
        int id = reservation.optInt("id");
        String path = "/api/reservations/" + id;
        String status = reservation.optString("status");
        host.screen("reservation", reservation.toString(), "", "Rezervacija #" + id);
        LinearLayout page = host.page();

        LinearLayout infoCard = Screens.card(page);
        Screens.statusBadge(infoCard, status);
        Screens.infoRow(infoCard, "Data ir laikas",
                reservation.optString("date") + " " + shortTime(reservation.optString("time")), true);
        int petId = reservation.optInt("petId");
        String petName = Screens.str(reservation, "petName", "#" + petId);
        String petPhotoUrl = Screens.str(reservation, "petPhotoUrl");
        boolean hasPetPhoto = !petPhotoUrl.isEmpty();
        android.view.View.OnClickListener avatarClick = null;
        if (host.client() && petId > 0) {
            avatarClick = v -> {
                if (!hasPetPhoto) {
                    host.startPetPhotoPicker(petId);
                    return;
                }
                new AlertDialog.Builder(host)
                        .setTitle(petName)
                        .setItems(new String[]{"📷 Pakeisti augintinio nuotrauką", "🖼 Peržiūrėti nuotrauką"}, (d, which) -> {
                            if (which == 0) host.startPetPhotoPicker(petId);
                            else host.showPhoto(petName, petPhotoUrl);
                        })
                        .show();
            };
        } else if (hasPetPhoto) {
            avatarClick = v -> host.showPhoto(petName, petPhotoUrl);
        }
        Screens.AvatarSlot petAvatar = Screens.petInfoRow(infoCard, "Augintinis", petName, "🐾", true, avatarClick);
        if (hasPetPhoto) {
            WorkspaceActivity.ScreenState detailsScreen = host.currentScreen();
            host.api().bitmap(petPhotoUrl, 256, (bitmap, err) -> {
                if (err == null && bitmap != null && host.currentScreen() == detailsScreen) {
                    petAvatar.setPhoto(bitmap);
                }
            });
        }
        Screens.infoRow(infoCard, "Paslauga",
                Screens.str(reservation, "serviceName", "#" + reservation.optInt("serviceId")), true);
        String statusReason = Screens.str(reservation, "statusReason");
        boolean showReason = !statusReason.isEmpty() && ("REJECTED".equals(status) || "CANCELLED".equals(status));
        Screens.infoRow(infoCard, "Prižiūrėtojas",
                Screens.str(reservation, "employeeName", "#" + reservation.optInt("employeeId")), showReason);
        if (showReason) {
            String reasonTitle = "REJECTED".equals(status) ? "Atmetimo priežastis" : "Atšaukimo priežastis";
            Screens.infoRow(infoCard, reasonTitle, statusReason, false);
        }

        Screens.sectionTitle(page, "KOMUNIKACIJA IR PRIEŽIŪRA");
        Screens.menuCard(page, "💬", "Žinutės", "Susirašinėjimas dėl šios rezervacijos", v -> messages(reservation));
        Screens.menuCard(page, "⭐", "Atsiliepimai", "Įvertinimai ir komentarai apie paslaugą", v -> reviews(reservation));
        Screens.menuCard(page, "📋", "Priežiūros eiga ir incidentai", "Atlikti veiksmai, nuotraukos ir eigos ataskaita", v -> care(reservation));

        boolean hasActions = (host.client() && !"IN_PROGRESS".equals(status))
                || (host.employee() && ("PENDING".equals(status) || "CONFIRMED".equals(status) || "IN_PROGRESS".equals(status)));
        if (hasActions) {
            Screens.sectionTitle(page, "VEIKSMAI");
        }
        if (host.client()) {
            if ("PENDING".equals(status) || "CONFIRMED".equals(status)) {
                Screens.button(page, "Keisti laiką", v -> {
                    v.setEnabled(false);
                    host.api().object("GET", "/api/services/" + reservation.optInt("serviceId"), null, (service, error) -> {
                        if (error != null) {
                            v.setEnabled(true);
                            host.fail(error);
                        } else {
                            host.openBooking(service, reservation);
                        }
                    });
                });
                Screens.dangerButton(page, "Atšaukti", v -> openReasonDialog(
                        "Atšaukti rezervaciją",
                        "Atšaukimo priežastis (nebūtina)",
                        "Patvirtinti atšaukimą",
                        false,
                        "",
                        path + "/status",
                        "CANCELLED"));
            }
            if (!"IN_PROGRESS".equals(status)) {
                Screens.dangerButton(page, "Ištrinti rezervaciją", v -> Screens.confirm(host, "Ištrinti šią rezervaciją?",
                        () -> host.changed("DELETE", path, null, host::openReservations)));
            }
        } else if (host.employee()) {
            if ("PENDING".equals(status)) {
                Screens.button(page, "Patvirtinti", v -> host.changed("POST", path + "/status", Api.json("status", "CONFIRMED"), host::openReservations));
                Screens.dangerButton(page, "Atmesti", v -> openReasonDialog(
                        "Atmesti rezervaciją",
                        "Atmetimo priežastis * (pvz., užimtas laikas)",
                        "Atmesti rezervaciją",
                        true,
                        "Įrašykite atmetimo priežastį",
                        path + "/status",
                        "REJECTED"));
            } else if ("CONFIRMED".equals(status)) {
                Screens.button(page, "Pradėti paslaugą", v -> host.changed("POST", path + "/care/start", null, host::openReservations));
                Screens.dangerButton(page, "Atšaukti rezervaciją", v -> openReasonDialog(
                        "Atšaukti patvirtintą rezervaciją",
                        "Atšaukimo priežastis * (pvz., liga, grafiko pokytis)",
                        "Atšaukti rezervaciją",
                        true,
                        "Įrašykite atšaukimo priežastį",
                        path + "/status",
                        "CANCELLED"));
            } else if ("IN_PROGRESS".equals(status)) {
                Screens.button(page, "Užbaigti paslaugą", v -> Screens.confirm(host, "Užbaigti šią paslaugą?",
                        () -> host.changed("POST", path + "/care/finish", null, host::openReservations)));
            }
        }
    }

    private void openReasonDialog(String title, String fieldLabel, String positiveLabel,
                                  boolean required, String emptyNotice,
                                  String statusPath, String nextStatus) {
        if (host.isFinishing() || host.isDestroyed()) return;
        if (activeReasonDialog != null && activeReasonDialog.isShowing()) return;
        ScrollView scroll = new ScrollView(host);
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Screens.dp(host, 20);
        box.setPadding(pad, Screens.dp(host, 12), pad, Screens.dp(host, 8));
        EditText reasonInput = Screens.paragraph(box, fieldLabel, "");
        scroll.addView(box);

        AlertDialog dialog = new AlertDialog.Builder(host)
                .setTitle(title)
                .setView(scroll)
                .setNegativeButton("Grįžti", null)
                .setPositiveButton(positiveLabel, null)
                .create();
        activeReasonDialog = dialog;
        dialog.setOnDismissListener(di -> {
            if (activeReasonDialog == dialog) activeReasonDialog = null;
        });
        dialog.setOnShowListener(di -> {
            android.widget.Button positiveBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positiveBtn.setOnClickListener(v -> {
                String reason = reasonInput.getText().toString().trim();
                if (required && reason.isEmpty()) {
                    Screens.notice(host, emptyNotice);
                    return;
                }
                if (reason.length() > 500) {
                    Screens.notice(host, "Priežastis per ilga (maks. 500 simbolių)");
                    return;
                }
                positiveBtn.setEnabled(false);
                host.changed("POST", statusPath,
                        Api.json("status", nextStatus, "reason", reason),
                        () -> {
                            if (dialog.isShowing()) dialog.dismiss();
                            host.openReservations();
                        },
                        () -> {
                            if (dialog.isShowing()) positiveBtn.setEnabled(true);
                        });
            });
        });
        dialog.show();
    }

    void messages(JSONObject reservation) {
        int rid = reservation.optInt("id");
        String path = "/api/reservations/" + rid + "/messages";
        host.screen("messages", reservation.toString(), "", "Žinutės • #" + rid);
        LinearLayout page = host.page();
        Screens.button(page, "+ Siųsti žinutę", v -> openSendMessage(reservation, path));
        Screens.sectionTitle(page, "SUSIRAŠINĖJIMAS");
        LinearLayout listSlot = new LinearLayout(host);
        listSlot.setOrientation(LinearLayout.VERTICAL);
        page.addView(listSlot);
        Screens.loading(listSlot, "Kraunamos žinutės...");
        host.list(path, items -> {
            listSlot.removeAllViews();
            if (items.length() == 0) {
                LinearLayout empty = Screens.card(listSlot);
                Screens.label(empty, "Žinučių dar nėra. Pradėkite pokalbį su kita puse.", false);
                return;
            }
            for (int i = 0; i < items.length(); i++) {
                JSONObject item = items.optJSONObject(i);
                if (item == null) continue;
                boolean unread = item.optBoolean("unread");
                LinearLayout card = unread
                        ? Screens.tintedCard(listSlot, Screens.SURFACE_MINT, Screens.BRAND_PRIMARY)
                        : Screens.card(listSlot);
                if (unread) {
                    Screens.badge(card, "● Neperskaityta žinutė", Screens.BRAND_PRIMARY, 0xFFFFFFFF);
                }
                TextView title = Screens.label(card, Screens.str(item, "title") + (item.optBoolean("edited") ? " (redaguota)" : ""), true);
                title.setTextSize(16);
                String senderName = Screens.str(item, "senderName");
                String recipientName = Screens.str(item, "recipientName");
                if (!senderName.isEmpty()) {
                    String routeLabel = recipientName.isEmpty() ? senderName : (senderName + " → " + recipientName);
                    TextView peopleView = Screens.label(card, routeLabel, false);
                    peopleView.setTextSize(12);
                }
                Screens.label(card, Screens.str(item, "text"), false);
                String meta = "Išsiųsta: " + Screens.formatDateTime(Screens.str(item, "sentAt"));
                String readAt = Screens.str(item, "readAt");
                if (!readAt.isEmpty()) {
                    meta += "  •  Perskaityta: " + Screens.formatDateTime(readAt);
                }
                TextView metaView = Screens.label(card, meta, false);
                metaView.setTextSize(12);
                if (unread || item.optInt("senderId") == host.myId()) {
                    Screens.secondaryButton(card, "Atverti žinutę #" + item.optInt("id"), v -> messageActions(reservation, item));
                }
            }
        });
    }

    private void openSendMessage(JSONObject reservation, String path) {
        int primaryId = host.client() ? reservation.optInt("employeeId") : reservation.optInt("clientId");
        String primaryLabel = host.client()
                ? ("Prižiūrėtojas: " + Screens.str(reservation, "employeeName", "#" + primaryId))
                : ("Klientas: " + Screens.str(reservation, "clientName", "#" + primaryId));
        int ownerId = reservation.isNull("companyOwnerId") ? 0 : reservation.optInt("companyOwnerId", 0);
        if (ownerId > 0 && ownerId != host.myId() && ownerId != primaryId) {
            String ownerLabel = "Įmonės vadovas: " + Screens.str(reservation, "companyOwnerName", "#" + ownerId);
            android.widget.ScrollView scroll = new android.widget.ScrollView(host);
            LinearLayout box = new LinearLayout(host);
            box.setOrientation(LinearLayout.VERTICAL);
            int pad = Screens.dp(host, 18);
            box.setPadding(pad, Screens.dp(host, 10), pad, Screens.dp(host, 6));
            scroll.addView(box);
            Spinner recipientSpinner = host.choice(box, "Gavėjas", new String[]{primaryLabel, ownerLabel});
            EditText titleInput = Screens.field(box, "Tema", "");
            EditText textInput = Screens.paragraph(box, "Tekstas", "");
            AlertDialog dialog = new AlertDialog.Builder(host)
                    .setTitle("Nauja žinutė")
                    .setView(scroll)
                    .setNegativeButton("Atšaukti", null)
                    .setPositiveButton("Išsaugoti", null)
                    .create();
            dialog.setOnShowListener(di -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String title = titleInput.getText().toString().trim();
                String text = textInput.getText().toString().trim();
                if (title.isEmpty() || text.isEmpty()) {
                    Screens.notice(host, "Užpildykite visus laukus");
                    return;
                }
                int recipient = recipientSpinner.getSelectedItemPosition() == 0 ? primaryId : ownerId;
                dialog.dismiss();
                host.changed("POST", path, Api.json("title", title, "text", text, "recipientId", recipient),
                        () -> messages(reservation));
            }));
            dialog.show();
        } else {
            host.form("Nauja žinutė", new String[]{"Tema", "Tekstas"}, null,
                    a -> host.changed("POST", path, Api.json("title", a[0], "text", a[1], "recipientId", primaryId),
                            () -> messages(reservation)));
        }
    }

    private void messageActions(JSONObject reservation, JSONObject item) {
        String path = "/api/reservations/" + reservation.optInt("id") + "/messages/" + item.optInt("id");
        List<String> choices = new ArrayList<>();
        if (item.optBoolean("unread")) choices.add("Pažymėti perskaityta");
        if (item.optInt("senderId") == host.myId()) choices.add("Redaguoti mano žinutę");
        if (choices.isEmpty()) return;
        new AlertDialog.Builder(host)
                .setTitle("Žinutė")
                .setItems(choices.toArray(new String[0]), (d, which) -> {
                    if (choices.get(which).startsWith("Pažymėti")) {
                        host.changed("POST", path + "/read", null, () -> messages(reservation));
                    } else {
                        host.form("Redaguoti žinutę", new String[]{"Tema", "Tekstas"},
                                new String[]{item.optString("title"), item.optString("text")},
                                a -> host.changed("PUT", path, Api.json("title", a[0], "text", a[1]), () -> messages(reservation)));
                    }
                })
                .show();
    }

    void reviews(JSONObject reservation) {
        int rid = reservation.optInt("id");
        String path = "/api/reservations/" + rid + "/reviews";
        host.screen("reviews", reservation.toString(), "", "Atsiliepimai • #" + rid);
        LinearLayout page = host.page();
        boolean completed = "COMPLETED".equals(reservation.optString("status"));
        LinearLayout actionSlot = new LinearLayout(host);
        actionSlot.setOrientation(LinearLayout.VERTICAL);
        page.addView(actionSlot);
        if (completed) {
            Screens.button(actionSlot, "+ Palikti atsiliepimą", v -> openReviewDialog(reservation, path));
        }
        Screens.sectionTitle(page, "PALIKTI ATSILIEPIMAI");
        LinearLayout listSlot = new LinearLayout(host);
        listSlot.setOrientation(LinearLayout.VERTICAL);
        page.addView(listSlot);
        Screens.loading(listSlot, "Kraunami atsiliepimai...");
        host.list(path, items -> {
            listSlot.removeAllViews();
            boolean alreadyReviewed = false;
            for (int i = 0; i < items.length(); i++) {
                JSONObject r = items.optJSONObject(i);
                if (r != null && r.optInt("senderId") == host.myId()) {
                    alreadyReviewed = true;
                    break;
                }
            }
            if (completed && alreadyReviewed) {
                actionSlot.removeAllViews();
                Screens.badge(actionSlot, "✓ Jūs jau palikote atsiliepimą šiai rezervacijai",
                        Screens.SURFACE_MINT, Screens.BRAND_PRIMARY);
            }
            if (items.length() == 0) {
                LinearLayout empty = Screens.card(listSlot);
                Screens.label(empty, "Atsiliepimų dar nėra.", false);
                return;
            }
            for (int i = 0; i < items.length(); i++) {
                JSONObject r = items.optJSONObject(i);
                if (r == null) continue;
                LinearLayout card = Screens.card(listSlot);
                String badgeText = "★ " + r.optInt("rating") + " / 5";
                if (!r.isNull("petBehaviorRating") && r.optInt("petBehaviorRating") > 0) {
                    badgeText += "  •  Gyvūno elgesys: ★ " + r.optInt("petBehaviorRating") + " / 5";
                }
                Screens.badge(card, badgeText, Screens.SURFACE_AMBER, Screens.TEXT_AMBER);
                String commentText = r.isNull("comment") ? "" : r.optString("comment", "").trim();
                if (!commentText.isEmpty()) {
                    Screens.label(card, commentText, false);
                }
            }
        });
    }

    void myReviews() {
        host.screen("my_reviews", "Mano atsiliepimai");
        LinearLayout page = host.page();
        LinearLayout summarySlot = new LinearLayout(host);
        summarySlot.setOrientation(LinearLayout.VERTICAL);
        page.addView(summarySlot);

        Screens.sectionTitle(page, "GAUTI ATSILIEPIMAI");
        LinearLayout listSlot = new LinearLayout(host);
        listSlot.setOrientation(LinearLayout.VERTICAL);
        page.addView(listSlot);
        Screens.loading(listSlot, "Kraunami mano atsiliepimai...");

        host.list("/api/ratings/users/" + host.myId() + "/reviews", items -> {
            summarySlot.removeAllViews();
            listSlot.removeAllViews();
            int count = items.length();
            if (count == 0) {
                LinearLayout empty = Screens.card(listSlot);
                Screens.label(empty, "Gautų atsiliepimų kol kas nėra.", false);
                return;
            }
            double sum = 0;
            for (int i = 0; i < count; i++) {
                JSONObject r = items.optJSONObject(i);
                if (r != null) sum += r.optInt("rating");
            }
            LinearLayout summaryCard = Screens.tintedCard(summarySlot, Screens.SURFACE_AMBER, 0xFFE6C891);
            String avg = String.format(java.util.Locale.ROOT, "%.1f", sum / count);
            TextView score = Screens.label(summaryCard, "★ " + avg + " / 5.0", true);
            score.setTextSize(22);
            score.setTextColor(Screens.TEXT_AMBER);
            String countWord = count == 1 ? "atsiliepimas" : (count % 10 >= 2 && count % 10 <= 9 && (count % 100 < 11 || count % 100 > 19) ? "atsiliepimai" : "atsiliepimų");
            String desc = host.employee()
                    ? count + " " + countWord + " iš klientų už atliktas paslaugas"
                    : count + " " + countWord + " iš prižiūrėtojų apie jus ir augintinį";
            Screens.label(summaryCard, desc, false);

            for (int i = 0; i < count; i++) {
                JSONObject r = items.optJSONObject(i);
                if (r == null) continue;
                LinearLayout card = Screens.card(listSlot);
                String badgeText = "★ " + r.optInt("rating") + " / 5";
                if (!r.isNull("petBehaviorRating") && r.optInt("petBehaviorRating") > 0) {
                    badgeText += "  •  Gyvūno elgesys: ★ " + r.optInt("petBehaviorRating") + " / 5";
                }
                Screens.badge(card, badgeText, Screens.SURFACE_AMBER, Screens.TEXT_AMBER);
                String serviceName = Screens.str(r, "serviceName");
                int rid = r.optInt("reservationId");
                if (!serviceName.isEmpty() || rid > 0) {
                    String header = serviceName.isEmpty() ? ("Rezervacija #" + rid) : (serviceName + "  •  #" + rid);
                    TextView h = Screens.label(card, header, true);
                    h.setTextSize(15);
                }
                String commentText = Screens.str(r, "comment");
                if (!commentText.isEmpty()) {
                    Screens.label(card, commentText, false);
                } else {
                    TextView noComment = Screens.label(card, "Be teksto komentaro", false);
                    noComment.setTextSize(13);
                }
                String senderName = Screens.str(r, "senderName");
                String createdAt = Screens.str(r, "createdAt");
                String dateLabel = !createdAt.isEmpty() ? Screens.formatDateTime(createdAt) : Screens.str(r, "reservationDate");
                String meta = senderName.isEmpty() ? dateLabel
                        : (dateLabel.isEmpty() ? ("Paliko: " + senderName) : ("Paliko: " + senderName + "  •  " + dateLabel));
                if (!meta.isEmpty()) {
                    TextView metaView = Screens.label(card, meta, false);
                    metaView.setTextSize(12);
                }
            }
        });
    }

    private void openReviewDialog(JSONObject reservation, String path) {
        String[] targets = host.client() ? new String[]{"Prižiūrėtojas", "Įmonė"} : new String[]{"Klientas"};
        new AlertDialog.Builder(host)
                .setTitle("Kam skirtas atsiliepimas?")
                .setItems(targets, (dialog, which) -> host.validatedForm(
                        "Įvertinimas",
                        host.employee() ? new String[]{"Įvertinimas (1–5)", "Gyvūno elgesys (1–5)", "Komentaras (nebūtina)"}
                                : new String[]{"Įvertinimas (1–5)", "Komentaras (nebūtina)"},
                        null,
                        a -> {
                            try {
                                int rating = Integer.parseInt(a[0]);
                                if (rating < 1 || rating > 5) throw new NumberFormatException();
                                JSONObject body = Api.json("rating", rating, "comment", a[a.length - 1]);
                                if (host.employee()) {
                                    int behavior = Integer.parseInt(a[1]);
                                    if (behavior < 1 || behavior > 5) throw new NumberFormatException();
                                    body.put("targetUserId", reservation.optInt("clientId"));
                                    body.put("petBehaviorRating", behavior);
                                } else if (which == 0) {
                                    body.put("targetUserId", reservation.optInt("employeeId"));
                                } else {
                                    host.api().object("GET", "/api/services/" + reservation.optInt("serviceId"), null, (service, error) -> {
                                        if (error != null) host.fail(error);
                                        else {
                                            try { body.put("targetCompanyId", service.optInt("companyId")); } catch (Exception ignored) {}
                                            host.changed("POST", path, body, () -> reviews(reservation));
                                        }
                                    });
                                    return true;
                                }
                                host.changed("POST", path, body, () -> reviews(reservation));
                                return true;
                            } catch (Exception e) {
                                Screens.notice(host, "Įveskite įvertinimą nuo 1 iki 5");
                                return false;
                            }
                        }))
                .show();
    }

    void care(JSONObject reservation) {
        int rid = reservation.optInt("id");
        String root = "/api/reservations/" + rid;
        String status = Screens.str(reservation, "status");
        host.screen("care", reservation.toString(), "", "Priežiūros eiga • #" + rid);
        LinearLayout page = host.page();
        Screens.statusBadge(page, status);

        LinearLayout carePage = page;
        WorkspaceActivity.ScreenState careScreen = host.currentScreen();
        JSONObject[] loadedCare = {null};

        if (host.employee()) {
            if ("CONFIRMED".equals(status)) {
                Screens.button(page, "Pradėti paslaugą", v -> host.changed("POST", root + "/care/start", null, host::openReservations));
            }
            if ("IN_PROGRESS".equals(status)) {
                Screens.sectionTitle(page, "PRIŽIŪRĖTOJO VEIKSMAI");
                Screens.button(page, "Įrašyti atliktus veiksmus", v -> {
                    android.widget.ScrollView scroll = new android.widget.ScrollView(host);
                    LinearLayout fields = new LinearLayout(host);
                    fields.setOrientation(LinearLayout.VERTICAL);
                    int pad = Screens.dp(host, 18);
                    fields.setPadding(pad, Screens.dp(host, 10), pad, Screens.dp(host, 4));
                    scroll.addView(fields);
                    String prevActions = loadedCare[0] != null ? Screens.str(loadedCare[0], "actions") : "";
                    String prevKm = loadedCare[0] != null && !loadedCare[0].isNull("distanceKm") ? Double.toString(loadedCare[0].optDouble("distanceKm")) : "";
                    boolean prevFed = loadedCare[0] != null && loadedCare[0].optBoolean("fed", false);
                    EditText actions = Screens.paragraph(fields, "Atlikti veiksmai", prevActions);
                    EditText distance = Screens.field(fields, "Nueitas atstumas km (nebūtina)", prevKm);
                    distance.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
                    distance.setKeyListener(DigitsKeyListener.getInstance("0123456789.,"));
                    CheckBox fed = new CheckBox(host);
                    fed.setText("Gyvūnas pamaitintas");
                    fed.setChecked(prevFed);
                    fields.addView(fed);
                    AlertDialog dialog = new AlertDialog.Builder(host)
                            .setTitle("Priežiūros įrašas")
                            .setView(scroll)
                            .setPositiveButton("Išsaugoti", null)
                            .setNegativeButton("Atšaukti", null)
                            .create();
                    dialog.setOnShowListener(di -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(btn -> {
                        String actText = actions.getText().toString().trim();
                        if (actText.isEmpty()) {
                            Screens.notice(host, "Įrašykite atliktus veiksmus");
                            return;
                        }
                        try {
                            JSONObject body = Api.json("actions", actText, "fed", fed.isChecked());
                            String km = distance.getText().toString().trim().replace(',', '.');
                            if (!km.isEmpty()) {
                                double kmVal = Double.parseDouble(km);
                                if (!Double.isFinite(kmVal) || kmVal < 0 || kmVal > 100000) throw new NumberFormatException();
                                body.put("distanceKm", kmVal);
                            }
                            dialog.dismiss();
                            host.changed("PUT", root + "/care", body, () -> care(reservation));
                        } catch (Exception error) {
                            Screens.notice(host, "Neteisingas atstumas");
                        }
                    }));
                    dialog.show();
                });
                Screens.secondaryButton(page, "Pridėti gyvūno nuotrauką", v -> host.startPhotoPicker(rid));
                Screens.secondaryButton(page, "Užregistruoti incidentą", v -> host.form(
                        "Incidentas", new String[]{"Aprašymas"}, null,
                        a -> host.changed("POST", root + "/incidents", Api.json("text", a[0]), () -> care(reservation))));
                Screens.button(page, "Užbaigti paslaugą", v -> host.changed("POST", root + "/care/finish", null, host::openReservations));
            }
        }

        LinearLayout careCardSlot = new LinearLayout(host);
        careCardSlot.setOrientation(LinearLayout.VERTICAL);
        page.addView(careCardSlot);
        Screens.loading(careCardSlot, "Kraunama priežiūros ataskaita...");

        LinearLayout incidentsSlot = new LinearLayout(host);
        incidentsSlot.setOrientation(LinearLayout.VERTICAL);
        page.addView(incidentsSlot);

        host.api().object("GET", root + "/care", null, (value, error) -> {
            if (host.page() != carePage || host.currentScreen() != careScreen) return;
            careCardSlot.removeAllViews();
            Screens.sectionTitle(careCardSlot, "PRIEŽIŪROS ATASKAITA");
            LinearLayout card = Screens.card(careCardSlot);
            if (error == null) {
                loadedCare[0] = value;
                String dist = value.isNull("distanceKm") ? "Nenurodyta" : value.optString("distanceKm") + " km";
                String started = Screens.formatDateTime(Screens.str(value, "startedAt"));
                String ended = value.isNull("endedAt") ? "Vyksta dabar" : Screens.formatDateTime(Screens.str(value, "endedAt"));
                String actionsText = Screens.str(value, "actions", "Dar neįrašyta");
                Screens.infoRow(card, "Pradžia", started, true);
                Screens.infoRow(card, "Pabaiga", ended, true);
                Screens.infoRow(card, "Atlikti veiksmai", actionsText, true);
                Screens.infoRow(card, "Nueitas atstumas", dist, true);
                Screens.infoRow(card, "Gyvūnas pamaitintas", value.optBoolean("fed") ? "Taip" : "Ne", false);
                JSONArray photoUrls = value.optJSONArray("photoUrls");
                if (photoUrls != null && photoUrls.length() > 0) {
                    Screens.sectionTitle(card, "PRIEŽIŪROS NUOTRAUKOS");
                    for (int i = 0; i < photoUrls.length(); i++) {
                        String url = photoUrls.isNull(i) ? "" : photoUrls.optString(i, "").trim();
                        if (!url.isEmpty()) {
                            Screens.secondaryButton(card, "📷 Peržiūrėti nuotrauką " + (i + 1), v -> host.showPhoto("Gyvūno nuotrauka", url));
                        }
                    }
                }
            } else {
                Screens.label(card, "Priežiūros įrašo dar nėra.", false);
            }
        });

        host.list(root + "/incidents", items -> {
            incidentsSlot.removeAllViews();
            if (items.length() == 0) return;
            Screens.sectionTitle(incidentsSlot, "INCIDENTAI (" + items.length() + ")");
            for (int i = 0; i < items.length(); i++) {
                JSONObject item = items.optJSONObject(i);
                if (item == null) continue;
                LinearLayout card = Screens.tintedCard(incidentsSlot, Screens.SURFACE_AMBER, 0xFFE8C480);
                Screens.badge(card, "⚠ Incidentas", 0xFFFCE2B3, Screens.TEXT_AMBER);
                Screens.label(card, Screens.str(item, "text"), false);
            }
        });
    }
}
