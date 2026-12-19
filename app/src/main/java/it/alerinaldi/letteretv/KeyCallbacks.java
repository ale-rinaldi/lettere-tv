package it.alerinaldi.letteretv;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.widget.Toast;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

final class KeyCallbacks {
    enum Method { POST, GET, PUT, DELETE }

    static final class Callback {
        final Method method;
        final URL url;

        Callback(Method method, String address) throws IOException, URISyntaxException {
            URI uri = new URI(address);
            if (!("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                    || uri.getHost() == null || uri.getRawUserInfo() != null || uri.getRawFragment() != null
                    || uri.getPort() > 65535) {
                throw new URISyntaxException("", "Expected an HTTP or HTTPS address");
            }
            this.method = method;
            this.url = uri.toURL();
        }
    }

    private static final ThreadPoolExecutor REQUESTS = new ThreadPoolExecutor(
            0, 1, 15, TimeUnit.SECONDS, new ArrayBlockingQueue<>(16));
    private final Context context;
    private final SharedPreferences preferences;

    KeyCallbacks(Context context) {
        this.context = context.getApplicationContext();
        preferences = context.getSharedPreferences("key_callbacks", Context.MODE_PRIVATE);
    }

    static String label(int keyCode) {
        if (keyCode == KeyEvent.KEYCODE_FORWARD_DEL) return "Del";
        if (keyCode == KeyEvent.KEYCODE_DEL) return "Backspace";
        return KeyEvent.keyCodeToString(keyCode).replace("KEYCODE_", "");
    }

    List<Integer> keys() {
        List<Integer> keys = new ArrayList<>();
        for (String id : preferences.getAll().keySet()) {
            try {
                keys.add(Integer.parseInt(id));
            } catch (NumberFormatException ignored) {
                // Ignore entries from an unknown preferences format.
            }
        }
        Collections.sort(keys);
        return keys;
    }

    Callback get(int key) {
        String stored = preferences.getString(Integer.toString(key), "");
        int separator = stored.indexOf('\n');
        if (separator <= 0) return null;
        try {
            return new Callback(Method.valueOf(stored.substring(0, separator)), stored.substring(separator + 1));
        } catch (IOException | URISyntaxException | IllegalArgumentException ignored) {
            return null;
        }
    }

    void save(int previousKey, int key, Callback callback) {
        SharedPreferences.Editor change = preferences.edit();
        if (previousKey != KeyEvent.KEYCODE_UNKNOWN) change.remove(Integer.toString(previousKey));
        change.putString(Integer.toString(key), callback.method.name() + "\n" + callback.url).apply();
    }

    void remove(int key) {
        preferences.edit().remove(Integer.toString(key)).apply();
    }

    void clear() {
        preferences.edit().clear().apply();
    }

    void trigger(int key) {
        Callback callback = get(key);
        if (callback == null) return;
        try {
            REQUESTS.execute(() -> send(callback));
        } catch (RejectedExecutionException ignored) {
            notifyFailure();
        }
    }

    private void send(Callback callback) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) callback.url.openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(3500);
            connection.setReadTimeout(3500);
            connection.setUseCaches(false);
            connection.setRequestMethod(callback.method.name());
            if (callback.method == Method.POST || callback.method == Method.PUT) {
                connection.setDoOutput(true);
                connection.setFixedLengthStreamingMode(0);
                connection.getOutputStream().close();
            }
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) notifyFailure();
        } catch (IOException | SecurityException ignored) {
            notifyFailure();
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private void notifyFailure() {
        new Handler(Looper.getMainLooper()).post(() ->
                Toast.makeText(context, "Azione HTTP non riuscita", Toast.LENGTH_SHORT).show());
    }
}
