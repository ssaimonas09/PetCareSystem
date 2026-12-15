package lt.petcare.android;

import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.method.DigitsKeyListener;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import static lt.petcare.android.PetCareLabels.*;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.Normalizer;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Handles service search, Booking/Treatwell/Rover-style compact top search + 2-row quick filter grid,
 * Sort & full Filters modals, active removable chips, service details, and slot-based booking.
 */
final class ServiceSearchScreen {
    private static final String[] SORT_NAMES = {
            "Kaina: nuo mažiausios",
            "Atstumas: nuo artimiausios",
            "Įvertinimas: nuo geriausio",
            "Užsakymai: nuo daugiausiai",
            "Trukmė: nuo trumpiausios",
            "Pavadinimas (A–Ž)"
    };
    private static final String[] SORT_SHORT_LABELS = {
            "Kaina ↑",
            "Atstumas ↑",
            "Įvertinimas ↓",
            "Užsakymai ↓",
            "Trukmė ↑",
            "Pavadinimas"
    };
    private static final String[] SORT_SUMMARY_LABELS = {
            "kaina nuo mažiausios",
            "atstumas nuo artimiausios",
            "įvertinimas nuo geriausio",
            "užsakymai nuo daugiausiai",
            "trukmė nuo trumpiausios",
            "pavadinimas (A–Ž)"
    };
    private static final String[] SORT_CODES = {
            "price", "distance", "rating", "popularity", "duration", "name"
    };
    private static final int SORT_DISTANCE_INDEX = 1;

    private static final String[] FILTER_CITY_NAMES = {
            "Visi miestai",
            "Vilnius",
            "Kaunas",
            "Klaipėda",
            "Šiauliai",
            "Panevėžys",
            "Alytus",
            "Marijampolė",
            "Palanga",
            "Druskininkai"
    };
    private static final String[] DISTANCE_CITY_NAMES = {
            "Nenurodyta",
            "Vilnius",
            "Kaunas",
            "Klaipėda",
            "Šiauliai",
            "Panevėžys",
            "Alytus",
            "Marijampolė",
            "Palanga",
            "Druskininkai",
            "Tikslios koordinatės (GPS)"
    };
    private static final double[][] DISTANCE_CITY_COORDS = {
            null,
            {54.6872, 25.2797},
            {54.8985, 23.9036},
            {55.7033, 21.1443},
            {55.9349, 23.3137},
            {55.7348, 24.3575},
            {54.3963, 24.0459},
            {54.5599, 23.3541},
            {55.9175, 21.0686},
            {54.0157, 23.9870},
            null
    };
    private static final int CUSTOM_COORDS_INDEX = DISTANCE_CITY_NAMES.length - 1;

    private static final String[] SPECIES_FILTER_NAMES = {
            "Visos", "Šuo", "Katė", "Graužikas", "Paukštis", "Roplys", "Triušis", "Kita"
    };
    private static final String[] SIZE_FILTER_NAMES = {
            "Visi", "Mažas", "Vidutinis", "Didelis"
    };
    private static final String[] RATING_PRESET_LABELS = {"Bet koks", "★ 3+", "★ 4+", "★ 4.5+"};
    private static final String[] RATING_PRESET_VALUES = {"", "3", "4", "4.5"};
    private static final String[] QUICK_TIMES = {"09:00", "11:00", "14:00", "16:00"};

    private static final class SearchState {
        String queryText = "";
        int sortIndex = 0;
        int cityIndex = 0;
        int serviceTypeIndex = 0;
        int speciesIndex = 0;
        int sizeIndex = 0;
        int locationTypeIndex = 0;
        String minPrice = "";
        String maxPrice = "";
        String minDuration = "";
        String maxDuration = "";
        String minRating = "";
        String minPopularity = "";
        boolean onlyActive = true;
        boolean onlyAvailable = false;
        String availableDate = "";
        String availableTime = "";
        int originCityIndex = 0;
        String originStreet = "";
        double[] pickedOriginCoords = null;
        String originLat = "";
        String originLon = "";
        String radiusKm = "";

        boolean hasOriginLocation() {
            if (originCityIndex > 0 && originCityIndex < CUSTOM_COORDS_INDEX) return true;
            return originCityIndex == CUSTOM_COORDS_INDEX
                    && !originLat.isEmpty() && !originLon.isEmpty();
        }

        void clearOrigin() {
            originCityIndex = 0;
            originStreet = "";
            pickedOriginCoords = null;
            originLat = "";
            originLon = "";
            radiusKm = "";
            if (sortIndex == SORT_DISTANCE_INDEX) sortIndex = 0;
        }

        void clearAll() {
            queryText = "";
            sortIndex = 0;
            cityIndex = 0;
            serviceTypeIndex = 0;
            speciesIndex = 0;
            sizeIndex = 0;
            locationTypeIndex = 0;
            minPrice = "";
            maxPrice = "";
            minDuration = "";
            maxDuration = "";
            minRating = "";
            minPopularity = "";
            onlyActive = true;
            onlyAvailable = false;
            availableDate = "";
            availableTime = "";
            clearOrigin();
        }

        int activeFilterCount() {
            int count = 0;
            if (cityIndex > 0) count++;
            if (serviceTypeIndex > 0) count++;
            if (speciesIndex > 0) count++;
            if (sizeIndex > 0) count++;
            if (locationTypeIndex > 0) count++;
            if (!minPrice.isEmpty() || !maxPrice.isEmpty()) count++;
            if (!minDuration.isEmpty() || !maxDuration.isEmpty()) count++;
            if (!minRating.isEmpty()) count++;
            if (!minPopularity.isEmpty()) count++;
            if (!onlyActive) count++;
            if (onlyAvailable && !availableDate.isEmpty() && !availableTime.isEmpty()) count++;
            if (hasOriginLocation()) count++;
            return count;
        }

        String originShortLabel() {
            if (!hasOriginLocation()) return "";
            String base;
            if (originCityIndex == CUSTOM_COORDS_INDEX) {
                base = "GPS";
            } else {
                String city = DISTANCE_CITY_NAMES[originCityIndex];
                base = originStreet.isEmpty() ? city : originStreet;
            }
            if (!radiusKm.isEmpty()) return "≤" + radiusKm + " km";
            return base;
        }

        String originFullLabel() {
            if (!hasOriginLocation()) return "";
            String base;
            if (originCityIndex == CUSTOM_COORDS_INDEX) {
                base = "GPS (" + originLat + ", " + originLon + ")";
            } else {
                String city = DISTANCE_CITY_NAMES[originCityIndex];
                base = originStreet.isEmpty() ? city : (city + ", " + originStreet);
            }
            if (!radiusKm.isEmpty()) base += " • iki " + radiusKm + " km";
            return base;
        }
    }

    private static final class SearchContext {
        final boolean showDistance;
        final String cityOnly;
        final String sortLabel;
        final String queryText;
        final boolean filterServiceType;
        final boolean filterSpecies;
        final boolean filterSize;
        final boolean filterLocation;
        final String checkedAvailability;

        SearchContext(boolean showDistance, String cityOnly, String sortLabel, String queryText,
                      boolean filterServiceType, boolean filterSpecies, boolean filterSize,
                      boolean filterLocation, String checkedAvailability) {
            this.showDistance = showDistance;
            this.cityOnly = cityOnly;
            this.sortLabel = sortLabel;
            this.queryText = queryText == null ? "" : queryText;
            this.filterServiceType = filterServiceType;
            this.filterSpecies = filterSpecies;
            this.filterSize = filterSize;
            this.filterLocation = filterLocation;
            this.checkedAvailability = checkedAvailability == null ? "" : checkedAvailability;
        }
    }

    private final WorkspaceActivity host;
    private final SearchState state = new SearchState();
    private LinearLayout serviceResults;
    private EditText searchInput;
    private TextView clearSearchBtn;
    private Button sortTriggerBtn;
    private Button filterTriggerBtn;
    private LinearLayout quickGrid;
    private LinearLayout extraTagsBox;
    private int serviceSearchVersion;
    private SearchContext activeSearchContext = new SearchContext(
            false, null, SORT_SUMMARY_LABELS[0], "", false, false, false, false, "");

    ServiceSearchScreen(WorkspaceActivity host) {
        this.host = host;
    }

