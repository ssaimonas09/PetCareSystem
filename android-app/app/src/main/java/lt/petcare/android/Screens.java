package lt.petcare.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.inspector.WindowInspector;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.WeakHashMap;

/**
 * Shared Botanical Emerald UI kit designed around HCI (ŽKS) principles:
 * clear visual hierarchy, high contrast, icon + text affordances, color-blind-safe status cues,
 * 48dp+ touch targets, chunked key-value layouts, and human-friendly Lithuanian formatting.
 */
final class Screens {
    static final int BG_CANVAS = 0xFFF3F7F4;
    static final int SURFACE_CARD = 0xFFFFFFFF;
    static final int SURFACE_MINT = 0xFFE5F3EC;
    static final int SURFACE_AMBER = 0xFFFFF4E0;
    static final int SURFACE_TEAL = 0xFFE0F2F1;
    static final int SURFACE_DANGER = 0xFFFDECEC;

    static final int BRAND_PRIMARY = 0xFF1B5E43;
    static final int BRAND_ACCENT = 0xFF2E7D5B;
    static final int BORDER_SOFT = 0xFFD7E3DC;
    static final int BORDER_INPUT = 0xFFC0D2C8;
    static final int BORDER_DANGER = 0xFFF2B8B5;
    static final int DIVIDER_LIGHT = 0xFFE9F0EC;

    static final int TEXT_PRIMARY = 0xFF12261E;
    static final int TEXT_SECONDARY = 0xFF3E564C;
    static final int TEXT_HINT = 0xFF7B9388;
    static final int TEXT_AMBER = 0xFF8A4B00;
    static final int TEXT_TEAL = 0xFF0F4C45;
    static final int TEXT_DANGER = 0xFFB42318;

