package lt.petcare.android;

import android.content.SharedPreferences;

import lt.petcare.android.model.Company;
import lt.petcare.android.model.User;

import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

public class ExampleUnitTest {

    @Test
    public void serverUrlValidation_allowsHttpsAndLocalHttpOnly() {
        assertTrue(Api.isAllowedServerUrl("http://10.0.2.2:8080"));
        assertTrue(Api.isAllowedServerUrl("http://127.0.0.1:8080/"));
        assertTrue(Api.isAllowedServerUrl("http://localhost:8080"));
        assertTrue(Api.isAllowedServerUrl("http://192.168.1.201:8080"));
        assertTrue(Api.isAllowedServerUrl("http://172.16.5.10:8080"));
        assertTrue(Api.isAllowedServerUrl("https://api.petcare.lt"));

        assertFalse(Api.isAllowedServerUrl("http://remote-insecure-server.com:8080"));
        assertFalse(Api.isAllowedServerUrl("ftp://10.0.2.2:8080"));
        assertFalse(Api.isAllowedServerUrl("http://"));
        assertFalse(Api.isAllowedServerUrl(""));
        assertFalse(Api.isAllowedServerUrl(null));
    }

    @Test
    public void mobileRoleValidation_allowsOnlyClientAndEmployee() {
        assertTrue(Api.isMobileRoleAllowed("CLIENT"));
        assertTrue(Api.isMobileRoleAllowed("EMPLOYEE"));
        assertFalse(Api.isMobileRoleAllowed("ADMIN"));
        assertFalse(Api.isMobileRoleAllowed("COMPANY_OWNER"));
        assertFalse(Api.isMobileRoleAllowed(""));
        assertFalse(Api.isMobileRoleAllowed(null));
    }

    @Test
    public void companyModel_exposesExpectedProperties() {
        Company company = new Company(
                1,
                "Vilniaus gyvūnų priežiūra",
                "vilnius_care",
                "#1",
                "Vilnius • Gedimino pr. 1",
                "Profesionali šunų ir kačių priežiūra Vilniuje",
                "Vilnius",
                "Gedimino pr. 1"
        );
        assertEquals(1, company.getId());
        assertEquals("Vilniaus gyvūnų priežiūra", company.getName());
        assertEquals("vilnius_care", company.getUsername());
        assertEquals("#1", company.getCompanyCode());
        assertEquals("Vilnius • Gedimino pr. 1", company.getWebsite());
        assertEquals("Profesionali šunų ir kačių priežiūra Vilniuje", company.getDescription());
        assertEquals("Vilniaus gyvūnų priežiūra (Vilnius)", company.toString());
    }

    @Test
    public void userModel_computesFullNameAndInitials() {
        User user = new User(7, "paulius_klientas", "Paulius", "Kazlauskas",
                "paulius@petcare.lt", "+37061234567", "CLIENT", null, false);
        assertEquals("Paulius Kazlauskas", user.getFullName());
        assertEquals("PK", user.getInitials());

        User fallback = new User();
        fallback.setUsername("klientas");
        assertEquals("klientas", fallback.getFullName());
        assertEquals("K", fallback.getInitials());
    }

    @Test
    public void sessionManager_persistsUserWithoutPasswordAndHandlesInvalidJson() {
        InMemorySharedPreferences prefs = new InMemorySharedPreferences();
        SessionManager manager = new SessionManager(prefs);

        assertFalse(manager.isLoggedIn());
        assertNull(manager.getCurrentUser());

        String rawUserJson = "{\"id\":2,\"username\":\"klientas\",\"password\":\"slaptas123\","
                + "\"firstName\":\"Jonas\",\"lastName\":\"Jonaitis\",\"email\":\"jonas@petcare.lt\","
                + "\"phone\":\"+37060000001\",\"role\":\"CLIENT\",\"blocked\":false}";
        assertTrue(manager.saveUser(rawUserJson));
        assertTrue(manager.isLoggedIn());

        User saved = manager.getCurrentUser();
        assertNotNull(saved);
        assertEquals(2, saved.getId());
        assertEquals("klientas", saved.getUsername());
        assertEquals("CLIENT", saved.getRole());
        assertNull("Password must never be stored in SharedPreferences", saved.getPassword());
        assertFalse(prefs.getString("user", "").contains("slaptas123"));

        // Invalid JSON must be rejected without crashing
        assertFalse(manager.saveUser("{broken json"));
        assertFalse(manager.saveUser("{\"id\":0,\"username\":\"anon\"}"));

        manager.clearSession();
        assertFalse(manager.isLoggedIn());
        assertNull(manager.getCurrentUser());
    }