    void services() {
        host.screen("services", "Paslaugų paieška");
        LinearLayout page = host.page();

        // --- 1. Compact search bar ---
        LinearLayout searchRow = new LinearLayout(host);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        searchRow.setBackground(Screens.roundedRect(host, Screens.SURFACE_CARD, Screens.BORDER_INPUT, 1, 16));
        searchRow.setElevation(Screens.dp(host, 2));
        searchRow.setPadding(Screens.dp(host, 12), Screens.dp(host, 4), Screens.dp(host, 6), Screens.dp(host, 4));
        LinearLayout.LayoutParams searchRowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        searchRowParams.bottomMargin = Screens.dp(host, 10);
        searchRow.setLayoutParams(searchRowParams);

        TextView searchIcon = new TextView(host);
        searchIcon.setText("🔍");
        searchIcon.setTextSize(16);
        searchIcon.setPadding(0, 0, Screens.dp(host, 8), 0);
        searchRow.addView(searchIcon);

        searchInput = new EditText(host);
        searchInput.setHint("Ieškoti paslaugos ar aprašymo...");
        searchInput.setContentDescription("Pavadinimas arba aprašymas");
        searchInput.setSingleLine(true);
        searchInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        searchInput.setTextSize(15);
        searchInput.setTextColor(Screens.TEXT_PRIMARY);
        searchInput.setHintTextColor(Screens.TEXT_HINT);
        searchInput.setBackground(null);
        searchInput.setPadding(0, Screens.dp(host, 10), Screens.dp(host, 4), Screens.dp(host, 10));
        searchInput.setMinHeight(Screens.dp(host, 44));
        searchInput.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        searchInput.setText(state.queryText);
        searchRow.addView(searchInput);

        clearSearchBtn = new TextView(host);
        clearSearchBtn.setText("✕");
        clearSearchBtn.setTextSize(15);
        clearSearchBtn.setTypeface(null, Typeface.BOLD);
        clearSearchBtn.setTextColor(Screens.TEXT_SECONDARY);
        clearSearchBtn.setGravity(Gravity.CENTER);
        clearSearchBtn.setContentDescription("Išvalyti paiešką");
        clearSearchBtn.setPadding(Screens.dp(host, 8), Screens.dp(host, 8), Screens.dp(host, 8), Screens.dp(host, 8));
        clearSearchBtn.setVisibility(state.queryText.isEmpty() ? View.GONE : View.VISIBLE);
        clearSearchBtn.setOnClickListener(v -> {
            searchInput.setText("");
            state.queryText = "";
            refreshControlsAndSearch();
        });
        searchRow.addView(clearSearchBtn);

        Button goSearchBtn = new Button(host);
        goSearchBtn.setText("Ieškoti");
        goSearchBtn.setAllCaps(false);
        goSearchBtn.setTextSize(13);
        goSearchBtn.setTypeface(null, Typeface.BOLD);
        goSearchBtn.setTextColor(Color.WHITE);
        goSearchBtn.setBackground(Screens.rippleRounded(host, Screens.BRAND_PRIMARY, 0, 0, 12, 0x33FFFFFF));
        goSearchBtn.setPadding(Screens.dp(host, 14), Screens.dp(host, 8), Screens.dp(host, 14), Screens.dp(host, 8));
        goSearchBtn.setMinHeight(Screens.dp(host, 40));
        goSearchBtn.setMinimumHeight(Screens.dp(host, 40));
        goSearchBtn.setMinWidth(0);
        goSearchBtn.setMinimumWidth(0);
        goSearchBtn.setStateListAnimator(null);
        goSearchBtn.setOnClickListener(v -> {
            syncQueryFromInput();
            refreshControlsAndSearch();
        });
        searchRow.addView(goSearchBtn);
        page.addView(searchRow);

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                clearSearchBtn.setVisibility(s != null && s.length() > 0 ? View.VISIBLE : View.GONE);
            }
        });
        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                syncQueryFromInput();
                refreshControlsAndSearch();
                return true;
            }
            return false;
        });

        // --- 2. Split Sort & Filter toolbar ---
        LinearLayout toolbar = new LinearLayout(host);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        barParams.bottomMargin = Screens.dp(host, 8);
        toolbar.setLayoutParams(barParams);

        sortTriggerBtn = buildToolbarButton("↕ " + SORT_SHORT_LABELS[state.sortIndex], false);
        LinearLayout.LayoutParams leftBtnParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        leftBtnParams.rightMargin = Screens.dp(host, 8);
        sortTriggerBtn.setLayoutParams(leftBtnParams);
        sortTriggerBtn.setOnClickListener(v -> {
            syncQueryFromInput();
            openSortDialog();
        });
        toolbar.addView(sortTriggerBtn);

        filterTriggerBtn = buildToolbarButton("⚙ Filtrai", false);
        filterTriggerBtn.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        filterTriggerBtn.setOnClickListener(v -> {
            syncQueryFromInput();
            openFilterDialog();
        });
        toolbar.addView(filterTriggerBtn);
        page.addView(toolbar);

        // --- 3. Full-width 2-row × 3-column quick-filter grid (100% visible, zero cut-off, zero horizontal scroll issues) ---
        quickGrid = new LinearLayout(host);
        quickGrid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams gridParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        gridParams.bottomMargin = Screens.dp(host, 4);
        quickGrid.setLayoutParams(gridParams);
        page.addView(quickGrid);

        // --- 4. Extra active-filter removable tags & clear bar (shown only when needed) ---
        extraTagsBox = new LinearLayout(host);
        extraTagsBox.setOrientation(LinearLayout.VERTICAL);
        page.addView(extraTagsBox);

        // --- 5. Results immediately visible below ---
        serviceResults = new LinearLayout(host);
        serviceResults.setOrientation(LinearLayout.VERTICAL);
        page.addView(serviceResults);

        refreshControlsAndSearch();
    }

    private void syncQueryFromInput() {
        if (searchInput != null) {
            state.queryText = searchInput.getText().toString().trim();
        }
    }

    private Button buildToolbarButton(String label, boolean active) {
        Button btn = new Button(host);
        btn.setText(label);
        btn.setAllCaps(false);
        btn.setTextSize(14);
        btn.setTypeface(null, Typeface.BOLD);
        btn.setMinHeight(Screens.dp(host, 46));
        btn.setMinimumHeight(Screens.dp(host, 46));
        btn.setPadding(Screens.dp(host, 12), Screens.dp(host, 10), Screens.dp(host, 12), Screens.dp(host, 10));
        btn.setStateListAnimator(null);
        styleToolbarButton(btn, active);
        return btn;
    }

    private void styleToolbarButton(Button btn, boolean active) {
        if (active) {
            btn.setTextColor(Color.WHITE);
            btn.setBackground(Screens.rippleRounded(host, Screens.BRAND_PRIMARY, 0, 0, 14, 0x33FFFFFF));
        } else {
            btn.setTextColor(Screens.TEXT_PRIMARY);
            btn.setBackground(Screens.rippleRounded(host, Screens.SURFACE_CARD, Screens.BORDER_SOFT, 1, 14, 0x221B5E43));
        }
    }

    private void refreshControlsAndSearch() {
        updateToolbarAndQuickGrid();
        executeSearch();
    }

    private void updateToolbarAndQuickGrid() {
        if (sortTriggerBtn != null) {
            sortTriggerBtn.setText("↕ " + SORT_SHORT_LABELS[state.sortIndex]);
            styleToolbarButton(sortTriggerBtn, state.sortIndex != 0);
        }
        int activeCount = state.activeFilterCount();
        if (filterTriggerBtn != null) {
            filterTriggerBtn.setText(activeCount > 0 ? ("⚙ Filtrai (" + activeCount + ")") : "⚙ Filtrai");
            styleToolbarButton(filterTriggerBtn, activeCount > 0);
        }
        rebuildQuickGrid();
        rebuildExtraTags();
    }

    private void rebuildQuickGrid() {
        if (quickGrid == null) return;
        quickGrid.removeAllViews();

        // Row 1: Miestas | Rūšis | Tipas
        LinearLayout row1 = createGridRow();
        addGridPill(row1,
                state.cityIndex > 0 ? ("📍 " + FILTER_CITY_NAMES[state.cityIndex] + " ✕") : "📍 Miestas ▾",
                state.cityIndex > 0, true,
                v -> {
                    syncQueryFromInput();
                    if (state.cityIndex > 0) {
                        state.cityIndex = 0;
                        refreshControlsAndSearch();
                    } else {
                        openQuickPicker("Pasirinkite miestą", FILTER_CITY_NAMES, state.cityIndex, idx -> {
                            state.cityIndex = idx;
                            refreshControlsAndSearch();
                        });
                    }
                });
        addGridPill(row1,
                state.speciesIndex > 0 ? ("🐾 " + SPECIES_FILTER_NAMES[state.speciesIndex] + " ✕") : "🐾 Rūšis ▾",
                state.speciesIndex > 0, true,
                v -> {
                    syncQueryFromInput();
                    if (state.speciesIndex > 0) {
                        state.speciesIndex = 0;
                        refreshControlsAndSearch();
                    } else {
                        openQuickPicker("Gyvūno rūšis", SPECIES_FILTER_NAMES, state.speciesIndex, idx -> {
                            state.speciesIndex = idx;
                            refreshControlsAndSearch();
                        });
                    }
                });
        addGridPill(row1,
                state.serviceTypeIndex > 0 ? ("🏷 " + SERVICE_TYPE_NAMES[state.serviceTypeIndex] + " ✕") : "🏷 Tipas ▾",
                state.serviceTypeIndex > 0, false,
                v -> {
                    syncQueryFromInput();
                    if (state.serviceTypeIndex > 0) {
                        state.serviceTypeIndex = 0;
                        refreshControlsAndSearch();
                    } else {
                        openQuickPicker("Paslaugos tipas", SERVICE_TYPE_NAMES, state.serviceTypeIndex, idx -> {
                            state.serviceTypeIndex = idx;
                            refreshControlsAndSearch();
                        });
                    }
                });
        quickGrid.addView(row1);

        // Row 2: Kaina | Atstumas | Laikas
        LinearLayout row2 = createGridRow();
        boolean hasPrice = !state.minPrice.isEmpty() || !state.maxPrice.isEmpty();
        addGridPill(row2,
                hasPrice ? ("💶 " + formatRangeCompact(state.minPrice, state.maxPrice, "€") + " ✕") : "💶 Kaina ▾",
                hasPrice, true,
                v -> {
                    syncQueryFromInput();
                    if (hasPrice) {
                        state.minPrice = "";
                        state.maxPrice = "";
                        refreshControlsAndSearch();
                    } else {
                        openPriceDialog();
                    }
                });

        boolean hasOrigin = state.hasOriginLocation();
        addGridPill(row2,
                hasOrigin ? ("🧭 " + state.originShortLabel() + " ✕") : "🧭 Atstumas ▾",
                hasOrigin, true,
                v -> {
                    syncQueryFromInput();
                    if (hasOrigin) {
                        state.clearOrigin();
                        refreshControlsAndSearch();
                    } else {
                        openLocationDialog(true);
                    }
                });

        boolean hasAvail = state.onlyAvailable && !state.availableDate.isEmpty() && !state.availableTime.isEmpty();
        String shortAvail = hasAvail && state.availableDate.length() >= 10
                ? (state.availableDate.substring(5) + " " + state.availableTime)
                : "";
        addGridPill(row2,
                hasAvail ? ("📅 " + shortAvail + " ✕") : "📅 Laikas ▾",
                hasAvail, false,
                v -> {
                    syncQueryFromInput();
                    if (hasAvail) {
                        state.onlyAvailable = false;
                        state.availableDate = "";
                        state.availableTime = "";
                        refreshControlsAndSearch();
                    } else {
                        openAvailabilityDialog();
                    }
                });
        quickGrid.addView(row2);
    }

    private LinearLayout createGridRow() {
        LinearLayout row = new LinearLayout(host);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rp.bottomMargin = Screens.dp(host, 6);
        row.setLayoutParams(rp);
        return row;
    }

    private void addGridPill(LinearLayout row, String label, boolean active, boolean rightGap,
                             View.OnClickListener click) {
        TextView pill = new TextView(host);
        pill.setText(label);
        pill.setSingleLine(true);
        pill.setEllipsize(TextUtils.TruncateAt.END);
        pill.setTextSize(12);
        pill.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
        pill.setGravity(Gravity.CENTER);
        pill.setClickable(true);
        pill.setFocusable(true);
        pill.setMinHeight(Screens.dp(host, 40));
        pill.setPadding(Screens.dp(host, 8), Screens.dp(host, 8), Screens.dp(host, 8), Screens.dp(host, 8));
        if (active) {
            pill.setTextColor(Color.WHITE);
            pill.setBackground(Screens.rippleRounded(host, Screens.BRAND_PRIMARY, 0, 0, 12, 0x33FFFFFF));
        } else {
            pill.setTextColor(Screens.TEXT_PRIMARY);
            pill.setBackground(Screens.rippleRounded(host, Screens.SURFACE_CARD, Screens.BORDER_SOFT, 1, 12, 0x221B5E43));
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        if (rightGap) lp.rightMargin = Screens.dp(host, 6);
        pill.setLayoutParams(lp);
        pill.setOnClickListener(click);
        row.addView(pill);
    }

    private void rebuildExtraTags() {
        if (extraTagsBox == null) return;
        extraTagsBox.removeAllViews();

        List<String> labels = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();

        if (state.sizeIndex > 0) {
            labels.add("📏 " + SIZE_FILTER_NAMES[state.sizeIndex] + " ✕");
            actions.add(() -> { state.sizeIndex = 0; refreshControlsAndSearch(); });
        }
        if (!state.minDuration.isEmpty() || !state.maxDuration.isEmpty()) {
            labels.add("⏱ " + formatRangeCompact(state.minDuration, state.maxDuration, "min") + " ✕");
            actions.add(() -> { state.minDuration = ""; state.maxDuration = ""; refreshControlsAndSearch(); });
        }
        if (!state.minRating.isEmpty()) {
            labels.add("★ " + state.minRating + "+ ✕");
            actions.add(() -> { state.minRating = ""; refreshControlsAndSearch(); });
        }
        if (!state.minPopularity.isEmpty()) {
            labels.add("📋 ≥" + state.minPopularity + " užs. ✕");
            actions.add(() -> { state.minPopularity = ""; refreshControlsAndSearch(); });
        }
        if (state.locationTypeIndex > 0) {
            labels.add("🏡 " + LOCATION_TYPE_NAMES[state.locationTypeIndex] + " ✕");
            actions.add(() -> { state.locationTypeIndex = 0; refreshControlsAndSearch(); });
        }
        if (!state.onlyActive) {
            labels.add("⏸ Įsk. neaktyvias ✕");
            actions.add(() -> { state.onlyActive = true; refreshControlsAndSearch(); });
        }

        boolean anythingActive = state.activeFilterCount() > 0 || !state.queryText.isEmpty() || state.sortIndex != 0;
        if (labels.isEmpty() && !anythingActive) {
            extraTagsBox.setVisibility(View.GONE);
            return;
        }
        extraTagsBox.setVisibility(View.VISIBLE);

        // Render extra filter tags in clean 2-per-row wrapping rows
        for (int i = 0; i < labels.size(); i += 2) {
            LinearLayout row = createGridRow();
            addExtraTag(row, labels.get(i), false, i + 1 < labels.size(), actions.get(i));
            if (i + 1 < labels.size()) {
                addExtraTag(row, labels.get(i + 1), false, false, actions.get(i + 1));
            }
            extraTagsBox.addView(row);
        }

        if (anythingActive) {
            LinearLayout resetRow = createGridRow();
            addExtraTag(resetRow, "✕ Išvalyti visus filtrus", true, false, () -> {
                state.clearAll();
                if (searchInput != null) searchInput.setText("");
                refreshControlsAndSearch();
            });
            extraTagsBox.addView(resetRow);
        }
    }

    private void addExtraTag(LinearLayout row, String label, boolean danger, boolean rightGap, Runnable onClick) {
        TextView tag = new TextView(host);
        tag.setText(label);
        tag.setSingleLine(true);
        tag.setEllipsize(TextUtils.TruncateAt.END);
        tag.setTextSize(12);
        tag.setTypeface(null, Typeface.BOLD);
        tag.setGravity(Gravity.CENTER);
        tag.setClickable(true);
        tag.setFocusable(true);
        tag.setMinHeight(Screens.dp(host, 36));
        tag.setPadding(Screens.dp(host, 10), Screens.dp(host, 6), Screens.dp(host, 10), Screens.dp(host, 6));
        if (danger) {
            tag.setTextColor(Screens.TEXT_DANGER);
            tag.setBackground(Screens.rippleRounded(host, Screens.SURFACE_DANGER, Screens.BORDER_DANGER, 1, 12, 0x22B42318));
        } else {
            tag.setTextColor(Screens.BRAND_PRIMARY);
            tag.setBackground(Screens.rippleRounded(host, Screens.SURFACE_MINT, Screens.BRAND_PRIMARY, 1, 12, 0x221B5E43));
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        if (rightGap) lp.rightMargin = Screens.dp(host, 6);
        tag.setLayoutParams(lp);
        tag.setOnClickListener(v -> onClick.run());
        row.addView(tag);
    }

    private LinearLayout createModalShell(String title, Runnable[] dismissRef) {
        LinearLayout root = new LinearLayout(host);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Screens.BG_CANVAS);

        LinearLayout header = new LinearLayout(host);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(Screens.SURFACE_CARD);
        header.setPadding(Screens.dp(host, 18), Screens.dp(host, 14), Screens.dp(host, 10), Screens.dp(host, 14));

        TextView headerTitle = new TextView(host);
        headerTitle.setText(title);
        headerTitle.setTextSize(18);
        headerTitle.setTypeface(null, Typeface.BOLD);
        headerTitle.setTextColor(Screens.TEXT_PRIMARY);
        headerTitle.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(headerTitle);

        TextView closeX = new TextView(host);
        closeX.setText("✕");
        closeX.setTextSize(18);
        closeX.setTypeface(null, Typeface.BOLD);
        closeX.setTextColor(Screens.TEXT_SECONDARY);
        closeX.setGravity(Gravity.CENTER);
        closeX.setContentDescription("Uždaryti");
        closeX.setPadding(Screens.dp(host, 12), Screens.dp(host, 8), Screens.dp(host, 12), Screens.dp(host, 8));
        closeX.setOnClickListener(v -> {
            if (dismissRef[0] != null) dismissRef[0].run();
        });
        header.addView(closeX);
        root.addView(header);

        View topDiv = new View(host);
        topDiv.setBackgroundColor(Screens.DIVIDER_LIGHT);
        root.addView(topDiv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Screens.dp(host, 1)));
        return root;
    }

    private void openQuickPicker(String title, String[] options, int currentIdx, java.util.function.IntConsumer onPick) {
        Runnable[] dismissRef = {null};
        LinearLayout root = createModalShell(title, dismissRef);

        ScrollView scroll = new ScrollView(host);
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Screens.dp(host, 14);
        box.setPadding(pad, pad, pad, pad);
        scroll.addView(box);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        AlertDialog dialog = new AlertDialog.Builder(host).setView(root).create();
        dismissRef[0] = dialog::dismiss;

        for (int i = 0; i < options.length; i++) {
            final int index = i;
            boolean selected = i == currentIdx;
            Button row = Screens.tintedCardButton(box,
                    (selected ? "✓ " : "") + options[i],
                    selected ? Screens.SURFACE_MINT : Screens.SURFACE_CARD,
                    selected ? Screens.BRAND_PRIMARY : Screens.BORDER_SOFT,
                    selected ? Screens.BRAND_PRIMARY : Screens.TEXT_PRIMARY,
                    0,
                    v -> {
                        dialog.dismiss();
                        onPick.accept(index);
                    });
            if (selected) row.setTypeface(null, Typeface.BOLD);
        }
        dialog.show();
    }

    private void openSortDialog() {
        Runnable[] dismissRef = {null};
        LinearLayout root = createModalShell("Rikiuoti", dismissRef);

        ScrollView scroll = new ScrollView(host);
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Screens.dp(host, 14);
        box.setPadding(pad, pad, pad, pad);
        scroll.addView(box);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        AlertDialog dialog = new AlertDialog.Builder(host).setView(root).create();
        dismissRef[0] = dialog::dismiss;

        for (int i = 0; i < SORT_NAMES.length; i++) {
            final int idx = i;
            boolean selected = i == state.sortIndex;
            String title = (selected ? "✓ " : "") + SORT_NAMES[i];
            if (idx == SORT_DISTANCE_INDEX && state.hasOriginLocation()) {
                title += "\n📍 " + state.originFullLabel();
            }
            Button row = Screens.tintedCardButton(box, title,
                    selected ? Screens.SURFACE_MINT : Screens.SURFACE_CARD,
                    selected ? Screens.BRAND_PRIMARY : Screens.BORDER_SOFT,
                    selected ? Screens.BRAND_PRIMARY : Screens.TEXT_PRIMARY,
                    0,
                    v -> {
                        dialog.dismiss();
                        if (idx == SORT_DISTANCE_INDEX && !state.hasOriginLocation()) {
                            openLocationDialog(true);
                        } else {
                            state.sortIndex = idx;
                            refreshControlsAndSearch();
                        }
                    });
            if (selected) row.setTypeface(null, Typeface.BOLD);
        }
        dialog.show();
    }

    private void openPriceDialog() {
        Runnable[] dismissRef = {null};
        LinearLayout root = createModalShell("Kainos intervalas", dismissRef);

        LinearLayout body = new LinearLayout(host);
        body.setOrientation(LinearLayout.VERTICAL);
        int pad = Screens.dp(host, 16);
        body.setPadding(pad, pad, pad, pad);
        root.addView(body);

        LinearLayout priceRow = new LinearLayout(host);
        priceRow.setOrientation(LinearLayout.HORIZONTAL);
        body.addView(priceRow);
        EditText minInput = addHalfField(priceRow, "Kaina nuo (€)", state.minPrice, true, true);
        EditText maxInput = addHalfField(priceRow, "Kaina iki (€)", state.maxPrice, true, false);

        String[] presetLabels = {"Iki 20 €", "Iki 35 €", "20–40 €", "Nuo 40 €"};
        String[][] presetBounds = {{"", "20"}, {"", "35"}, {"20", "40"}, {"40", ""}};
        int[] presetIdx = {-1};
        for (int i = 0; i < presetBounds.length; i++) {
            if (presetBounds[i][0].equals(state.minPrice) && presetBounds[i][1].equals(state.maxPrice)) {
                presetIdx[0] = i;
                break;
            }
        }
        boolean[] suppressPresetSync = {false};
        Runnable syncPriceChips = buildChipSelector(body, "Greitas pasirinkimas", presetLabels, 2, presetIdx, idx -> {
            suppressPresetSync[0] = true;
            minInput.setText(presetBounds[idx][0]);
            maxInput.setText(presetBounds[idx][1]);
            suppressPresetSync[0] = false;
        });
        TextWatcher priceWatcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                if (suppressPresetSync[0]) return;
                String a = minInput.getText().toString().trim().replace(',', '.');
                String b = maxInput.getText().toString().trim().replace(',', '.');
                int match = -1;
                for (int i = 0; i < presetBounds.length; i++) {
                    if (presetBounds[i][0].equals(a) && presetBounds[i][1].equals(b)) { match = i; break; }
                }
                if (presetIdx[0] != match) {
                    presetIdx[0] = match;
                    syncPriceChips.run();
                }
            }
        };
        minInput.addTextChangedListener(priceWatcher);
        maxInput.addTextChangedListener(priceWatcher);

        AlertDialog dialog = new AlertDialog.Builder(host).setView(root).create();
        dismissRef[0] = dialog::dismiss;

        addStickyDialogFooter(root, "Išvalyti", v -> {
            state.minPrice = "";
            state.maxPrice = "";
            dialog.dismiss();
            refreshControlsAndSearch();
        }, "Taikyti", v -> {
            String minP = minInput.getText().toString().trim().replace(',', '.');
            String maxP = maxInput.getText().toString().trim().replace(',', '.');
            try {
                Double minVal = minP.isEmpty() ? null : Double.parseDouble(minP);
                Double maxVal = maxP.isEmpty() ? null : Double.parseDouble(maxP);
                if ((minVal != null && (!Double.isFinite(minVal) || minVal < 0))
                        || (maxVal != null && (!Double.isFinite(maxVal) || maxVal < 0))
                        || (minVal != null && maxVal != null && minVal > maxVal)) {
                    Screens.notice(host, "Neteisingas kainos intervalas");
                    return;
                }
            } catch (NumberFormatException e) {
                Screens.notice(host, "Neteisingas kainos intervalas");
                return;
            }
            state.minPrice = minP;
            state.maxPrice = maxP;
            dialog.dismiss();
            refreshControlsAndSearch();
        });

        dialog.show();
        clearDialogKeyboardFlags(dialog);
    }

    private void openLocationDialog(boolean defaultDistanceSort) {
        Runnable[] dismissRef = {null};
        LinearLayout root = createModalShell("Jūsų vieta", dismissRef);

        ScrollView scroll = new ScrollView(host);
        LinearLayout body = new LinearLayout(host);
        body.setOrientation(LinearLayout.VERTICAL);
        int pad = Screens.dp(host, 16);
        body.setPadding(pad, pad, pad, pad);
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView hint = Screens.label(body,
                "Pasirinkite miestą ir įveskite gatvės adresą tiksliam kelio atstumui (km) apskaičiuoti.",
                false);
        hint.setTextSize(13);

        String[] cityLabels = new String[DISTANCE_CITY_NAMES.length];
        cityLabels[0] = "Pasirinkite miestą...";
        System.arraycopy(DISTANCE_CITY_NAMES, 1, cityLabels, 1, DISTANCE_CITY_NAMES.length - 1);
        Spinner originCity = host.choice(body, "Miestas *", cityLabels);
        int initialCity = state.originCityIndex > 0 ? state.originCityIndex
                : (state.cityIndex > 0 && state.cityIndex < CUSTOM_COORDS_INDEX ? state.cityIndex : 0);
        originCity.setSelection(initialCity);

        LinearLayout streetGroup = new LinearLayout(host);
        streetGroup.setOrientation(LinearLayout.VERTICAL);
        body.addView(streetGroup);
        EditText streetInput = Screens.field(streetGroup, "Gatvė ir namo nr. * (pvz., Ozo g. 18)", state.originStreet);
        LinearLayout suggestionsBox = createSuggestionsBox(streetGroup);

        LinearLayout gpsGroup = new LinearLayout(host);
        gpsGroup.setOrientation(LinearLayout.VERTICAL);
        body.addView(gpsGroup);
        EditText latInput = Screens.field(gpsGroup, "Platuma * (pvz., 54.6872)", state.originLat);
        latInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        latInput.setKeyListener(DigitsKeyListener.getInstance("0123456789.,-"));
        EditText lonInput = Screens.field(gpsGroup, "Ilguma * (pvz., 25.2797)", state.originLon);
        lonInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        lonInput.setKeyListener(DigitsKeyListener.getInstance("0123456789.,-"));

        EditText radiusInput = Screens.field(body, "Atstumas iki (km)", state.radiusKm);
        radiusInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        radiusInput.setKeyListener(DigitsKeyListener.getInstance("0123456789.,"));

        CheckBox sortByDistance = new CheckBox(host);
        sortByDistance.setText("Rikiuoti pagal atstumą (nuo artimiausios)");
        sortByDistance.setTextColor(Screens.TEXT_PRIMARY);
        sortByDistance.setChecked(defaultDistanceSort || state.sortIndex == SORT_DISTANCE_INDEX);
        body.addView(sortByDistance);

        double[][] pickedCoords = {state.pickedOriginCoords};
        Runnable clearSuggest = wireAddressAutocomplete(originCity, streetInput, suggestionsBox, pickedCoords);

        Runnable syncVisibility = () -> {
            int pos = originCity.getSelectedItemPosition();
            streetGroup.setVisibility(pos > 0 && pos != CUSTOM_COORDS_INDEX ? View.VISIBLE : View.GONE);
            gpsGroup.setVisibility(pos == CUSTOM_COORDS_INDEX ? View.VISIBLE : View.GONE);
            if (pos <= 0 || pos == CUSTOM_COORDS_INDEX) {
                clearSuggest.run();
                pickedCoords[0] = null;
            }
        };
        syncVisibility.run();
        originCity.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position != state.originCityIndex) {
                    pickedCoords[0] = null;
                    clearSuggest.run();
                }
                syncVisibility.run();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { syncVisibility.run(); }
        });

        AlertDialog dialog = new AlertDialog.Builder(host).setView(root).create();
        dismissRef[0] = () -> {
            clearSuggest.run();
            dialog.dismiss();
        };

        addStickyDialogFooter(root, "Atšaukti", v -> dismissRef[0].run(), "Taikyti", v -> {
            clearSuggest.run();
            int cityPos = originCity.getSelectedItemPosition();
            if (cityPos == 0) {
                Screens.notice(host, "Pasirinkite pradžios miestą");
                return;
            }
            String radRaw = radiusInput.getText().toString().trim().replace(',', '.');
            if (!radRaw.isEmpty()) {
                try {
                    double rVal = Double.parseDouble(radRaw);
                    if (!Double.isFinite(rVal) || rVal < 0) throw new NumberFormatException();
                } catch (NumberFormatException e) {
                    Screens.notice(host, "Atstumas turi būti neneigiamas skaičius");
                    return;
                }
            }
            if (cityPos == CUSTOM_COORDS_INDEX) {
                String latRaw = latInput.getText().toString().trim().replace(',', '.');
                String lonRaw = lonInput.getText().toString().trim().replace(',', '.');
                if (!validLatLon(latRaw, lonRaw)) {
                    Screens.notice(host, "Atstumo paieškai nurodykite teisingą platumą ir ilgumą");
                    return;
                }
                state.originLat = latRaw;
                state.originLon = lonRaw;
                state.originStreet = "";
                state.pickedOriginCoords = null;
            } else {
                String street = streetInput.getText().toString().trim();
                if (street.isEmpty()) {
                    Screens.notice(host, "Įveskite gatvę ir namo nr. tiksliam atstumui apskaičiuoti");
                    return;
                }
                state.originLat = "";
                state.originLon = "";
                state.originStreet = street;
                state.pickedOriginCoords = pickedCoords[0];
            }
            state.originCityIndex = cityPos;
            state.radiusKm = radRaw;
            if (sortByDistance.isChecked()) state.sortIndex = SORT_DISTANCE_INDEX;
            dialog.dismiss();
            refreshControlsAndSearch();
        });

        dialog.show();
        clearDialogKeyboardFlags(dialog);
    }

    private void openAvailabilityDialog() {
        Runnable[] dismissRef = {null};
        LinearLayout root = createModalShell("Laisvas laikas", dismissRef);

        ScrollView scroll = new ScrollView(host);
        LinearLayout body = new LinearLayout(host);
        body.setOrientation(LinearLayout.VERTICAL);
        int pad = Screens.dp(host, 16);
        body.setPadding(pad, pad, pad, pad);
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView hint = Screens.label(body,
                "Pasirinkite dieną ir laiką, kada norite paslaugos.", false);
        hint.setTextSize(13);

        LocalDate nextWorkday = nextWorkdayDate();
        String defaultDate = state.availableDate.isEmpty() ? nextWorkday.toString() : state.availableDate;
        String defaultTime = state.availableTime.isEmpty() ? "10:00" : state.availableTime;

        EditText dateInput = Screens.field(body, "Data * (YYYY-MM-DD)", defaultDate);
        Screens.secondaryButton(body, "📅 Pasirinkti datą iš kalendoriaus",
                v -> host.chooseDate(nextWorkday, dateInput::setText));

        EditText timeInput = Screens.field(body, "Laikas * (HH:mm)", defaultTime);
        int[] timePresetIdx = {findPresetIndex(QUICK_TIMES, defaultTime)};
        boolean[] suppressTimeSync = {false};
        Runnable syncTimeChips = buildChipSelector(body, "Greitas laiko pasirinkimas", QUICK_TIMES, 4, timePresetIdx, idx -> {
            suppressTimeSync[0] = true;
            timeInput.setText(QUICK_TIMES[idx]);
            suppressTimeSync[0] = false;
        });
        timeInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                if (suppressTimeSync[0]) return;
                int match = findPresetIndex(QUICK_TIMES, s == null ? "" : s.toString().trim());
                if (timePresetIdx[0] != match) {
                    timePresetIdx[0] = match;
                    syncTimeChips.run();
                }
            }
        });
        Screens.secondaryButton(body, "🕒 Pasirinkti kitą laiką", v -> host.chooseTime(timeInput::setText));

        AlertDialog dialog = new AlertDialog.Builder(host).setView(root).create();
        dismissRef[0] = dialog::dismiss;

        addStickyDialogFooter(root, "Atšaukti", v -> dialog.dismiss(), "Taikyti", v -> {
            String d = dateInput.getText().toString().trim();
            String t = timeInput.getText().toString().trim();
            if (d.isEmpty() || t.isEmpty()) {
                Screens.notice(host, "Nurodykite datą ir laiką");
                return;
            }
            LocalDate parsedDate;
            LocalTime parsedTime;
            try {
                parsedDate = LocalDate.parse(d);
                parsedTime = LocalTime.parse(t);
            } catch (Exception e) {
                Screens.notice(host, "Neteisingas datos (YYYY-MM-DD) arba laiko (HH:mm) formatas");
                return;
            }
            if (!LocalDateTime.of(parsedDate, parsedTime).isAfter(LocalDateTime.now())) {
                Screens.notice(host, "Pasirinkite būsimą datą ir laiką");
                return;
            }
            if (parsedDate.isAfter(LocalDate.now().plusMonths(3))) {
                Screens.notice(host, "Pasirinkite datą artimiausių trijų mėnesių laikotarpiu");
                return;
            }
            state.onlyAvailable = true;
            state.availableDate = d;
            state.availableTime = t;
            dialog.dismiss();
            refreshControlsAndSearch();
        });

        dialog.show();
        clearDialogKeyboardFlags(dialog);
    }

    private void openFilterDialog() {
        Runnable[] dismissRef = {null};
        LinearLayout root = createModalShell("Filtrai", dismissRef);

        ScrollView scroll = new ScrollView(host);
        LinearLayout body = new LinearLayout(host);
        body.setOrientation(LinearLayout.VERTICAL);
        int pad = Screens.dp(host, 14);
        body.setPadding(pad, pad, pad, pad);
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // --- Section 1: Paslauga ir gyvūnas ---
        LinearLayout petCard = Screens.card(body);
        Screens.sectionTitle(petCard, "PASLAUGA IR GYVŪNAS");
        Spinner typeSpinner = host.choice(petCard, "Paslaugos tipas", SERVICE_TYPE_NAMES);
        typeSpinner.setSelection(state.serviceTypeIndex);

        int[] selectedSpecies = {state.speciesIndex};
        Runnable syncSpeciesChips = buildChipSelector(petCard, "Gyvūno rūšis", SPECIES_FILTER_NAMES, 3, selectedSpecies);

        int[] selectedSize = {state.sizeIndex};
        Runnable syncSizeChips = buildChipSelector(petCard, "Gyvūno dydis", SIZE_FILTER_NAMES, 4, selectedSize);

        // --- Section 2: Kaina ir trukmė ---
        LinearLayout rangeCard = Screens.card(body);
        Screens.sectionTitle(rangeCard, "KAINA IR PASLAUGOS TRUKMĖ");

        LinearLayout priceRow = new LinearLayout(host);
        priceRow.setOrientation(LinearLayout.HORIZONTAL);
        rangeCard.addView(priceRow);
        EditText minPriceInput = addHalfField(priceRow, "Kaina nuo (€)", state.minPrice, true, true);
        EditText maxPriceInput = addHalfField(priceRow, "Kaina iki (€)", state.maxPrice, true, false);

        LinearLayout durRow = new LinearLayout(host);
        durRow.setOrientation(LinearLayout.HORIZONTAL);
        rangeCard.addView(durRow);
        EditText minDurInput = addHalfField(durRow, "Trukmė nuo (min)", state.minDuration, false, true);
        EditText maxDurInput = addHalfField(durRow, "Trukmė iki (min)", state.maxDuration, false, false);

        // --- Section 3: Įvertinimas ir užsakymai ---
        LinearLayout qualityCard = Screens.card(body);
        Screens.sectionTitle(qualityCard, "ĮVERTINIMAS IR UŽSAKYMAI");

        EditText ratingInput = Screens.field(qualityCard, "Įvertinimas nuo (1–5)", state.minRating);
        ratingInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        ratingInput.setKeyListener(DigitsKeyListener.getInstance("0123456789.,"));

        int[] ratingPresetIdx = {findPresetIndex(RATING_PRESET_VALUES, state.minRating)};
        boolean[] suppressRatingSync = {false};
        Runnable[] syncRatingChipsRef = {null};
        syncRatingChipsRef[0] = buildChipSelector(qualityCard, "Greitas pasirinkimas",
                RATING_PRESET_LABELS, 4, ratingPresetIdx, picked -> {
                    suppressRatingSync[0] = true;
                    ratingInput.setText(RATING_PRESET_VALUES[picked]);
                    suppressRatingSync[0] = false;
                });
        ratingInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                if (suppressRatingSync[0] || syncRatingChipsRef[0] == null) return;
                int match = findPresetIndex(RATING_PRESET_VALUES, s == null ? "" : s.toString().trim().replace(',', '.'));
                if (ratingPresetIdx[0] != match) {
                    ratingPresetIdx[0] = match;
                    syncRatingChipsRef[0].run();
                }
            }
        });

        EditText minPopInput = Screens.field(qualityCard, "Užsakymų skaičius nuo", state.minPopularity);
        minPopInput.setInputType(InputType.TYPE_CLASS_NUMBER);

        // --- Section 4: Miestas ir vieta ---
        LinearLayout placeCard = Screens.card(body);
        Screens.sectionTitle(placeCard, "MIESTAS IR TEIKIMO VIETA");
        Spinner citySpinner = host.choice(placeCard, "Miestas", FILTER_CITY_NAMES);
        citySpinner.setSelection(state.cityIndex);
        Spinner locationSpinner = host.choice(placeCard, "Teikimo vieta", LOCATION_TYPE_NAMES);
        locationSpinner.setSelection(state.locationTypeIndex);

        // --- Section 5: Atstumas nuo jūsų ---
        LinearLayout distanceCard = Screens.card(body);
        Screens.sectionTitle(distanceCard, "ATSTUMAS NUO JŪSŲ");
        Spinner originCity = host.choice(distanceCard, "Jūsų miestas", DISTANCE_CITY_NAMES);
        originCity.setSelection(state.originCityIndex);

        LinearLayout streetGroup = new LinearLayout(host);
        streetGroup.setOrientation(LinearLayout.VERTICAL);
        distanceCard.addView(streetGroup);
        EditText streetInput = Screens.field(streetGroup, "Gatvė ir namo nr. * (pvz., Ozo g. 18)", state.originStreet);
        LinearLayout suggestionsBox = createSuggestionsBox(streetGroup);

        LinearLayout gpsGroup = new LinearLayout(host);
        gpsGroup.setOrientation(LinearLayout.VERTICAL);
        distanceCard.addView(gpsGroup);
        EditText latInput = Screens.field(gpsGroup, "Platuma * (pvz., 54.6872)", state.originLat);
        latInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        latInput.setKeyListener(DigitsKeyListener.getInstance("0123456789.,-"));
        EditText lonInput = Screens.field(gpsGroup, "Ilguma * (pvz., 25.2797)", state.originLon);
        lonInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        lonInput.setKeyListener(DigitsKeyListener.getInstance("0123456789.,-"));

        LinearLayout radiusGroup = new LinearLayout(host);
        radiusGroup.setOrientation(LinearLayout.VERTICAL);
        distanceCard.addView(radiusGroup);
        EditText radiusInput = Screens.field(radiusGroup, "Atstumas iki (km)", state.radiusKm);
        radiusInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        radiusInput.setKeyListener(DigitsKeyListener.getInstance("0123456789.,"));

        double[][] pickedCoords = {state.pickedOriginCoords};
        Runnable clearSuggest = wireAddressAutocomplete(originCity, streetInput, suggestionsBox, pickedCoords);

        Runnable syncOriginVis = () -> {
            int pos = originCity.getSelectedItemPosition();
            streetGroup.setVisibility(pos > 0 && pos != CUSTOM_COORDS_INDEX ? View.VISIBLE : View.GONE);
            gpsGroup.setVisibility(pos == CUSTOM_COORDS_INDEX ? View.VISIBLE : View.GONE);
            radiusGroup.setVisibility(pos > 0 ? View.VISIBLE : View.GONE);
            if (pos <= 0 || pos == CUSTOM_COORDS_INDEX) {
                clearSuggest.run();
                pickedCoords[0] = null;
            }
        };
        syncOriginVis.run();
        originCity.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position != state.originCityIndex) {
                    pickedCoords[0] = null;
                    clearSuggest.run();
                }
                syncOriginVis.run();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { syncOriginVis.run(); }
        });

        // --- Section 6: Paslaugos prieinamumas ir laisvas laikas ---
        LinearLayout availCard = Screens.card(body);
        Screens.sectionTitle(availCard, "PRIEINAMUMAS IR LAISVAS LAIKAS");

        CheckBox availCheck = new CheckBox(host);
        availCheck.setText("Tik laisvos nurodytą dieną ir laiką");
        availCheck.setTextColor(Screens.TEXT_PRIMARY);
        availCheck.setChecked(state.onlyAvailable);
        availCard.addView(availCheck);

        LinearLayout availFields = new LinearLayout(host);
        availFields.setOrientation(LinearLayout.VERTICAL);
        availFields.setVisibility(state.onlyAvailable ? View.VISIBLE : View.GONE);
        availCard.addView(availFields);

        EditText dateInput = Screens.field(availFields, "Data * (YYYY-MM-DD)", state.availableDate);
        Screens.secondaryButton(availFields, "📅 Pasirinkti datą",
                v -> host.chooseDate(nextWorkdayDate(), dateInput::setText));
        EditText timeInput = Screens.field(availFields, "Laikas * (HH:mm)", state.availableTime);
        Screens.secondaryButton(availFields, "🕒 Pasirinkti laiką", v -> host.chooseTime(timeInput::setText));

        availCheck.setOnCheckedChangeListener((b, checked) ->
                availFields.setVisibility(checked ? View.VISIBLE : View.GONE));

        CheckBox activeOnlyCheck = new CheckBox(host);
        activeOnlyCheck.setText("Rodyti tik šiuo metu teikiamas (aktyvias)");
        activeOnlyCheck.setTextColor(Screens.TEXT_PRIMARY);
        activeOnlyCheck.setChecked(state.onlyActive);
        availCard.addView(activeOnlyCheck);

        AlertDialog dialog = new AlertDialog.Builder(host).setView(root).create();
        dismissRef[0] = () -> {
            clearSuggest.run();
            dialog.dismiss();
        };

        addStickyDialogFooter(root, "Išvalyti", v -> {
            typeSpinner.setSelection(0);
            selectedSpecies[0] = 0;
            syncSpeciesChips.run();
            selectedSize[0] = 0;
            syncSizeChips.run();
            minPriceInput.setText("");
            maxPriceInput.setText("");
            minDurInput.setText("");
            maxDurInput.setText("");
            ratingInput.setText("");
            ratingPresetIdx[0] = 0;
            syncRatingChipsRef[0].run();
            minPopInput.setText("");
            citySpinner.setSelection(0);
            locationSpinner.setSelection(0);
            originCity.setSelection(0);
            streetInput.setText("");
            pickedCoords[0] = null;
            clearSuggest.run();
            latInput.setText("");
            lonInput.setText("");
            radiusInput.setText("");
            availCheck.setChecked(false);
            dateInput.setText("");
            timeInput.setText("");
            activeOnlyCheck.setChecked(true);
            syncOriginVis.run();
        }, "Taikyti filtrus", v -> {
            clearSuggest.run();
            String minP = minPriceInput.getText().toString().trim().replace(',', '.');
            String maxP = maxPriceInput.getText().toString().trim().replace(',', '.');
            try {
                Double minVal = minP.isEmpty() ? null : Double.parseDouble(minP);
                Double maxVal = maxP.isEmpty() ? null : Double.parseDouble(maxP);
                if ((minVal != null && (!Double.isFinite(minVal) || minVal < 0))
                        || (maxVal != null && (!Double.isFinite(maxVal) || maxVal < 0))
                        || (minVal != null && maxVal != null && minVal > maxVal)) {
                    Screens.notice(host, "Neteisingas kainos intervalas");
                    return;
                }
            } catch (NumberFormatException e) {
                Screens.notice(host, "Neteisingas kainos intervalas");
                return;
            }

            String minDurRaw = minDurInput.getText().toString().trim();
            String maxDurRaw = maxDurInput.getText().toString().trim();
            try {
                Integer minD = minDurRaw.isEmpty() ? null : Integer.parseInt(minDurRaw);
                Integer maxD = maxDurRaw.isEmpty() ? null : Integer.parseInt(maxDurRaw);
                if ((minD != null && minD <= 0) || (maxD != null && maxD <= 0)) {
                    Screens.notice(host, "Paslaugos trukmė turi būti teigiamas minučių skaičius");
                    return;
                }
                if (minD != null && maxD != null && minD > maxD) {
                    Screens.notice(host, "Minimali trukmė negali būti didesnė už maksimalią");
                    return;
                }
            } catch (NumberFormatException e) {
                Screens.notice(host, "Paslaugos trukmė turi būti teigiamas minučių skaičius");
                return;
            }

            String ratingRaw = ratingInput.getText().toString().trim().replace(',', '.');
            if (!ratingRaw.isEmpty()) {
                try {
                    double rVal = Double.parseDouble(ratingRaw);
                    if (!Double.isFinite(rVal) || rVal < 1 || rVal > 5) throw new NumberFormatException();
                } catch (NumberFormatException e) {
                    Screens.notice(host, "Įvertinimas turi būti nuo 1 iki 5");
                    return;
                }
            }

            String minPopRaw = minPopInput.getText().toString().trim();
            if (!minPopRaw.isEmpty()) {
                try {
                    if (Integer.parseInt(minPopRaw) < 0) throw new NumberFormatException();
                } catch (NumberFormatException e) {
                    Screens.notice(host, "Užsakymų skaičius turi būti neneigiamas sveikasis skaičius");
                    return;
                }
            }

            int origPos = originCity.getSelectedItemPosition();
            String radRaw = radiusInput.getText().toString().trim().replace(',', '.');
            if (origPos > 0 && !radRaw.isEmpty()) {
                try {
                    double rVal = Double.parseDouble(radRaw);
                    if (!Double.isFinite(rVal) || rVal < 0) throw new NumberFormatException();
                } catch (NumberFormatException e) {
                    Screens.notice(host, "Atstumas turi būti neneigiamas skaičius");
                    return;
                }
            }
            String latRaw = latInput.getText().toString().trim().replace(',', '.');
            String lonRaw = lonInput.getText().toString().trim().replace(',', '.');
            if (origPos == CUSTOM_COORDS_INDEX && !validLatLon(latRaw, lonRaw)) {
                Screens.notice(host, "Atstumo paieškai nurodykite teisingą platumą ir ilgumą");
                return;
            }
            String streetRaw = streetInput.getText().toString().trim();
            if (origPos > 0 && origPos != CUSTOM_COORDS_INDEX && streetRaw.isEmpty()) {
                Screens.notice(host, "Įveskite gatvę ir namo nr. tiksliam atstumui apskaičiuoti");
                return;
            }

            boolean avail = availCheck.isChecked();
            String dRaw = dateInput.getText().toString().trim();
            String tRaw = timeInput.getText().toString().trim();
            if (avail) {
                if (dRaw.isEmpty() || tRaw.isEmpty()) {
                    Screens.notice(host, "Nurodykite datą ir laiką");
                    return;
                }
                LocalDate parsedDate;
                LocalTime parsedTime;
                try {
                    parsedDate = LocalDate.parse(dRaw);
                    parsedTime = LocalTime.parse(tRaw);
                } catch (Exception e) {
                    Screens.notice(host, "Neteisingas datos (YYYY-MM-DD) arba laiko (HH:mm) formatas");
                    return;
                }
                if (!LocalDateTime.of(parsedDate, parsedTime).isAfter(LocalDateTime.now())) {
                    Screens.notice(host, "Pasirinkite būsimą datą ir laiką");
                    return;
                }
                if (parsedDate.isAfter(LocalDate.now().plusMonths(3))) {
                    Screens.notice(host, "Pasirinkite datą artimiausių trijų mėnesių laikotarpiu");
                    return;
                }
            }

            state.serviceTypeIndex = Math.max(0, typeSpinner.getSelectedItemPosition());
            state.speciesIndex = selectedSpecies[0];
            state.sizeIndex = selectedSize[0];
            state.minPrice = minP;
            state.maxPrice = maxP;
            state.minDuration = minDurRaw;
            state.maxDuration = maxDurRaw;
            state.minRating = ratingRaw;
            state.minPopularity = minPopRaw;
            state.cityIndex = Math.max(0, citySpinner.getSelectedItemPosition());
            state.locationTypeIndex = Math.max(0, locationSpinner.getSelectedItemPosition());
            state.onlyActive = activeOnlyCheck.isChecked();
            state.onlyAvailable = avail;
            state.availableDate = avail ? dRaw : "";
            state.availableTime = avail ? tRaw : "";

            if (origPos == 0) {
                state.clearOrigin();
            } else if (origPos == CUSTOM_COORDS_INDEX) {
                state.originCityIndex = origPos;
                state.originLat = latRaw;
                state.originLon = lonRaw;
                state.originStreet = "";
                state.pickedOriginCoords = null;
                state.radiusKm = radRaw;
            } else {
                state.originCityIndex = origPos;
                state.originLat = "";
                state.originLon = "";
                state.originStreet = streetRaw;
                state.pickedOriginCoords = pickedCoords[0];
                state.radiusKm = radRaw;
            }

            dialog.dismiss();
            refreshControlsAndSearch();
        });

        dialog.show();
        clearDialogKeyboardFlags(dialog);
        if (dialog.getWindow() != null) {
            int maxHeight = (int) (host.getResources().getDisplayMetrics().heightPixels * 0.86f);
            dialog.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, maxHeight);
        }
    }

    private EditText addHalfField(LinearLayout row, String hint, String value, boolean decimal, boolean addRightGap) {
        LinearLayout col = new LinearLayout(host);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        if (addRightGap) lp.rightMargin = Screens.dp(host, 8);
        col.setLayoutParams(lp);
        row.addView(col);

        EditText edit = Screens.field(col, hint, value);
        if (decimal) {
            edit.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            edit.setKeyListener(DigitsKeyListener.getInstance("0123456789.,"));
        } else {
            edit.setInputType(InputType.TYPE_CLASS_NUMBER);
        }
        return edit;
    }

    private Runnable buildChipSelector(LinearLayout container, String label, String[] options,
                                       int columns, int[] selectedRef) {
        return buildChipSelector(container, label, options, columns, selectedRef, null);
    }

    private Runnable buildChipSelector(LinearLayout container, String label, String[] options,
                                       int columns, int[] selectedRef,
                                       java.util.function.IntConsumer onChange) {
        TextView caption = new TextView(host);
        caption.setText(label);
        caption.setTextSize(13);
        caption.setTypeface(null, Typeface.BOLD);
        caption.setTextColor(Screens.TEXT_PRIMARY);
        caption.setPadding(Screens.dp(host, 2), Screens.dp(host, 8), 0, Screens.dp(host, 6));
        container.addView(caption);

        List<TextView> chips = new ArrayList<>();
        LinearLayout currentRow = null;
        for (int i = 0; i < options.length; i++) {
            if (i % columns == 0) {
                currentRow = new LinearLayout(host);
                currentRow.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rp.bottomMargin = Screens.dp(host, 6);
                currentRow.setLayoutParams(rp);
                container.addView(currentRow);
            }
            TextView pill = new TextView(host);
            pill.setText(options[i]);
            pill.setSingleLine(true);
            pill.setEllipsize(TextUtils.TruncateAt.END);
            pill.setTextSize(12);
            pill.setGravity(Gravity.CENTER);
            pill.setClickable(true);
            pill.setFocusable(true);
            pill.setMinHeight(Screens.dp(host, 38));
            pill.setPadding(Screens.dp(host, 6), Screens.dp(host, 6), Screens.dp(host, 6), Screens.dp(host, 6));
            LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i % columns < columns - 1) pp.rightMargin = Screens.dp(host, 6);
            pill.setLayoutParams(pp);
            currentRow.addView(pill);
            chips.add(pill);
        }
        int rem = options.length % columns;
        if (rem != 0 && currentRow != null) {
            for (int k = rem; k < columns; k++) {
                View spacer = new View(host);
                LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, 1, 1f);
                if (k < columns - 1) sp.rightMargin = Screens.dp(host, 6);
                currentRow.addView(spacer, sp);
            }
        }

        Runnable sync = () -> {
            for (int i = 0; i < chips.size(); i++) {
                TextView pill = chips.get(i);
                boolean active = i == selectedRef[0];
                pill.setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
                if (active) {
                    pill.setTextColor(Color.WHITE);
                    pill.setBackground(Screens.rippleRounded(host, Screens.BRAND_PRIMARY, 0, 0, 12, 0x33FFFFFF));
                } else {
                    pill.setTextColor(Screens.TEXT_PRIMARY);
                    pill.setBackground(Screens.rippleRounded(host, Screens.BG_CANVAS, Screens.BORDER_SOFT, 1, 12, 0x221B5E43));
                }
            }
        };
        for (int i = 0; i < chips.size(); i++) {
            final int idx = i;
            chips.get(i).setOnClickListener(v -> {
                selectedRef[0] = idx;
                sync.run();
                if (onChange != null) onChange.accept(idx);
            });
        }
        sync.run();
        return sync;
    }

    private void addStickyDialogFooter(LinearLayout root, String secondaryLabel, View.OnClickListener secondaryClick,
                                       String primaryLabel, View.OnClickListener primaryClick) {
        View divider = new View(host);
        divider.setBackgroundColor(Screens.DIVIDER_LIGHT);
        root.addView(divider, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Screens.dp(host, 1)));

        LinearLayout footer = new LinearLayout(host);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setBackgroundColor(Screens.SURFACE_CARD);
        footer.setPadding(Screens.dp(host, 14), Screens.dp(host, 10), Screens.dp(host, 14), Screens.dp(host, 12));

        Button sec = new Button(host);
        sec.setText(secondaryLabel);
        sec.setAllCaps(false);
        sec.setTextSize(14);
        sec.setTypeface(null, Typeface.BOLD);
        sec.setTextColor(Screens.BRAND_PRIMARY);
        sec.setBackground(Screens.rippleRounded(host, Screens.SURFACE_CARD, Screens.BRAND_PRIMARY, 1, 12, 0x221B5E43));
        sec.setMinHeight(Screens.dp(host, 46));
        sec.setMinimumHeight(Screens.dp(host, 46));
        sec.setStateListAnimator(null);
        LinearLayout.LayoutParams secP = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        secP.rightMargin = Screens.dp(host, 10);
        sec.setLayoutParams(secP);
        sec.setOnClickListener(secondaryClick);
        footer.addView(sec);

        Button pri = new Button(host);
        pri.setText(primaryLabel);
        pri.setAllCaps(false);
        pri.setTextSize(14);
        pri.setTypeface(null, Typeface.BOLD);
        pri.setTextColor(Color.WHITE);
        pri.setBackground(Screens.rippleRounded(host, Screens.BRAND_PRIMARY, 0, 0, 12, 0x33FFFFFF));
        pri.setMinHeight(Screens.dp(host, 46));
        pri.setMinimumHeight(Screens.dp(host, 46));
        pri.setStateListAnimator(null);
        pri.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.4f));
        pri.setOnClickListener(primaryClick);
        footer.addView(pri);

        root.addView(footer);
    }

    private LinearLayout createSuggestionsBox(LinearLayout parent) {
        LinearLayout suggestionsBox = new LinearLayout(host);
        suggestionsBox.setOrientation(LinearLayout.VERTICAL);
        suggestionsBox.setVisibility(View.GONE);
        GradientDrawable suggestBg = new GradientDrawable();
        suggestBg.setColor(Screens.SURFACE_CARD);
        suggestBg.setCornerRadius(Screens.dp(host, 12));
        suggestBg.setStroke(Screens.dp(host, 1), Screens.BORDER_INPUT);
        suggestionsBox.setBackground(suggestBg);
        LinearLayout.LayoutParams suggestParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        suggestParams.bottomMargin = Screens.dp(host, 10);
        suggestionsBox.setLayoutParams(suggestParams);
        parent.addView(suggestionsBox);
        return suggestionsBox;
    }

    private Runnable wireAddressAutocomplete(Spinner citySpinner, EditText streetInput,
                                             LinearLayout suggestionsBox, double[][] pickedCoords) {
        Handler suggestHandler = new Handler(Looper.getMainLooper());
        final Runnable[] pendingSuggest = {null};
        final int[] suggestVersion = {0};
        final boolean[] suppressSuggest = {false};

        Runnable clearSuggestions = () -> {
            if (pendingSuggest[0] != null) {
                suggestHandler.removeCallbacks(pendingSuggest[0]);
                pendingSuggest[0] = null;
            }
            suggestVersion[0]++;
            suggestionsBox.removeAllViews();
            suggestionsBox.setVisibility(View.GONE);
        };

        streetInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                if (suppressSuggest[0]) return;
                pickedCoords[0] = null;
                if (pendingSuggest[0] != null) {
                    suggestHandler.removeCallbacks(pendingSuggest[0]);
                    pendingSuggest[0] = null;
                }
                String typed = s == null ? "" : s.toString().trim();
                int cityPos = citySpinner.getSelectedItemPosition();
                if (typed.length() < 2 || cityPos <= 0 || cityPos == CUSTOM_COORDS_INDEX) {
                    clearSuggestions.run();
                    return;
                }
                String chosenCity = DISTANCE_CITY_NAMES[cityPos];
                int reqVersion = ++suggestVersion[0];
                pendingSuggest[0] = () -> {
                    String path = "/api/services/address-suggestions?city="
                            + host.encode(chosenCity) + "&q=" + host.encode(typed);
                    host.api().list(path, (items, err) -> {
                        if (reqVersion != suggestVersion[0]
                                || host.currentScreen() == null
                                || !"services".equals(host.currentScreen().route)) {
                            return;
                        }
                        renderAddressSuggestions(suggestionsBox, items, err, streetInput,
                                suppressSuggest, pickedCoords, clearSuggestions);
                    });
                };
                suggestHandler.postDelayed(pendingSuggest[0], 320);
            }
        });

        return clearSuggestions;
    }

    private void executeSearch() {
        String sortCode = SORT_CODES[Math.max(0, state.sortIndex)];
        String sortSummaryLabel = SORT_SUMMARY_LABELS[Math.max(0, state.sortIndex)];

        StringBuilder query = new StringBuilder("/api/services?sort=").append(host.encode(sortCode));
        if (state.onlyActive) query.append("&active=true");
        if (!state.queryText.isEmpty()) query.append("&text=").append(host.encode(state.queryText));
        if (state.cityIndex > 0) query.append("&city=").append(host.encode(FILTER_CITY_NAMES[state.cityIndex]));
        if (state.serviceTypeIndex > 0) query.append("&serviceType=").append(host.encode(SERVICE_TYPE_CODES[state.serviceTypeIndex]));
        if (state.speciesIndex > 0) query.append("&species=").append(host.encode(SPECIES_CODES[state.speciesIndex - 1]));
        if (state.sizeIndex > 0) query.append("&size=").append(host.encode(SIZE_CODES[state.sizeIndex - 1]));
        if (state.locationTypeIndex > 0) query.append("&locationType=").append(host.encode(LOCATION_TYPE_CODES[state.locationTypeIndex]));
        if (!state.minPrice.isEmpty()) query.append("&minPrice=").append(host.encode(state.minPrice));
        if (!state.maxPrice.isEmpty()) query.append("&maxPrice=").append(host.encode(state.maxPrice));
        if (!state.minDuration.isEmpty()) query.append("&minDurationMinutes=").append(host.encode(state.minDuration));
        if (!state.maxDuration.isEmpty()) query.append("&maxDurationMinutes=").append(host.encode(state.maxDuration));
        if (!state.minRating.isEmpty()) query.append("&minRating=").append(host.encode(state.minRating));
        if (!state.minPopularity.isEmpty()) query.append("&minPopularity=").append(host.encode(state.minPopularity));

        String checkedAvailability = "";
        if (state.onlyAvailable && !state.availableDate.isEmpty() && !state.availableTime.isEmpty()) {
            query.append("&available=true&date=").append(host.encode(state.availableDate));
            query.append("&time=").append(host.encode(state.availableTime));
            checkedAvailability = state.availableDate + " " + state.availableTime;
        }

        boolean showDistance = false;
        String cityOnly = null;
        if (state.hasOriginLocation()) {
            showDistance = true;
            if (state.originCityIndex == CUSTOM_COORDS_INDEX) {
                query.append("&latitude=").append(host.encode(state.originLat));
                query.append("&longitude=").append(host.encode(state.originLon));
            } else {
                String chosenCity = DISTANCE_CITY_NAMES[state.originCityIndex];
                if (!state.originStreet.isEmpty()) {
                    if (state.pickedOriginCoords != null) {
                        query.append("&latitude=").append(host.encode(String.format(Locale.ROOT, "%.6f", state.pickedOriginCoords[0])));
                        query.append("&longitude=").append(host.encode(String.format(Locale.ROOT, "%.6f", state.pickedOriginCoords[1])));
                    } else {
                        query.append("&originCity=").append(host.encode(chosenCity));
                        query.append("&originAddress=").append(host.encode(state.originStreet));
                    }
                } else {
                    double[] coords = DISTANCE_CITY_COORDS[state.originCityIndex];
                    query.append("&latitude=").append(host.encode(String.format(Locale.ROOT, "%.4f", coords[0])));
                    query.append("&longitude=").append(host.encode(String.format(Locale.ROOT, "%.4f", coords[1])));
                    cityOnly = chosenCity;
                }
            }
            if (!state.radiusKm.isEmpty()) {
                query.append("&radiusKm=").append(host.encode(state.radiusKm));
            }
        }

        showServices(query.toString(), new SearchContext(
                showDistance, cityOnly, sortSummaryLabel, state.queryText,
                state.serviceTypeIndex > 0, state.speciesIndex > 0,
                state.sizeIndex > 0, state.locationTypeIndex > 0, checkedAvailability));
    }

    private void renderAddressSuggestions(LinearLayout box, JSONArray items, Exception error,
                                          EditText streetAddress, boolean[] suppressSuggest,
                                          double[][] pickedCoords, Runnable clearSuggestions) {
        box.removeAllViews();
        if (error != null || items == null || items.length() == 0) {
            box.setVisibility(View.GONE);
            return;
        }
        int padH = Screens.dp(host, 14);
        int padV = Screens.dp(host, 10);
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.optJSONObject(i);
            if (item == null) continue;
            String label = item.optString("label", "").trim();
            if (label.isEmpty()) continue;
            String subtitle = item.optString("subtitle", "").trim();
            boolean hasHouse = item.optBoolean("hasHouseNumber", false);
            double lat = item.optDouble("latitude", Double.NaN);
            double lon = item.optDouble("longitude", Double.NaN);

            if (i > 0) {
                View divider = new View(host);
                divider.setBackgroundColor(Screens.DIVIDER_LIGHT);
                box.addView(divider, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, Screens.dp(host, 1)));
            }

            LinearLayout row = new LinearLayout(host);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(padH, padV, padH, padV);
            row.setMinimumHeight(Screens.dp(host, 46));
            row.setClickable(true);
            row.setFocusable(true);

            TextView title = new TextView(host);
            title.setText("📍 " + label);
            title.setTextColor(Screens.TEXT_PRIMARY);
            title.setTextSize(14);
            title.setTypeface(null, Typeface.BOLD);
            row.addView(title);

            if (!subtitle.isEmpty()) {
                TextView sub = new TextView(host);
                sub.setText(subtitle);
                sub.setTextColor(Screens.TEXT_SECONDARY);
                sub.setTextSize(12);
                row.addView(sub);
            }

            row.setOnClickListener(v -> {
                suppressSuggest[0] = true;
                String fill = hasHouse ? label : (label + " ");
                streetAddress.setText(fill);
                streetAddress.setSelection(fill.length());
                suppressSuggest[0] = false;
                if (Double.isFinite(lat) && Double.isFinite(lon)) {
                    pickedCoords[0] = new double[]{lat, lon};
                }
                clearSuggestions.run();
            });
            box.addView(row);
        }
        box.setVisibility(box.getChildCount() > 0 ? View.VISIBLE : View.GONE);
    }

    private void showServices(String path, SearchContext ctx) {
        int version = ++serviceSearchVersion;
        activeSearchContext = ctx;
        serviceResults.removeAllViews();
        Screens.sectionTitle(serviceResults, "REZULTATAI");
        Screens.loading(serviceResults, "Ieškoma paslaugų...");
        host.api().list(path, (items, error) -> {
            if (version != serviceSearchVersion || host.currentScreen() == null || !"services".equals(host.currentScreen().route)) return;
            serviceResults.removeAllViews();
            int count = items != null ? items.length() : 0;
            Screens.sectionTitle(serviceResults, "REZULTATAI (" + count + ")");

            TextView sortCaption = new TextView(host);
            sortCaption.setText("Rikiuojama: " + ctx.sortLabel);
            sortCaption.setTextSize(12);
            sortCaption.setTextColor(Screens.TEXT_SECONDARY);
            sortCaption.setPadding(Screens.dp(host, 2), 0, Screens.dp(host, 2), Screens.dp(host, 8));
            serviceResults.addView(sortCaption);

            if (error != null) {
                LinearLayout errCard = Screens.tintedCard(serviceResults, Screens.SURFACE_DANGER, Screens.BORDER_DANGER);
                Screens.label(errCard, Screens.friendlyError(error.getMessage()), false);
                Screens.secondaryButton(errCard, "Išvalyti filtrus", v -> {
                    state.clearAll();
                    if (searchInput != null) searchInput.setText("");
                    refreshControlsAndSearch();
                });
                host.fail(error);
                return;
            }
            if (count == 0) {
                LinearLayout empty = Screens.card(serviceResults);
                String emptyMsg = ctx.checkedAvailability.isEmpty()
                        ? "Paslaugų pagal pasirinktus filtrus nerasta."
                        : "Nurodytą dieną ir laiką (" + ctx.checkedAvailability
                        + ") laisvų paslaugų nerasta (pvz., savaitgaliais dalis įmonių nedirba). Pabandykite kitą dieną arba laiką.";
                Screens.label(empty, emptyMsg, false);
                if (state.activeFilterCount() > 0 || !state.queryText.isEmpty()) {
                    Screens.secondaryButton(empty, "Išvalyti filtrus", v -> {
                        state.clearAll();
                        if (searchInput != null) searchInput.setText("");
                        refreshControlsAndSearch();
                    });
                }
                return;
            }
            String foldedQuery = foldCity(ctx.queryText);
            for (int i = 0; i < items.length(); i++) {
                JSONObject service = items.optJSONObject(i);
                if (service == null) continue;
                String name = service.optString("name");
                boolean active = service.optBoolean("active", true);
                String ratingText = service.isNull("averageRating")
                        ? "Nauja"
                        : "★ " + String.format(Locale.ROOT, "%.1f", service.optDouble("averageRating"));
                String popText = formatBookings(service.optLong("popularity", 0L));
                String distLabel = ctx.showDistance ? formatDistanceForService(service, ctx.cityOnly) : "";
                String placeText = formatPlace(service);
                String companyName = safeText(service, "companyName");
                StringBuilder subtitle = new StringBuilder();
                subtitle.append(String.format(Locale.ROOT, "%.2f €", service.optDouble("price")))
                        .append(" • ").append(formatDurationCompact(service.optInt("durationMinutes")))
                        .append(" • ").append(ratingText);
                subtitle.append("\n📋 ").append(popText);
                if (!distLabel.isEmpty()) subtitle.append(" • ").append(distLabel);
                if (!placeText.isEmpty()) subtitle.append("\n📍 ").append(placeText);
                if (!companyName.isEmpty()) subtitle.append("\n🏢 ").append(companyName);
                if (!active) subtitle.append("\n⏸ Laikinai neteikiama");
                if (ctx.filterServiceType) {
                    subtitle.append("\n🏷 Tipas: ").append(serviceTypeLabel(service.optString("serviceType", "Paslauga")));
                }
                if (ctx.filterSpecies) {
                    subtitle.append("\n🐾 Rūšys: ").append(joinTranslatedArray(service.optJSONArray("allowedSpecies"), true));
                }
                if (ctx.filterSize) {
                    subtitle.append("\n📏 Dydžiai: ").append(joinTranslatedArray(service.optJSONArray("allowedSizes"), false));
                }
                if (ctx.filterLocation) {
                    subtitle.append("\n🏡 Vieta: ").append(locationTypeLabel(service.optString("locationType", "Nenurodyta")));
                }
                if (!ctx.checkedAvailability.isEmpty()) {
                    subtitle.append("\n✅ Laisva: ").append(ctx.checkedAvailability);
                }
                if (!foldedQuery.isEmpty() && !foldCity(name).contains(foldedQuery)) {
                    String desc = safeText(service, "description");
                    if (!desc.isEmpty()) {
                        String snippet = desc.length() > 36 ? desc.substring(0, 35).trim() + "…" : desc;
                        subtitle.append("\n📝 ").append(snippet);
                    }
                }
                Screens.menuCard(serviceResults, "🐾", name, subtitle.toString(), v -> serviceDetails(service));
            }
        });
    }

    private static LocalDate nextWorkdayDate() {
        LocalDate d = LocalDate.now();
        if (d.getDayOfWeek() != DayOfWeek.SATURDAY && d.getDayOfWeek() != DayOfWeek.SUNDAY
                && LocalTime.now().isAfter(LocalTime.of(9, 30))) {
            d = d.plusDays(1);
        }
        while (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) {
            d = d.plusDays(1);
        }
        return d;
    }

    private static boolean validLatLon(String latRaw, String lonRaw) {
        if (latRaw.isEmpty() || lonRaw.isEmpty()) return false;
        try {
            double latVal = Double.parseDouble(latRaw);
            double lonVal = Double.parseDouble(lonRaw);
            return Double.isFinite(latVal) && Double.isFinite(lonVal)
                    && latVal >= -90 && latVal <= 90 && lonVal >= -180 && lonVal <= 180;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static void clearDialogKeyboardFlags(AlertDialog dialog) {
        if (dialog.getWindow() != null) {
            dialog.getWindow().clearFlags(
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
    }

    private static int findPresetIndex(String[] values, String current) {
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(current)) return i;
        }
        return -1;
    }

    private static String formatRangeCompact(String min, String max, String unit) {
        if (!min.isEmpty() && !max.isEmpty()) return min + "–" + max + " " + unit;
        if (!min.isEmpty()) return "≥" + min + " " + unit;
        return "≤" + max + " " + unit;
    }

    private static String formatBookings(long count) {
        long mod100 = Math.abs(count) % 100;
        long mod10 = Math.abs(count) % 10;
        if (mod100 >= 11 && mod100 <= 19) return count + " užsakymų";
        if (mod10 == 1) return count + " užsakymas";
        if (mod10 >= 2 && mod10 <= 9) return count + " užsakymai";
        return count + " užsakymų";
    }

    private static String formatDurationCompact(int minutes) {
        if (minutes < 120) return minutes + " min";
        int hours = minutes / 60;
        int rem = minutes % 60;
        if (rem == 0) return hours + " val.";
        return hours + " val. " + rem + " min";
    }

    private static String formatDuration(int minutes) {
        if (minutes < 120) return minutes + " min";
        int hours = minutes / 60;
        int rem = minutes % 60;
        if (rem == 0) return hours + " val. (" + minutes + " min)";
        return hours + " val. " + rem + " min (" + minutes + " min)";
    }

    private static String safeText(JSONObject json, String key) {
        return json.isNull(key) ? "" : json.optString(key, "").trim();
    }

    private static String foldCity(String value) {
        if (value == null) return "";
        return Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .toLowerCase(Locale.ROOT);
    }

    private static String formatDistanceForService(JSONObject service, String cityOnly) {
        if (service.isNull("distanceKm")) return "";
        double km = service.optDouble("distanceKm");
        if (cityOnly != null && !cityOnly.isEmpty()) {
            if (foldCity(safeText(service, "companyCity")).equals(foldCity(cityOnly))) {
                return "Jūsų mieste";
            }
            return "~" + Math.max(1, Math.round(km)) + " km kelio";
        }
        return km < 0.1 ? "< 0.1 km" : String.format(Locale.ROOT, "%.1f km kelio", km);
    }

    private static String formatPlace(JSONObject service) {
        String city = safeText(service, "companyCity");
        String address = safeText(service, "companyAddress");
        if (!city.isEmpty() && !address.isEmpty()) return city + ", " + address;
        if (!city.isEmpty()) return city;
        return address;
    }

    void serviceDetails(JSONObject service) {
        host.screen("service", service.toString(), "", "Paslaugos informacija");
        LinearLayout page = host.page();
        SearchContext ctx = activeSearchContext;
        boolean active = service.optBoolean("active", true);
        String distLabel = ctx.showDistance ? formatDistanceForService(service, ctx.cityOnly) : "";
        String popText = formatBookings(service.optLong("popularity", 0L));
        String priceAndDuration = String.format(Locale.ROOT, "%.2f €", service.optDouble("price"))
                + " • " + formatDuration(service.optInt("durationMinutes"))
                + (service.isNull("averageRating") ? "" : " • ★ " + String.format(Locale.ROOT, "%.1f", service.optDouble("averageRating")))
                + "\n📋 " + popText
                + (distLabel.isEmpty() ? "" : " • " + distLabel);
        Screens.heroCard(page, "🐾 " + serviceTypeLabel(service.optString("serviceType", "Paslauga")),
                service.optString("name"), priceAndDuration);

        if (!active) {
            Screens.badge(page, "⏸ Ši paslauga šiuo metu laikinai neteikiama",
                    Screens.SURFACE_AMBER, Screens.TEXT_AMBER);
        }

        LinearLayout infoCard = Screens.card(page);
        Screens.sectionTitle(infoCard, "APRAŠYMAS IR SĄLYGOS");
        String companyName = safeText(service, "companyName");
        if (!companyName.isEmpty()) {
            Screens.infoRow(infoCard, "Įmonė", companyName, true);
        }
        Screens.infoRow(infoCard, "Paslaugos tipas",
                serviceTypeLabel(service.optString("serviceType", "Paslauga")), true);
        String placeText = formatPlace(service);
        if (!placeText.isEmpty()) {
            Screens.infoRow(infoCard, "Miestas ir adresas", placeText, true);
        }
        Screens.infoRow(infoCard, "Užsakymų skaičius", popText, true);
        if (!ctx.checkedAvailability.isEmpty()) {
            Screens.infoRow(infoCard, "Patikrintas laisvas laikas", "✅ " + ctx.checkedAvailability, true);
        }
        if (!distLabel.isEmpty()) {
            String detailDist = "Jūsų mieste".equals(distLabel)
                    ? "Jūsų mieste (tiksliam atstumui įveskite gatvės adresą)"
                    : distLabel;
            Screens.infoRow(infoCard, "Atstumas", detailDist, true);
        }
        Screens.infoRow(infoCard, "Aprašymas", safeText(service, "description"), true);
        Screens.infoRow(infoCard, "Tinkami gyvūnai", joinTranslatedArray(service.optJSONArray("allowedSpecies"), true), true);
        Screens.infoRow(infoCard, "Gyvūnų dydžiai", joinTranslatedArray(service.optJSONArray("allowedSizes"), false), true);
        Screens.infoRow(infoCard, "Teikimo vieta", locationTypeLabel(service.optString("locationType", "Nenurodyta")), false);

        if (host.client() && active) Screens.button(page, "Rezervuoti", v -> booking(service, null));
        Screens.secondaryButton(page, "💬 Įmonės komentarai", v -> host.openComments(service.optInt("companyId")));
    }

    void booking(JSONObject service, JSONObject existing) {
        int serviceId = service.optInt("id");
        host.screen("booking", service.toString(), existing == null ? "" : existing.toString(),
                existing == null ? "Nauja rezervacija" : "Keisti rezervaciją");
        LinearLayout page = host.page();
        WorkspaceActivity.ScreenState bookingScreen = host.currentScreen();
        Screens.heroCard(page, existing == null ? "📅 Rezervacija" : "📅 Laiko keitimas",
                service.optString("name"),
                String.format(Locale.ROOT, "%.2f € • %s", service.optDouble("price"),
                        formatDuration(service.optInt("durationMinutes"))));

        LinearLayout upcomingContainer = new LinearLayout(host);
        upcomingContainer.setOrientation(LinearLayout.VERTICAL);
        page.addView(upcomingContainer);

        LinearLayout slotsContainer = new LinearLayout(host);
        slotsContainer.setOrientation(LinearLayout.VERTICAL);

        final LocalDate[] nearestAvailableDate = {null};
        final String[] nearestAvailableFirstTime = {null};
        final int[] slotsReqSeq = {0};
        final boolean[] pickingPet = {false};

        final java.util.function.Consumer<String>[] loadSlots = new java.util.function.Consumer[1];
        loadSlots[0] = date -> {
            final int mySeq = ++slotsReqSeq[0];
            slotsContainer.removeAllViews();
            Screens.sectionTitle(slotsContainer, "LAISVI LAIKAI: " + formatDateWithWeekday(date));
            Screens.loading(slotsContainer, "Tikrinamas užimtumas...");
            host.list("/api/services/" + serviceId + "/slots?date=" + date, slots -> {
                if (mySeq != slotsReqSeq[0] || host.currentScreen() != bookingScreen) return;
                slotsContainer.removeAllViews();
                Screens.sectionTitle(slotsContainer, "LAISVI LAIKAI: " + formatDateWithWeekday(date));
                if (slots.length() == 0) {
                    LinearLayout empty = Screens.card(slotsContainer);
                    Screens.label(empty, "Šią dieną laisvų laikų nėra (nedarbo diena arba visi laikai užimti).", false);
                    host.api().list("/api/services/" + serviceId + "/available-dates?from=" + host.encode(date) + "&limit=1",
                            (nextDates, err) -> {
                                if (mySeq != slotsReqSeq[0] || host.currentScreen() != bookingScreen) return;
                                JSONObject next = (err == null && nextDates != null && nextDates.length() > 0)
                                        ? nextDates.optJSONObject(0) : null;
                                if (next != null) {
                                    String nextDate = next.optString("date", "");
                                    String nextTime = shortTime(next.optString("firstTime", ""));
                                    if (!nextDate.isEmpty()) {
                                        Screens.label(empty, "Artimiausia laisva diena: "
                                                + formatDateWithWeekday(nextDate)
                                                + (nextTime.isEmpty() ? "" : ", nuo " + nextTime), true);
                                        Screens.button(empty, "Rodyti laikus (" + nextDate + ")",
                                                b -> loadSlots[0].accept(nextDate));
                                    }
                                } else if (nearestAvailableDate[0] != null) {
                                    String fallbackDate = nearestAvailableDate[0].toString();
                                    String fallbackTime = nearestAvailableFirstTime[0] == null ? "" : nearestAvailableFirstTime[0];
                                    Screens.label(empty, "Artimiausia laisva diena: "
                                            + formatDateWithWeekday(fallbackDate)
                                            + (fallbackTime.isEmpty() ? "" : ", nuo " + fallbackTime), true);
                                    Screens.button(empty, "Rodyti laikus (" + fallbackDate + ")",
                                            b -> loadSlots[0].accept(fallbackDate));
                                }
                            });
                    return;
                }
                for (int i = 0; i < slots.length(); i++) {
                    JSONObject slot = slots.optJSONObject(i);
                    if (slot == null) continue;
                    String timeTitle = shortTime(slot.optString("time"));
                    String employeeSub = "Prižiūrėtojas: " + Screens.str(slot, "employeeName", "#" + slot.optInt("employeeId"));
                    Screens.menuCard(slotsContainer, "🕒", timeTitle, employeeSub,
                            click -> selectPetAndBook(service, existing, date, slot, pickingPet));
                }
            });
        };

        Screens.secondaryButton(page, "📅 Pasirinkti kitą dieną iš kalendoriaus",
                v -> host.chooseDate(nearestAvailableDate[0], date -> loadSlots[0].accept(date)));
        page.addView(slotsContainer);

        Screens.sectionTitle(upcomingContainer, "ARTIMIAUSIOS LAISVOS DIENOS");
        Screens.loading(upcomingContainer, "Ieškoma artimiausių laisvų dienų...");
        host.api().list("/api/services/" + serviceId + "/available-dates?limit=5", (dates, err) -> {
            if (host.currentScreen() != bookingScreen) return;
            upcomingContainer.removeAllViews();
            Screens.sectionTitle(upcomingContainer, "ARTIMIAUSIOS LAISVOS DIENOS");
            if (err != null || dates == null || dates.length() == 0) {
                LinearLayout empty = Screens.card(upcomingContainer);
                Screens.label(empty, "Artimiausiu metu laisvų laikų šiai paslaugai nerasta.", false);
                return;
            }
            for (int i = 0; i < dates.length(); i++) {
                JSONObject item = dates.optJSONObject(i);
                if (item == null) continue;
                String d = item.optString("date", "");
                if (d.isEmpty()) continue;
                String firstTime = shortTime(item.optString("firstTime", ""));
                int count = item.optInt("slotCount", 0);
                if (i == 0) {
                    try { nearestAvailableDate[0] = LocalDate.parse(d); } catch (Exception ignored) {}
                    nearestAvailableFirstTime[0] = firstTime;
                }
                String title = formatDateWithWeekday(d);
                String sub = (firstTime.isEmpty() ? "" : "Laisva nuo " + firstTime + " • ") + formatSlotCount(count);
                Screens.menuCard(upcomingContainer, "📅", title, sub, click -> loadSlots[0].accept(d));
            }
            String autoDate = null;
            if (!activeSearchContext.checkedAvailability.isEmpty() && activeSearchContext.checkedAvailability.length() >= 10) {
                autoDate = activeSearchContext.checkedAvailability.substring(0, 10);
            } else if (nearestAvailableDate[0] != null) {
                autoDate = nearestAvailableDate[0].toString();
            }
            if (autoDate != null) {
                loadSlots[0].accept(autoDate);
            }
        });
    }

    private static final String[] WEEKDAY_NAMES = {
            "Pirmadienis", "Antradienis", "Trečiadienis", "Ketvirtadienis",
            "Penktadienis", "Šeštadienis", "Sekmadienis"
    };

    private static String formatDateWithWeekday(String isoDate) {
        try {
            LocalDate d = LocalDate.parse(isoDate);
            String dayName = WEEKDAY_NAMES[d.getDayOfWeek().getValue() - 1];
            return isoDate + " (" + dayName + ")";
        } catch (Exception e) {
            return isoDate;
        }
    }

    private static String formatSlotCount(int count) {
        int mod100 = Math.abs(count) % 100;
        int mod10 = Math.abs(count) % 10;
        if (mod100 >= 11 && mod100 <= 19) return count + " laisvų laikų";
        if (mod10 == 1) return count + " laisvas laikas";
        if (mod10 >= 2 && mod10 <= 9) return count + " laisvi laikai";
        return count + " laisvų laikų";
    }

    private static boolean jsonArrayAllows(JSONArray allowed, String value) {
        if (allowed == null || allowed.length() == 0 || value == null || value.isEmpty()) return true;
        for (int i = 0; i < allowed.length(); i++) {
            if (value.equalsIgnoreCase(allowed.optString(i, "").trim())) return true;
        }
        return false;
    }

    private void selectPetAndBook(JSONObject service, JSONObject existing, String date, JSONObject slot, boolean[] pickingPet) {
        if (pickingPet[0]) return;
        pickingPet[0] = true;
        WorkspaceActivity.ScreenState bookingScreen = host.currentScreen();
        host.api().list("/api/pets", (pets, error) -> {
            pickingPet[0] = false;
            if (host.currentScreen() != bookingScreen) return;
            if (error != null) {
                host.fail(error);
                return;
            }
            if (pets.length() == 0) {
                Screens.notice(host, "Pirmiausia pridėkite augintinį");
                return;
            }
            JSONArray allowedSpecies = service.optJSONArray("allowedSpecies");
            JSONArray allowedSizes = service.optJSONArray("allowedSizes");
            String[] labels = new String[pets.length()];
            for (int i = 0; i < pets.length(); i++) {
                JSONObject p = pets.optJSONObject(i);
                boolean ok = jsonArrayAllows(allowedSpecies, p.optString("species"))
                        && jsonArrayAllows(allowedSizes, p.optString("size"));
                labels[i] = Screens.str(p, "name") + (ok ? "" : " (netinka pagal rūšį/dydį)");
            }
            new AlertDialog.Builder(host)
                    .setTitle("Pasirinkite augintinį")
                    .setItems(labels, (d, which) -> {
                        JSONObject chosenPet = pets.optJSONObject(which);
                        if (!jsonArrayAllows(allowedSpecies, chosenPet.optString("species"))
                                || !jsonArrayAllows(allowedSizes, chosenPet.optString("size"))) {
                            Screens.notice(host, "Ši paslauga netinka pasirinktam augintiniui (rūšis arba dydis neatitinka sąlygų)");
                            return;
                        }
                        int petId = chosenPet.optInt("id");
                        JSONObject body = Api.json("date", date, "time", slot.optString("time"), "petId", petId,
                                "serviceId", service.optInt("id"), "employeeId", slot.optInt("employeeId"));
                        host.changed(existing == null ? "POST" : "PUT",
                                existing == null ? "/api/reservations" : "/api/reservations/" + existing.optInt("id"),
                                body, host::openReservations);
                    })
                    .show();
        });
    }
}