    private static final DateTimeFormatter HUMAN_DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ROOT);

    static volatile String lastNotice = "";
    static volatile String lastError = "";

    private Screens() {}

    static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    /** Safely reads a JSON string property without ever returning Android's literal "null" for JSONObject.NULL. */
    static String str(org.json.JSONObject json, String key) {
        return str(json, key, "");
    }

    static String str(org.json.JSONObject json, String key, String fallback) {
        if (json == null || key == null || json.isNull(key)) return fallback;
        String value = json.optString(key, "").trim();
        return (value.isEmpty() || "null".equalsIgnoreCase(value)) ? fallback : value;
    }

    /** Formats ISO-8601 timestamps (e.g. 2026-11-27T16:52:45) into clean human Lithuanian format (2026-11-27 16:52). */
    static String formatDateTime(String raw) {
        if (raw == null) return "–";
        String value = raw.trim();
        if (value.isEmpty() || "null".equalsIgnoreCase(value)) return "–";
        try {
            return LocalDateTime.parse(value).format(HUMAN_DATE_TIME);
        } catch (Exception ignored) {
            String cleaned = value.replace('T', ' ');
            int dot = cleaned.indexOf('.');
            if (dot > 0) cleaned = cleaned.substring(0, dot);
            if (cleaned.length() >= 16) return cleaned.substring(0, 16);
            return cleaned;
        }
    }

    /** Translates raw technical/HTTP errors into clear Lithuanian messages for end users. */
    static String friendlyError(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "Įvyko netikėta klaida. Bandykite dar kartą.";
        }
        String lower = raw.toLowerCase(Locale.ROOT);
        if (raw.startsWith("HTTP 401")) {
            return "Neteisingas vartotojo vardas arba slaptažodis, arba jūsų sesija pasibaigė.";
        }
        if (raw.startsWith("HTTP 403")) {
            return "Neturite teisių atlikti šio veiksmo.";
        }
        if (raw.startsWith("HTTP 404")) {
            return "Prašoma informacija nerasta.";
        }
        if (raw.startsWith("HTTP 409")) {
            if (lower.contains("username") || lower.contains("exists")) {
                return "Toks vartotojo vardas jau užimtas. Pasirinkite kitą.";
            }
            if (lower.contains("review")) {
                return "Atsiliepimą šiai rezervacijai jau palikote.";
            }
            if (lower.contains("slot") || lower.contains("busy") || lower.contains("capacity")) {
                return "Pasirinktas laikas jau užimtas. Pasirinkite kitą laiką.";
            }
            if (lower.contains("reservation history") || lower.contains("related records")) {
                return "Šio įrašo ištrinti negalima, nes jis susietas su rezervacijomis.";
            }
            if (lower.contains("confirmed first")) {
                return "Pirmiausia rezervacija turi būti patvirtinta.";
            }
            if (lower.contains("already started")) {
                return "Paslaugos vykdymas jau pradėtas.";
            }
            if (lower.contains("in progress")) {
                return "Šis veiksmas galimas tik vykdant paslaugą.";
            }
            if (lower.contains("completion")) {
                return "Atsiliepimą galima palikti tik užbaigus paslaugą.";
            }
            return "Veiksmas negali būti atliktas dėl duomenų konflikto.";
        }
        if (raw.startsWith("HTTP 400")) {
            if (lower.contains("adreso") || lower.contains("address")) {
                return "Nepavyko rasti nurodyto adreso. Patikrinkite gatvę ir miestą arba palikite gatvės lauką tuščią.";
            }
            if (lower.contains("price")) return "Neteisingas kainos intervalas.";
            if (lower.contains("duration")) return "Neteisinga paslaugos trukmė.";
            if (lower.contains("rating")) return "Įvertinimas turi būti nuo 1 iki 5.";
            if (lower.contains("popularity")) return "Užsakymų skaičius negali būti neigiamas.";
            if (lower.contains("email")) return "Įveskite teisingą el. pašto adresą.";
            if (lower.contains("password")) return "Slaptažodis turi būti bent 8 simbolių.";
            if (lower.contains("three months")) return "Pasirinkite datą artimiausių trijų mėnesių laikotarpiu.";
            if (lower.contains("future")) return "Pasirinkta data ir laikas turi būti ateityje.";
            if (lower.contains("date") || lower.contains("time")) return "Patikrinkite datos ir laiko formatą.";
            if (lower.contains("schedule") || lower.contains("capacity")) return "Patikrinkite darbo valandas ir vietų skaičių (1–100).";
            if (lower.contains("block")) return "Patikrinkite pertraukos ar atostogų laikotarpį.";
            if (lower.contains("care")) return "Patikrinkite priežiūros įrašą ir nueitą atstumą.";
            if (lower.contains("species") || lower.contains("size")) {
                return "Ši paslauga netinka pasirinktai gyvūno rūšiai ar dydžiui.";
            }
            if (lower.contains("status transition")) {
                return "Rezervacijos būsena jau pasikeitė. Atnaujinkite sąrašą.";
            }
            if (lower.contains("reason")) {
                return "Įrašykite priežastį (iki 500 simbolių).";
            }
            if (lower.contains("too long") || lower.contains("255") || lower.contains("characters")) {
                return "Įvestas tekstas per ilgas.";
            }
            if (lower.contains("comment") || lower.contains("message") || lower.contains("incident")) {
                return "Tekstas negali būti tuščias ar per ilgas.";
            }
            if (lower.contains("location") || lower.contains("coordinate") || lower.contains("distance")) {
                return "Patikrinkite koordinates, atstumą ar paieškos filtrus.";
            }
            return "Patikrinkite įvestus duomenis ir bandykite dar kartą.";
        }
        if (lower.contains("connect") || lower.contains("timeout") || lower.contains("failed to connect") || lower.contains("unable to resolve")) {
            return "Nepavyko prisijungti prie serverio. Patikrinkite interneto ryšį ir bandykite dar kartą.";
        }
        return raw;
    }

    static LinearLayout page(Activity activity, String title) {
        LinearLayout column = rootColumn(activity);
        if (title != null && !title.isEmpty()) {
            label(column, title, true);
        }
        return column;
    }

    static LinearLayout subpage(Activity activity, String title, Runnable onBack) {
        LinearLayout column = rootColumn(activity);
        LinearLayout topBar = new LinearLayout(activity);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        barParams.bottomMargin = dp(activity, 14);
        topBar.setLayoutParams(barParams);

        Button back = new Button(activity);
        back.setText("← Atgal");
        back.setAllCaps(false);
        back.setTextSize(14);
        back.setTypeface(null, Typeface.BOLD);
        back.setTextColor(BRAND_PRIMARY);
        back.setBackground(rippleRounded(activity, SURFACE_CARD, BORDER_SOFT, 1, 14, 0x221B5E43));
        back.setPadding(dp(activity, 16), dp(activity, 10), dp(activity, 16), dp(activity, 10));
        back.setMinHeight(dp(activity, 48));
        back.setMinimumHeight(dp(activity, 48));
        back.setMinWidth(0);
        back.setMinimumWidth(0);
        back.setStateListAnimator(null);
        back.setOnClickListener(v -> onBack.run());
        topBar.addView(back);

        TextView heading = new TextView(activity);
        heading.setText(title);
        heading.setTextSize(20);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setTextColor(TEXT_PRIMARY);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        titleParams.leftMargin = dp(activity, 14);
        heading.setLayoutParams(titleParams);
        topBar.addView(heading);

        column.addView(topBar);
        return column;
    }

    private static LinearLayout rootColumn(Activity activity) {
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setBackgroundColor(BG_CANVAS);

        LinearLayout column = new LinearLayout(activity);
        column.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(activity, 18);
        column.setPadding(pad, pad, pad, pad);
        column.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets bars = insets.getInsets(
                    android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.ime());
            v.setPadding(pad + bars.left, pad + bars.top, pad + bars.right, pad + bars.bottom + dp(activity, 14));
            return insets;
        });
        scroll.addView(column);
        activity.setContentView(scroll);
        column.requestApplyInsets();
        return column;
    }

    static LinearLayout heroCard(LinearLayout container, String badgeText, String title, String subtitle) {
        Context ctx = container.getContext();
        LinearLayout hero = new LinearLayout(ctx);
        hero.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF1B5E43, 0xFF287A59});
        bg.setCornerRadius(dp(ctx, 20));
        hero.setBackground(bg);
        hero.setElevation(dp(ctx, 4));
        hero.setPadding(dp(ctx, 20), dp(ctx, 20), dp(ctx, 20), dp(ctx, 20));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(ctx, 16);
        hero.setLayoutParams(params);

        if (badgeText != null && !badgeText.isEmpty()) {
            TextView pill = new TextView(ctx);
            pill.setText(badgeText);
            pill.setTextSize(12);
            pill.setTypeface(null, Typeface.BOLD);
            pill.setTextColor(Color.WHITE);
            pill.setBackground(roundedRect(ctx, 0x33FFFFFF, 0, 0, 20));
            pill.setPadding(dp(ctx, 12), dp(ctx, 4), dp(ctx, 12), dp(ctx, 4));
            LinearLayout.LayoutParams pillParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            pillParams.bottomMargin = dp(ctx, 10);
            pill.setLayoutParams(pillParams);
            hero.addView(pill);
        }

        TextView heading = new TextView(ctx);
        heading.setText(title);
        heading.setTextSize(23);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setTextColor(Color.WHITE);
        hero.addView(heading);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView sub = new TextView(ctx);
            sub.setText(subtitle);
            sub.setTextSize(14);
            sub.setTextColor(0xFFE3F2EB);
            sub.setLineSpacing(dp(ctx, 2), 1f);
            LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            subParams.topMargin = dp(ctx, 6);
            sub.setLayoutParams(subParams);
            hero.addView(sub);
        }

        container.addView(hero);
        return hero;
    }

    /** Messenger-style circular mini avatar view with emoji/initials fallback and smooth photo swap. */
    static final class AvatarSlot {
        final FrameLayout container;
        private final ImageView image;
        private final TextView fallback;
        private final int sizePx;

        AvatarSlot(Context ctx, int sizeDp, String fallbackText, int bgColor, int textColor, int ringColor) {
            this.sizePx = dp(ctx, sizeDp);
            container = new FrameLayout(ctx);
            GradientDrawable ring = new GradientDrawable();
            ring.setShape(GradientDrawable.OVAL);
            ring.setColor(bgColor);
            if (ringColor != 0) ring.setStroke(dp(ctx, 2), ringColor);
            container.setBackground(ring);
            container.setClipToPadding(false);

            fallback = new TextView(ctx);
            fallback.setText(fallbackText);
            fallback.setTextSize(sizeDp >= 52 ? 19 : 17);
            fallback.setTypeface(null, Typeface.BOLD);
            fallback.setTextColor(textColor);
            fallback.setGravity(Gravity.CENTER);
            container.addView(fallback, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

            image = new ImageView(ctx);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setVisibility(View.GONE);
            int inset = ringColor != 0 ? dp(ctx, 2) : 0;
            FrameLayout.LayoutParams imgParams = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
            imgParams.setMargins(inset, inset, inset, inset);
            container.addView(image, imgParams);
        }

        void setPhoto(Bitmap bitmap) {
            if (bitmap == null) return;
            image.setImageBitmap(circularBitmap(bitmap, Math.max(sizePx, 128)));
            image.setVisibility(View.VISIBLE);
            fallback.setVisibility(View.GONE);
        }

        void setClick(String contentDescription, View.OnClickListener click) {
            if (contentDescription != null) container.setContentDescription(contentDescription);
            container.setClickable(click != null);
            container.setFocusable(click != null);
            container.setOnClickListener(click);
        }
    }

    /** Center-crops a bitmap into a sharp circular avatar (Messenger style). */
    static Bitmap circularBitmap(Bitmap source, int diameterPx) {
        int size = Math.max(1, diameterPx);
        Bitmap output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        BitmapShader shader = new BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        float scale = Math.max((float) size / source.getWidth(), (float) size / source.getHeight());
        float dx = (size - source.getWidth() * scale) * 0.5f;
        float dy = (size - source.getHeight() * scale) * 0.5f;
        Matrix matrix = new Matrix();
        matrix.setScale(scale, scale);
        matrix.postTranslate(dx, dy);
        shader.setLocalMatrix(matrix);
        paint.setShader(shader);
        float radius = size * 0.5f;
        canvas.drawCircle(radius, radius, radius, paint);
        return output;
    }

    /** Botanical Emerald hero banner with a Messenger-style circular mini avatar beside the user's name. */
    static AvatarSlot heroCardWithAvatar(LinearLayout container, String badgeText, String title,
                                         String subtitle, String fallbackText, View.OnClickListener avatarClick) {
        Context ctx = container.getContext();
        LinearLayout hero = new LinearLayout(ctx);
        hero.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF1B5E43, 0xFF287A59});
        bg.setCornerRadius(dp(ctx, 20));
        hero.setBackground(bg);
        hero.setElevation(dp(ctx, 4));
        hero.setPadding(dp(ctx, 20), dp(ctx, 18), dp(ctx, 20), dp(ctx, 18));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(ctx, 16);
        hero.setLayoutParams(params);

        if (badgeText != null && !badgeText.isEmpty()) {
            TextView pill = new TextView(ctx);
            pill.setText(badgeText);
            pill.setTextSize(12);
            pill.setTypeface(null, Typeface.BOLD);
            pill.setTextColor(Color.WHITE);
            pill.setBackground(roundedRect(ctx, 0x33FFFFFF, 0, 0, 20));
            pill.setPadding(dp(ctx, 12), dp(ctx, 4), dp(ctx, 12), dp(ctx, 4));
            LinearLayout.LayoutParams pillParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            pillParams.bottomMargin = dp(ctx, 12);
            pill.setLayoutParams(pillParams);
            hero.addView(pill);
        }

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        AvatarSlot avatar = new AvatarSlot(ctx, 56, fallbackText, 0x33FFFFFF, Color.WHITE, 0xCCFFFFFF);
        LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(dp(ctx, 56), dp(ctx, 56));
        avatarParams.rightMargin = dp(ctx, 14);
        avatar.container.setLayoutParams(avatarParams);
        if (avatarClick != null) avatar.setClick("Augintinio nuotrauka", avatarClick);
        row.addView(avatar.container);

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView heading = new TextView(ctx);
        heading.setText(title);
        heading.setTextSize(21);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setTextColor(Color.WHITE);
        textCol.addView(heading);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView sub = new TextView(ctx);
            sub.setText(subtitle);
            sub.setTextSize(13);
            sub.setTextColor(0xFFE3F2EB);
            sub.setLineSpacing(dp(ctx, 2), 1f);
            LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            subParams.topMargin = dp(ctx, 4);
            sub.setLayoutParams(subParams);
            textCol.addView(sub);
        }
        row.addView(textCol);
        hero.addView(row);
        container.addView(hero);
        return avatar;
    }

    /** Clickable pet list card with a Messenger-style circular mini avatar on the left. */
    static AvatarSlot petMenuCard(LinearLayout container, String fallbackIcon, String title, String subtitle,
                                  View.OnClickListener click) {
        Context ctx = container.getContext();
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setClickable(true);
        card.setFocusable(true);
        card.setContentDescription(title + (subtitle != null && !subtitle.isEmpty() ? ". " + subtitle : ""));
        card.setBackground(rippleRounded(ctx, SURFACE_CARD, BORDER_SOFT, 1, 16, 0x221B5E43));
        card.setElevation(dp(ctx, 2));
        card.setMinimumHeight(dp(ctx, 68));
        card.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(ctx, 3);
        params.bottomMargin = dp(ctx, 8);
        card.setLayoutParams(params);
        card.setOnClickListener(click);

        AvatarSlot avatar = new AvatarSlot(ctx, 50, fallbackIcon, SURFACE_MINT, BRAND_PRIMARY, 0xFFB8DCCB);
        LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(dp(ctx, 50), dp(ctx, 50));
        avatarParams.rightMargin = dp(ctx, 14);
        avatar.container.setLayoutParams(avatarParams);
        card.addView(avatar.container);

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView titleView = new TextView(ctx);
        titleView.setText(title);
        titleView.setTextSize(16);
        titleView.setTypeface(null, Typeface.BOLD);
        titleView.setTextColor(TEXT_PRIMARY);
        textCol.addView(titleView);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView subView = new TextView(ctx);
            subView.setText(subtitle);
            subView.setTextSize(13);
            subView.setTextColor(TEXT_SECONDARY);
            subView.setLineSpacing(dp(ctx, 2), 1f);
            subView.setPadding(0, dp(ctx, 3), 0, 0);
            textCol.addView(subView);
        }
        card.addView(textCol);

        TextView chevron = new TextView(ctx);
        chevron.setText("›");
        chevron.setTextSize(24);
        chevron.setTypeface(null, Typeface.BOLD);
        chevron.setTextColor(BRAND_ACCENT);
        chevron.setPadding(dp(ctx, 10), 0, dp(ctx, 2), 0);
        card.addView(chevron);

        container.addView(card);
        return avatar;
    }

    /** Key-value row inside an info card with a circular pet mini avatar right next to the pet name. */
    static AvatarSlot petInfoRow(LinearLayout card, String labelText, String petName,
                                 String fallbackIcon, boolean showDivider, View.OnClickListener photoClick) {
        Context ctx = card.getContext();
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(ctx, 6), 0, dp(ctx, 6));

        AvatarSlot avatar = new AvatarSlot(ctx, 42, fallbackIcon, SURFACE_MINT, BRAND_PRIMARY, 0xFFB8DCCB);
        LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(dp(ctx, 42), dp(ctx, 42));
        avatarParams.rightMargin = dp(ctx, 12);
        avatar.container.setLayoutParams(avatarParams);
        if (photoClick != null) avatar.setClick("Peržiūrėti augintinio nuotrauką", photoClick);
        row.addView(avatar.container);

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView caption = new TextView(ctx);
        caption.setText(labelText);
        caption.setTextSize(12);
        caption.setTypeface(null, Typeface.BOLD);
        caption.setTextColor(TEXT_SECONDARY);
        textCol.addView(caption);

        TextView val = new TextView(ctx);
        val.setText(petName == null || petName.trim().isEmpty() ? "–" : petName);
        val.setTextSize(15);
        val.setTypeface(null, Typeface.BOLD);
        val.setTextColor(TEXT_PRIMARY);
        val.setPadding(0, dp(ctx, 2), 0, 0);
        textCol.addView(val);

        row.addView(textCol);
        card.addView(row);

        if (showDivider) {
            View divider = new View(ctx);
            divider.setBackgroundColor(DIVIDER_LIGHT);
            LinearLayout.LayoutParams divParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 1));
            divParams.topMargin = dp(ctx, 4);
            divParams.bottomMargin = dp(ctx, 2);
            divider.setLayoutParams(divParams);
            card.addView(divider);
        }
        return avatar;
    }

    static LinearLayout card(LinearLayout container) {
        return tintedCard(container, SURFACE_CARD, BORDER_SOFT);
    }

    static LinearLayout tintedCard(LinearLayout container, int fillColor, int borderColor) {
        Context ctx = container.getContext();
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundedRect(ctx, fillColor, borderColor, 1, 16));
        card.setElevation(dp(ctx, 2));
        card.setPadding(dp(ctx, 16), dp(ctx, 14), dp(ctx, 16), dp(ctx, 14));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(ctx, 12);
        card.setLayoutParams(params);
        container.addView(card);
        return card;
    }

    /** Adds a scannable label + value pair inside a card (reduces cognitive load vs dense text blocks). */
    static void infoRow(LinearLayout card, String labelText, String valueText, boolean showDivider) {
        Context ctx = card.getContext();
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, dp(ctx, 6), 0, dp(ctx, 6));

        TextView caption = new TextView(ctx);
        caption.setText(labelText);
        caption.setTextSize(12);
        caption.setTypeface(null, Typeface.BOLD);
        caption.setTextColor(TEXT_SECONDARY);
        row.addView(caption);

        TextView val = new TextView(ctx);
        val.setText(valueText == null || valueText.trim().isEmpty() ? "–" : valueText);
        val.setTextSize(15);
        val.setTextColor(TEXT_PRIMARY);
        val.setLineSpacing(dp(ctx, 2), 1f);
        val.setPadding(0, dp(ctx, 2), 0, 0);
        row.addView(val);

        card.addView(row);

        if (showDivider) {
            View divider = new View(ctx);
            divider.setBackgroundColor(DIVIDER_LIGHT);
            LinearLayout.LayoutParams divParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 1));
            divParams.topMargin = dp(ctx, 4);
            divParams.bottomMargin = dp(ctx, 2);
            divider.setLayoutParams(divParams);
            card.addView(divider);
        }
    }

    /** Shows an animated loading indicator inside a subtle card (immediate visual feedback). */
    static LinearLayout loading(LinearLayout container, String message) {
        Context ctx = container.getContext();
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackground(roundedRect(ctx, SURFACE_CARD, BORDER_SOFT, 1, 16));
        row.setPadding(dp(ctx, 16), dp(ctx, 14), dp(ctx, 16), dp(ctx, 14));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(ctx, 12);
        row.setLayoutParams(params);

        ProgressBar spinner = new ProgressBar(ctx, null, android.R.attr.progressBarStyleSmall);
        spinner.setIndeterminate(true);
        spinner.setIndeterminateTintList(ColorStateList.valueOf(BRAND_PRIMARY));
        row.addView(spinner);

        TextView text = new TextView(ctx);
        text.setText(message);
        text.setTextSize(14);
        text.setTextColor(TEXT_SECONDARY);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        textParams.leftMargin = dp(ctx, 12);
        text.setLayoutParams(textParams);
        row.addView(text);

        container.addView(row);
        return row;
    }

    /**
     * Rich clickable card with leading icon tile, bold title, optional subtitle, and trailing › chevron.
     * Combines icon + text (cognitive diversity) with unmistakable tap affordance.
     */
    static LinearLayout menuCard(LinearLayout container, String icon, String title, String subtitle,
                                 View.OnClickListener click) {
        return tintedMenuCard(container, icon, title, subtitle, SURFACE_CARD, BORDER_SOFT, SURFACE_MINT, click);
    }

    static LinearLayout tintedMenuCard(LinearLayout container, String icon, String title, String subtitle,
                                       int fillColor, int borderColor, int iconBgColor, View.OnClickListener click) {
        Context ctx = container.getContext();
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setClickable(true);
        card.setFocusable(true);
        card.setContentDescription(title + (subtitle != null && !subtitle.isEmpty() ? ". " + subtitle : ""));
        card.setBackground(rippleRounded(ctx, fillColor, borderColor, 1, 16, 0x221B5E43));
        card.setElevation(dp(ctx, 2));
        card.setMinimumHeight(dp(ctx, 64));
        card.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(ctx, 3);
        params.bottomMargin = dp(ctx, 8);
        card.setLayoutParams(params);
        card.setOnClickListener(click);

        if (icon != null && !icon.isEmpty()) {
            TextView iconTile = new TextView(ctx);
            iconTile.setText(icon);
            iconTile.setTextSize(19);
            iconTile.setGravity(Gravity.CENTER);
            iconTile.setBackground(roundedRect(ctx, iconBgColor, 0, 0, 12));
            LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(ctx, 44), dp(ctx, 44));
            iconParams.rightMargin = dp(ctx, 14);
            iconTile.setLayoutParams(iconParams);
            card.addView(iconTile);
        }

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams colParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        textCol.setLayoutParams(colParams);

        TextView titleView = new TextView(ctx);
        titleView.setText(title);
        titleView.setTextSize(16);
        titleView.setTypeface(null, Typeface.BOLD);
        titleView.setTextColor(TEXT_PRIMARY);
        textCol.addView(titleView);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView subView = new TextView(ctx);
            subView.setText(subtitle);
            subView.setTextSize(13);
            subView.setTextColor(TEXT_SECONDARY);
            subView.setLineSpacing(dp(ctx, 2), 1f);
            subView.setPadding(0, dp(ctx, 3), 0, 0);
            textCol.addView(subView);
        }
        card.addView(textCol);

        TextView chevron = new TextView(ctx);
        chevron.setText("›");
        chevron.setTextSize(24);
        chevron.setTypeface(null, Typeface.BOLD);
        chevron.setTextColor(BRAND_ACCENT);
        chevron.setPadding(dp(ctx, 10), 0, dp(ctx, 2), 0);
        card.addView(chevron);

        container.addView(card);
        return card;
    }

    static TextView sectionTitle(LinearLayout container, String text) {
        Context ctx = container.getContext();
        TextView view = new TextView(ctx);
        view.setText(text);
        view.setTextSize(12);
        view.setTypeface(null, Typeface.BOLD);
        view.setTextColor(BRAND_PRIMARY);
        view.setLetterSpacing(0.07f);
        view.setPadding(dp(ctx, 2), dp(ctx, 10), dp(ctx, 2), dp(ctx, 6));
        container.addView(view);
        return view;
    }

    static TextView badge(LinearLayout container, String text, int bgColor, int textColor) {
        Context ctx = container.getContext();
        TextView pill = new TextView(ctx);
        pill.setText(text);
        pill.setTextSize(13);
        pill.setTypeface(null, Typeface.BOLD);
        pill.setTextColor(textColor);
        pill.setBackground(roundedRect(ctx, bgColor, 0, 0, 20));
        pill.setPadding(dp(ctx, 12), dp(ctx, 5), dp(ctx, 12), dp(ctx, 5));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(ctx, 8);
        pill.setLayoutParams(params);
        container.addView(pill);
        return pill;
    }

    /** Color-blind-safe status badge pairing a distinct symbol with plain Lithuanian status text (no blue text, no raw enum codes). */
    static TextView statusBadge(LinearLayout container, String status) {
        if ("CONFIRMED".equals(status)) return badge(container, "✓ Patvirtinta", SURFACE_MINT, BRAND_PRIMARY);
        if ("IN_PROGRESS".equals(status)) return badge(container, "▶ Vykdoma dabar", SURFACE_TEAL, TEXT_TEAL);
        if ("COMPLETED".equals(status)) return badge(container, "★ Užbaigta", SURFACE_MINT, BRAND_ACCENT);
        if ("CANCELLED".equals(status)) return badge(container, "✕ Atšaukta", SURFACE_DANGER, TEXT_DANGER);
        if ("REJECTED".equals(status)) return badge(container, "✕ Atmesta", SURFACE_DANGER, TEXT_DANGER);
        return badge(container, "◷ Laukiama patvirtinimo", SURFACE_AMBER, TEXT_AMBER);
    }

    static TextView label(LinearLayout container, String value, boolean heading) {
        Context ctx = container.getContext();
        TextView text = new TextView(ctx);
        text.setText(value);
        text.setTextSize(heading ? 19 : 14);
        text.setTextColor(heading ? TEXT_PRIMARY : TEXT_SECONDARY);
        if (heading) text.setTypeface(null, Typeface.BOLD);
        text.setLineSpacing(dp(ctx, 3), 1f);
        text.setPadding(0, dp(ctx, heading ? 6 : 3), 0, dp(ctx, heading ? 8 : 4));
        container.addView(text);
        return text;
    }

    static EditText field(LinearLayout container, String hint, String value) {
        Context ctx = container.getContext();
        TextView caption = new TextView(ctx);
        caption.setText(hint);
        caption.setTextSize(13);
        caption.setTypeface(null, Typeface.BOLD);
        caption.setTextColor(TEXT_PRIMARY);
        caption.setPadding(dp(ctx, 2), dp(ctx, 6), 0, dp(ctx, 4));
        container.addView(caption);

        EditText edit = new EditText(ctx);
        edit.setHint(hint);
        edit.setContentDescription(hint);
        edit.setSingleLine(true);
        edit.setTextSize(15);
        edit.setTextColor(TEXT_PRIMARY);
        edit.setHintTextColor(TEXT_HINT);
        edit.setBackground(roundedRect(ctx, SURFACE_CARD, BORDER_INPUT, 1, 12));
        edit.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));
        edit.setMinHeight(dp(ctx, 48));
        edit.setId(View.generateViewId());
        caption.setLabelFor(edit.getId());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(ctx, 8);
        edit.setLayoutParams(params);
        if (value != null) edit.setText(value);
        container.addView(edit);
        return edit;
    }

    static EditText paragraph(LinearLayout container, String hint, String value) {
        EditText edit = field(container, hint, value);
        edit.setSingleLine(false);
        edit.setMinLines(3);
        edit.setGravity(Gravity.TOP | Gravity.START);
        edit.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        return edit;
    }

    static Button button(LinearLayout container, String title, View.OnClickListener click) {
        Context ctx = container.getContext();
        Button button = new Button(ctx);
        button.setText(title);
        button.setAllCaps(false);
        button.setTextSize(15);
        button.setTypeface(null, Typeface.BOLD);
        button.setTextColor(Color.WHITE);
        button.setBackground(rippleRounded(ctx, BRAND_PRIMARY, 0, 0, 14, 0x33FFFFFF));
        button.setPadding(dp(ctx, 18), dp(ctx, 12), dp(ctx, 18), dp(ctx, 12));
        button.setMinHeight(dp(ctx, 50));
        button.setMinimumHeight(dp(ctx, 50));
        button.setStateListAnimator(null);
        button.setElevation(dp(ctx, 2));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(ctx, 4);
        params.bottomMargin = dp(ctx, 8);
        button.setLayoutParams(params);
        button.setOnClickListener(click);
        container.addView(button);
        return button;
    }

    static Button secondaryButton(LinearLayout container, String title, View.OnClickListener click) {
        Context ctx = container.getContext();
        Button button = new Button(ctx);
        button.setText(title);
        button.setAllCaps(false);
        button.setTextSize(14);
        button.setTypeface(null, Typeface.BOLD);
        button.setTextColor(BRAND_PRIMARY);
        button.setBackground(rippleRounded(ctx, SURFACE_CARD, BRAND_PRIMARY, 1, 14, 0x221B5E43));
        button.setPadding(dp(ctx, 16), dp(ctx, 12), dp(ctx, 16), dp(ctx, 12));
        button.setMinHeight(dp(ctx, 48));
        button.setMinimumHeight(dp(ctx, 48));
        button.setStateListAnimator(null);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(ctx, 4);
        params.bottomMargin = dp(ctx, 8);
        button.setLayoutParams(params);
        button.setOnClickListener(click);
        container.addView(button);
        return button;
    }

    static Button dangerButton(LinearLayout container, String title, View.OnClickListener click) {
        Context ctx = container.getContext();
        Button button = new Button(ctx);
        button.setText(title);
        button.setAllCaps(false);
        button.setTextSize(14);
        button.setTypeface(null, Typeface.BOLD);
        button.setTextColor(TEXT_DANGER);
        button.setBackground(rippleRounded(ctx, SURFACE_DANGER, BORDER_DANGER, 1, 14, 0x22B42318));
        button.setPadding(dp(ctx, 16), dp(ctx, 12), dp(ctx, 16), dp(ctx, 12));
        button.setMinHeight(dp(ctx, 48));
        button.setMinimumHeight(dp(ctx, 48));
        button.setStateListAnimator(null);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(ctx, 4);
        params.bottomMargin = dp(ctx, 8);
        button.setLayoutParams(params);
        button.setOnClickListener(click);
        container.addView(button);
        return button;
    }

    static Button cardButton(LinearLayout container, String title, View.OnClickListener click) {
        return tintedCardButton(container, title, SURFACE_CARD, BORDER_SOFT, TEXT_PRIMARY, 0, click);
    }

    static Button tintedCardButton(LinearLayout container, String title, int fillColor, int borderColor,
                                   int textColor, int leftIndentDp, View.OnClickListener click) {
        Context ctx = container.getContext();
        Button button = new Button(ctx);
        button.setText(title);
        button.setAllCaps(false);
        button.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        button.setTextSize(15);
        button.setTypeface(null, Typeface.NORMAL);
        button.setTextColor(textColor);
        button.setLineSpacing(dp(ctx, 3), 1f);
        button.setBackground(rippleRounded(ctx, fillColor, borderColor, 1, 15, 0x221B5E43));
        button.setPadding(dp(ctx, 16), dp(ctx, 14), dp(ctx, 16), dp(ctx, 14));
        button.setMinHeight(dp(ctx, 54));
        button.setMinimumHeight(dp(ctx, 54));
        button.setStateListAnimator(null);
        button.setElevation(dp(ctx, 2));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.leftMargin = dp(ctx, leftIndentDp);
        params.topMargin = dp(ctx, 4);
        params.bottomMargin = dp(ctx, 8);
        button.setLayoutParams(params);
        button.setOnClickListener(click);
        container.addView(button);
        return button;
    }

    static Drawable roundedRect(Context ctx, int fillColor, int strokeColor, int strokeDp, int radiusDp) {
        GradientDrawable shape = new GradientDrawable();
        shape.setShape(GradientDrawable.RECTANGLE);
        shape.setColor(fillColor);
        shape.setCornerRadius(dp(ctx, radiusDp));
        if (strokeDp > 0) shape.setStroke(dp(ctx, strokeDp), strokeColor);
        return shape;
    }

    static Drawable rippleRounded(Context ctx, int fillColor, int strokeColor, int strokeDp,
                                  int radiusDp, int rippleColor) {
        Drawable content = roundedRect(ctx, fillColor, strokeColor, strokeDp, radiusDp);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, null);
    }

    static void error(Context context, Exception error) {
        String raw = error != null && error.getMessage() != null ? error.getMessage() : "";
        lastError = raw;
        if (context instanceof Activity && (((Activity) context).isFinishing() || ((Activity) context).isDestroyed())) return;
        new AlertDialog.Builder(context)
                .setTitle("Nepavyko atlikti veiksmo")
                .setMessage(friendlyError(raw))
                .setPositiveButton("Gerai", null)
                .show();
    }

    private static final String NOTICE_BANNER_TAG = "petcare_notice_banner";
    private static final WeakHashMap<View, Runnable> PENDING_NOTICE_DISMISS = new WeakHashMap<>();

    /** Shows a multi-line floating bottom notice that never gets truncated to 2 lines like Android 11+ system Toasts. */
    static void notice(Context context, String message) {
        String text = message != null ? message.trim() : "";
        lastNotice = text;
        if (text.isEmpty() || context == null) return;
        if (!(context instanceof Activity)) {
            Toast.makeText(context, text, Toast.LENGTH_LONG).show();
            return;
        }
        Activity activity = (Activity) context;
        if (activity.isFinishing() || activity.isDestroyed()) {
            Toast.makeText(context.getApplicationContext(), text, Toast.LENGTH_LONG).show();
            return;
        }
        activity.runOnUiThread(() -> {
            if (activity.isFinishing() || activity.isDestroyed()) {
                Toast.makeText(activity.getApplicationContext(), text, Toast.LENGTH_LONG).show();
                return;
            }
            FrameLayout hostRoot = findTopWindowFrame(activity);
            if (hostRoot == null) {
                Toast.makeText(activity, text, Toast.LENGTH_LONG).show();
                return;
            }
            View existing = hostRoot.findViewWithTag(NOTICE_BANNER_TAG);
            if (existing != null) {
                Runnable prev = PENDING_NOTICE_DISMISS.remove(existing);
                if (prev != null) existing.removeCallbacks(prev);
                hostRoot.removeView(existing);
            }
            boolean isActivityWindow = hostRoot == activity.getWindow().getDecorView();
            TextView banner = new TextView(activity);
            banner.setTag(NOTICE_BANNER_TAG);
            banner.setText(text);
            banner.setTextColor(Color.WHITE);
            banner.setTextSize(14);
            banner.setLineSpacing(dp(activity, 3), 1f);
            banner.setMaxLines(8);
            banner.setEllipsize(null);
            banner.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            banner.setClickable(false);
            banner.setFocusable(false);
            banner.setBackground(roundedRect(activity, 0xF212261E, 0xFF2E7D5B, 1, 14));
            banner.setPadding(dp(activity, 16), dp(activity, 12), dp(activity, 16), dp(activity, 12));
            banner.setElevation(dp(activity, 18));

            int bottomMargin;
            if (isActivityWindow) {
                int insetBottom = 0;
                WindowInsets insets = hostRoot.getRootWindowInsets();
                if (insets != null) {
                    Insets sys = insets.getInsets(WindowInsets.Type.ime() | WindowInsets.Type.navigationBars());
                    insetBottom = sys.bottom;
                }
                bottomMargin = Math.max(insetBottom + dp(activity, 16), dp(activity, 28));
            } else {
                // Inside an AlertDialog window: float cleanly above sticky footer buttons without covering them.
                bottomMargin = dp(activity, 68);
            }
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            params.leftMargin = dp(activity, 16);
            params.rightMargin = dp(activity, 16);
            params.bottomMargin = bottomMargin;
            banner.setLayoutParams(params);
            banner.setAlpha(0f);
            hostRoot.addView(banner);
            banner.animate().alpha(1f).setDuration(150).start();

            long durationMs = text.length() > 75 ? 4800L : 3600L;
            Runnable dismiss = () -> {
                PENDING_NOTICE_DISMISS.remove(banner);
                banner.animate()
                        .alpha(0f)
                        .setDuration(200)
                        .withEndAction(() -> {
                            if (banner.getParent() instanceof ViewGroup) {
                                ((ViewGroup) banner.getParent()).removeView(banner);
                            }
                        })
                        .start();
            };
            PENDING_NOTICE_DISMISS.put(banner, dismiss);
            banner.postDelayed(dismiss, durationMs);
        });
    }

    /** Used only when an Activity is closing immediately after showing a short confirmation message. */
    static void toast(Context context, String message) {
        String text = message != null ? message.trim() : "";
        lastNotice = text;
        if (!text.isEmpty() && context != null) {
            Toast.makeText(context.getApplicationContext(), text, Toast.LENGTH_LONG).show();
        }
    }

    private static FrameLayout findTopWindowFrame(Activity activity) {
        try {
            List<View> windows = WindowInspector.getGlobalWindowViews();
            for (int i = windows.size() - 1; i >= 0; i--) {
                View view = windows.get(i);
                if (view instanceof FrameLayout
                        && view.isAttachedToWindow()
                        && view.getWindowVisibility() == View.VISIBLE
                        && view.getWidth() > 0
                        && view.getHeight() > 0) {
                    return (FrameLayout) view;
                }
            }
        } catch (Throwable ignored) {
            // Fall back to the Activity's own decor view.
        }
        View decor = activity.getWindow() != null ? activity.getWindow().getDecorView() : null;
        return decor instanceof FrameLayout ? (FrameLayout) decor : null;
    }

    static void confirm(Context context, String message, Runnable yes) {
        if (context instanceof Activity && (((Activity) context).isFinishing() || ((Activity) context).isDestroyed())) return;
        new AlertDialog.Builder(context)
                .setTitle("Patvirtinimas")
                .setMessage(message)
                .setPositiveButton("Taip", (d, w) -> yes.run())
                .setNegativeButton("Atšaukti", null)
                .show();
    }
}