    @Test
    public void screensFormatDateTime_removesIsoTAndFormatsHumanReadable() {
        assertEquals("2026-11-27 16:52", Screens.formatDateTime("2026-11-27T16:52:45"));
        assertEquals("2026-11-27 09:05", Screens.formatDateTime("2026-11-27T09:05:12.456"));
        assertEquals("2026-12-02 10:00", Screens.formatDateTime("2026-12-02 10:00:00"));
        assertEquals("–", Screens.formatDateTime(null));
        assertEquals("–", Screens.formatDateTime(""));
        assertEquals("–", Screens.formatDateTime("null"));
        assertFalse(Screens.formatDateTime("2026-11-27T16:52:45").contains("T"));
    }

    @Test
    public void screensStr_handlesNullObjectGracefully() {
        assertEquals("", Screens.str(null, "anything"));
        assertEquals("Dar neįrašyta", Screens.str(null, "actions", "Dar neįrašyta"));
        assertTrue(Screens.friendlyError("HTTP 400: This service is not available for the selected pet species.")
                .contains("gyvūno rūšiai"));
        assertTrue(Screens.friendlyError("HTTP 400: Input too long (255 characters)").contains("per ilgas"));
    }

    @Test
    public void screensFriendlyError_translatesTechnicalHttpCodesToLithuanian() {
        assertFalse(Screens.friendlyError("HTTP 401: Unauthorized").contains("HTTP 401"));
        assertTrue(Screens.friendlyError("HTTP 401: Unauthorized").contains("slaptažodis"));
        assertTrue(Screens.friendlyError("HTTP 403: Forbidden").contains("Neturite teisių"));
        assertTrue(Screens.friendlyError("HTTP 404: Not Found").contains("nerasta"));
        assertTrue(Screens.friendlyError("HTTP 409: Username already exists").contains("užimtas"));
        assertTrue(Screens.friendlyError("HTTP 409: Duplicate review").contains("Atsiliepimą"));
        assertTrue(Screens.friendlyError("Failed to connect to /10.0.2.2:8080").contains("Nepavyko prisijungti"));
    }

    @Test
    public void petCareLabels_translatesEnumsAndFormatsScheduleBlocks() {
        assertEquals("Šuo", PetCareLabels.speciesLabel("DOG"));
        assertEquals("Mažas", PetCareLabels.sizeLabel("SMALL"));
        assertEquals("Vedžiojimas", PetCareLabels.serviceTypeLabel("walking"));
        assertEquals("Lauke", PetCareLabels.locationTypeLabel("OUTDOOR"));
        assertEquals("Patvirtinta", PetCareLabels.statusLabel("CONFIRMED"));
        assertEquals("Pirmadienis", PetCareLabels.dayName(1));
        assertEquals("10:30", PetCareLabels.shortTime("10:30:00"));
        assertTrue(PetCareLabels.formatVacationBlock("2026-12-10T00:00:00", "2026-12-12T23:59:00", "Atostogos")
                .contains("3 d."));
    }

    private static final class InMemorySharedPreferences implements SharedPreferences {
        private final Map<String, Object> store = new HashMap<>();

        @Override public Map<String, ?> getAll() { return new HashMap<>(store); }
        @Override public String getString(String key, String defValue) {
            Object v = store.get(key);
            return v instanceof String ? (String) v : defValue;
        }
        @Override @SuppressWarnings("unchecked")
        public Set<String> getStringSet(String key, Set<String> defValues) {
            Object v = store.get(key);
            return v instanceof Set ? (Set<String>) v : defValues;
        }
        @Override public int getInt(String key, int defValue) { return store.containsKey(key) ? (Integer) store.get(key) : defValue; }
        @Override public long getLong(String key, long defValue) { return store.containsKey(key) ? (Long) store.get(key) : defValue; }
        @Override public float getFloat(String key, float defValue) { return store.containsKey(key) ? (Float) store.get(key) : defValue; }
        @Override public boolean getBoolean(String key, boolean defValue) { return store.containsKey(key) ? (Boolean) store.get(key) : defValue; }
        @Override public boolean contains(String key) { return store.containsKey(key); }
        @Override public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {}
        @Override public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener listener) {}

        @Override
        public Editor edit() {
            return new Editor() {
                private final Map<String, Object> pending = new HashMap<>();
                private final Set<String> removals = new HashSet<>();
                private boolean clearAll;

                @Override public Editor putString(String key, String value) { pending.put(key, value); return this; }
                @Override public Editor putStringSet(String key, Set<String> values) { pending.put(key, values); return this; }
                @Override public Editor putInt(String key, int value) { pending.put(key, value); return this; }
                @Override public Editor putLong(String key, long value) { pending.put(key, value); return this; }
                @Override public Editor putFloat(String key, float value) { pending.put(key, value); return this; }
                @Override public Editor putBoolean(String key, boolean value) { pending.put(key, value); return this; }
                @Override public Editor remove(String key) { removals.add(key); return this; }
                @Override public Editor clear() { clearAll = true; return this; }
                @Override public boolean commit() { apply(); return true; }
                @Override public void apply() {
                    if (clearAll) store.clear();
                    for (String k : removals) store.remove(k);
                    store.putAll(pending);
                }
            };
        }
    }
}
