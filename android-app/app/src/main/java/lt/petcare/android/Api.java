package lt.petcare.android;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.net.Uri;
import android.util.LruCache;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.lang.ref.WeakReference;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Small HTTP client shared by all Android screens. API errors reach the UI instead of disappearing. */
public final class Api {
    private static final ExecutorService IO = Executors.newFixedThreadPool(3);
    private static final LruCache<String, Bitmap> BITMAP_CACHE = new LruCache<String, Bitmap>(8 * 1024 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };
    private static volatile Handler mainHandler;
    private static final String DEFAULT_URL = "http://10.0.2.2:8080";
    private final SharedPreferences prefs;
    private final WeakReference<Activity> activity;
    public interface Result { void done(JSONObject value, Exception error); }
    public interface ListResult { void done(JSONArray value, Exception error); }
    public interface BytesResult { void done(byte[] value, Exception error); }
    public interface BitmapResult { void done(Bitmap value, Exception error); }

    public Api(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences("petcare_session", Context.MODE_PRIVATE);
        activity = new WeakReference<>(context instanceof Activity ? (Activity) context : null);
    }
    private static Handler main() {
        Handler h = mainHandler;
        if (h == null) {
            h = new Handler(Looper.getMainLooper());
            mainHandler = h;
        }
        return h;
    }
    private void post(Runnable action) {
        main().post(() -> {
            Activity owner = activity.get();
            if (owner == null || (!owner.isFinishing() && !owner.isDestroyed())) action.run();
        });
    }
    public static boolean isMobileRoleAllowed(String role) {
        return "CLIENT".equals(role) || "EMPLOYEE".equals(role);
    }
    public static boolean isAllowedServerUrl(String raw) {
        if (raw == null) return false;
        String trimmed = raw.trim().replaceAll("/+$", "");
        try {
            URL parsed = new URL(trimmed);
            String protocol = parsed.getProtocol();
            String host = parsed.getHost();
            if (host == null || host.isEmpty()) return false;
            if ("https".equalsIgnoreCase(protocol)) return true;
            if (!"http".equalsIgnoreCase(protocol)) return false;
            String lower = host.toLowerCase(java.util.Locale.ROOT);
            if ("10.0.2.2".equals(lower) || "127.0.0.1".equals(lower) || "localhost".equals(lower)) return true;
            if (lower.startsWith("192.168.") || lower.startsWith("10.")) return true;
            if (lower.matches("^172\\.(1[6-9]|2[0-9]|3[0-1])\\..*")) return true;
            return false;
        } catch (Exception e) {
            return false;
        }
    }
    public String baseUrl() { return prefs.getString("base_url", DEFAULT_URL); }
    public void baseUrl(String value) {
        if (!isAllowedServerUrl(value)) {
            throw new IllegalArgumentException("Serverio adresas turi būti HTTPS arba vietinis tinklo adresas (pvz., http://10.0.2.2:8080)");
        }
        String server = value.trim().replaceAll("/+$", "");
        SharedPreferences.Editor edit = prefs.edit().putString("base_url", server);
        if (!server.equals(baseUrl())) edit.remove("token");
        edit.apply();
    }
    public String token() { return prefs.getString("token", ""); }
    public void token(String value) { prefs.edit().putString("token", value).apply(); }
    public void clear() {
        prefs.edit().remove("token").apply();
        BITMAP_CACHE.evictAll();
    }

    /** Best-effort server logout for a specific token without storing it in SharedPreferences. */
    public void revokeToken(String rawToken) {
        if (rawToken == null || rawToken.isEmpty()) return;
        IO.execute(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(baseUrl() + "/api/auth/logout").openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);
                connection.setRequestProperty("Authorization", "Bearer " + rawToken);
                connection.getResponseCode();
            } catch (Exception ignored) {
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    public void object(String method, String path, JSONObject body, Result result) {
        IO.execute(() -> {
            JSONObject value = null; Exception error = null;
            try { value = new JSONObject(request(method, path, body)); }
            catch (Exception e) { error = e; }
            JSONObject answer = value; Exception failure = error;
            post(() -> result.done(answer, failure));
        });
    }
    public void list(String path, ListResult result) {
        IO.execute(() -> {
            JSONArray value = null; Exception error = null;
            try { value = new JSONArray(request("GET", path, null)); }
            catch (Exception e) { error = e; }
            JSONArray answer = value; Exception failure = error;
            post(() -> result.done(answer, failure));
        });
    }
    public void action(String method, String path, JSONObject body, Result result) {
        IO.execute(() -> {
            Exception error = null;
            try { request(method, path, body); } catch (Exception e) { error = e; }
            Exception failure = error;
            post(() -> result.done(new JSONObject(), failure));
        });
    }
    public void upload(Context context, String path, Uri file, Result result) {
        IO.execute(() -> {
            JSONObject value = null; Exception error = null;
            HttpURLConnection connection = null;
            try {
                UploadPayload payload = prepareUploadPhoto(context, file);
                String boundary = "PetCareUpload" + System.currentTimeMillis();
                connection = (HttpURLConnection) new URL(baseUrl() + path).openConnection();
                connection.setRequestMethod("POST"); connection.setDoOutput(true);
                connection.setConnectTimeout(10000); connection.setReadTimeout(20000);
                connection.setRequestProperty("Authorization","Bearer " + token());
                connection.setRequestProperty("Content-Type","multipart/form-data; boundary=" + boundary);
                try (OutputStream out = connection.getOutputStream()) {
                    out.write(("--"+boundary+"\r\nContent-Disposition: form-data; name=\"file\"; filename=\""+payload.filename+"\"\r\nContent-Type: "+payload.mime+"\r\n\r\n").getBytes(StandardCharsets.UTF_8));
                    out.write(payload.bytes); out.write(("\r\n--"+boundary+"--\r\n").getBytes(StandardCharsets.UTF_8));
                }
                int code = connection.getResponseCode();
                InputStream stream = code >= 400 ? connection.getErrorStream() : connection.getInputStream();
                ByteArrayOutputStream response = new ByteArrayOutputStream();
                if (stream != null) try (InputStream in = stream) { byte[] block=new byte[4096]; int n; while((n=in.read(block))!=-1)response.write(block,0,n); }
                String body = response.toString(StandardCharsets.UTF_8.name());
                if (code >= 400) throw new Exception(errorMessage(code, body));
                value = new JSONObject(body);
            } catch (Exception e) { error = e; }
            finally { if (connection != null) connection.disconnect(); }
            JSONObject answer=value; Exception failure=error; post(() -> result.done(answer,failure));
        });
    }

    private static final class UploadPayload {
        final byte[] bytes;
        final String mime;
        final String filename;
        UploadPayload(byte[] bytes, String mime, String filename) {
            this.bytes = bytes; this.mime = mime; this.filename = filename;
        }
    }

    /** Accepts JPG/PNG/WEBP/HEIC and downscales/compresses large phone photos into a valid <=5MB JPEG. */
    private static UploadPayload prepareUploadPhoto(Context context, Uri file) throws Exception {
        String mime = context.getContentResolver().getType(file);
        if (mime == null && file.getPath() != null) {
            String lower = file.getPath().toLowerCase(java.util.Locale.ROOT);
            if (lower.endsWith(".png")) mime = "image/png";
            else if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) mime = "image/jpeg";
        }
        boolean nativeSupported = "image/jpeg".equals(mime) || "image/png".equals(mime);
        if (nativeSupported) {
            byte[] smallRaw = readUpTo(context, file, 1_000_000);
            if (smallRaw != null && smallRaw.length > 0) {
                return new UploadPayload(smallRaw, mime, "image/png".equals(mime) ? "photo.png" : "photo.jpg");
            }
        }
        Bitmap bitmap = decodeScaledBitmap(context, file, 1600);
        if (bitmap == null) {
            throw new Exception("Pasirinkite galiojančią nuotrauką (JPG, PNG, WEBP arba HEIC).");
        }
        try {
            ByteArrayOutputStream jpeg = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, jpeg);
            if (jpeg.size() > 4_500_000) {
                jpeg.reset();
                bitmap.compress(Bitmap.CompressFormat.JPEG, 70, jpeg);
            }
            byte[] out = jpeg.toByteArray();
            if (out.length == 0 || out.length > 5_000_000) {
                throw new Exception("Nuotrauka turi būti iki 5 MB.");
            }
            return new UploadPayload(out, "image/jpeg", "photo.jpg");
        } finally {
            bitmap.recycle();
        }
    }

    private static byte[] readUpTo(Context context, Uri file, int maxBytes) throws Exception {
        try (InputStream input = context.getContentResolver().openInputStream(file)) {
            if (input == null) throw new Exception("Nepavyko atidaryti nuotraukos.");
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] block = new byte[4096];
            int count;
            while ((count = input.read(block)) != -1) {
                bytes.write(block, 0, count);
                if (bytes.size() > maxBytes) return null;
            }
            return bytes.toByteArray();
        }
    }

    private static Bitmap decodeScaledBitmap(Context context, Uri file, int maxDimensionPx) throws Exception {
        if (Build.VERSION.SDK_INT >= 28) {
            ImageDecoder.Source source = ImageDecoder.createSource(context.getContentResolver(), file);
            return ImageDecoder.decodeBitmap(source, (decoder, info, src) -> {
                int w = info.getSize().getWidth();
                int h = info.getSize().getHeight();
                int largest = Math.max(w, h);
                if (largest > maxDimensionPx && w > 0 && h > 0) {
                    float scale = (float) maxDimensionPx / largest;
                    decoder.setTargetSize(Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(h * scale)));
                }
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            });
        }
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(file)) {
            if (in == null) throw new Exception("Nepavyko atidaryti nuotraukos.");
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int sample = 1;
        while (bounds.outWidth / sample > maxDimensionPx || bounds.outHeight / sample > maxDimensionPx) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        try (InputStream in = context.getContentResolver().openInputStream(file)) {
            if (in == null) throw new Exception("Nepavyko atidaryti nuotraukos.");
            return BitmapFactory.decodeStream(in, null, opts);
        }
    }
    public void bytes(String path, BytesResult result) {
        IO.execute(() -> {
            byte[] value = null; Exception error = null;
            try { value = fetchBytes(path); }
            catch (Exception exception) { error = exception; }
            byte[] answer = value; Exception failure = error;
            post(() -> result.done(answer, failure));
        });
    }

    /** Downloads and downsamples a bitmap off the UI thread with in-memory LRU caching. */
    public void bitmap(String path, int maxDimensionPx, BitmapResult result) {
        String cacheKey = path + "@" + maxDimensionPx;
        Bitmap cached = BITMAP_CACHE.get(cacheKey);
        if (cached != null && !cached.isRecycled()) {
            post(() -> result.done(cached, null));
            return;
        }
        IO.execute(() -> {
            Bitmap value = null; Exception error = null;
            try {
                byte[] data = fetchBytes(path);
                BitmapFactory.Options bounds = new BitmapFactory.Options();
                bounds.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(data, 0, data.length, bounds);
                int sample = 1;
                while (bounds.outWidth / sample > maxDimensionPx || bounds.outHeight / sample > maxDimensionPx) {
                    sample *= 2;
                }
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inSampleSize = sample;
                value = BitmapFactory.decodeByteArray(data, 0, data.length, options);
                if (value != null) BITMAP_CACHE.put(cacheKey, value);
            } catch (Exception exception) { error = exception; }
            Bitmap answer = value; Exception failure = error;
            post(() -> result.done(answer, failure));
        });
    }

    private byte[] fetchBytes(String path) throws Exception {
        HttpURLConnection connection = null;
        try {
            boolean local = path.startsWith("/api/");
            if (!local && !path.startsWith("https://") && !path.startsWith("http://"))
                throw new Exception("Netinkama nuotraukos nuoroda.");
            connection = (HttpURLConnection) new URL(local ? baseUrl() + path : path).openConnection();
            connection.setConnectTimeout(10000); connection.setReadTimeout(15000);
            if (local) connection.setRequestProperty("Authorization", "Bearer " + token());
            int status = connection.getResponseCode();
            try (InputStream input = status >= 400 ? connection.getErrorStream() : connection.getInputStream()) {
                if (input == null) throw new Exception("Nuotraukos nepavyko atidaryti.");
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                byte[] chunk = new byte[4096]; int count;
                while ((count = input.read(chunk)) != -1) {
                    buffer.write(chunk, 0, count);
                    if (buffer.size() > 5_000_000) throw new Exception("Nuotrauka didesnė nei 5 MB.");
                }
                if (status >= 400) throw new Exception(errorMessage(status, buffer.toString(StandardCharsets.UTF_8.name())));
                return buffer.toByteArray();
            }
        } finally {
            if (connection != null) connection.disconnect();
        }
    }
    private static String errorMessage(int status, String response) {
        try {
            JSONObject obj = new JSONObject(response);
            for (String key : new String[]{"detail", "message", "error"}) {
                String message = obj.optString(key);
                if (!message.isBlank()) return "HTTP " + status + ": " + message;
            }
        } catch (Exception ignored) { }
        return "HTTP " + status + ": " + response;
    }
    private String request(String method, String path, JSONObject body) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(baseUrl() + path).openConnection();
        try {
            connection.setRequestMethod(method);
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(15000);
            connection.setRequestProperty("Accept", "application/json");
            if (!token().isEmpty()) connection.setRequestProperty("Authorization", "Bearer " + token());
            if (body != null) {
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                try (OutputStream out = connection.getOutputStream()) { out.write(body.toString().getBytes(StandardCharsets.UTF_8)); }
            }
            int status = connection.getResponseCode();
            InputStream input = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            if (input != null) try (InputStream stream = input) { byte[] buffer = new byte[4096]; int n; while ((n = stream.read(buffer)) != -1) out.write(buffer, 0, n); }
            String response = out.toString(StandardCharsets.UTF_8.name());
            if (status >= 400) throw new Exception(errorMessage(status, response));
            return response.isEmpty() ? "{}" : response;
        } finally { connection.disconnect(); }
    }
    public static JSONObject json(Object... pairs) {
        JSONObject object = new JSONObject();
        try { for (int i = 0; i < pairs.length; i += 2) object.put((String) pairs[i], pairs[i+1]); }
        catch (Exception ignored) { }
        return object;
    }
}
