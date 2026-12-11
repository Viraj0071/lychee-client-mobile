package git.artdeell.mojo;

import android.app.Activity;
import android.util.Log;

import androidx.appcompat.app.AlertDialog;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Checks Lychee Client Mobile OTA manifest (with GitHub Releases fallback) once per launch
 * and offers a non-blocking update prompt when a newer APK version is published.
 */
public final class OtaUpdateChecker {
    private static final String TAG = "LycheeMobileOTA";
    private static final String MANIFEST_URL = "https://client.lycheemc.fun/ota/manifest.json";
    private static final String GITHUB_RELEASE_URL = "https://api.github.com/repos/Viraj0071/lychee-client-mobile/releases/latest";
    private static final AtomicBoolean sChecked = new AtomicBoolean(false);

    private OtaUpdateChecker() {}

    public static void checkAsync(Activity activity) {
        if (activity == null || !sChecked.compareAndSet(false, true)) {
            return;
        }
        final WeakReference<Activity> ref = new WeakReference<>(activity);
        MojoApplication.sExecutorService.execute(() -> {
            try {
                UpdateInfo info = fetchUpdateInfo();
                if (info == null || info.downloadUrl == null || info.downloadUrl.isEmpty()) {
                    return;
                }
                if (info.versionCode <= BuildConfig.VERSION_CODE) {
                    return;
                }
                Tools.runOnUiThread(() -> {
                    Activity act = ref.get();
                    if (act == null || act.isFinishing() || act.isDestroyed()) {
                        return;
                    }
                    StringBuilder msg = new StringBuilder("A new Lychee Client Mobile update (")
                            .append(info.versionName != null && !info.versionName.isEmpty() ? info.versionName : "vNext")
                            .append(") is available.");
                    if (info.notes != null && !info.notes.isEmpty()) {
                        msg.append("\n\n").append(info.notes);
                    }
                    new AlertDialog.Builder(act)
                            .setTitle("Lychee Client Update")
                            .setMessage(msg.toString())
                            .setPositiveButton("Update Now", (d, w) -> Tools.openURL(act, info.downloadUrl))
                            .setNegativeButton(android.R.string.cancel, null)
                            .show();
                });
            } catch (Throwable t) {
                Log.d(TAG, "OTA check skipped: " + t.getMessage());
            }
        });
    }

    private static UpdateInfo fetchUpdateInfo() {
        UpdateInfo fromManifest = tryManifest();
        if (fromManifest != null) {
            return fromManifest;
        }
        return tryGitHubRelease();
    }

    private static UpdateInfo tryManifest() {
        try {
            String raw = httpGet(MANIFEST_URL + "?t=" + System.currentTimeMillis());
            JSONObject root = new JSONObject(raw);
            JSONObject mobile = root.optJSONObject("mobile");
            if (mobile == null) {
                return null;
            }
            int code = mobile.optInt("versionCode", 0);
            String name = mobile.optString("versionName", "");
            String notes = mobile.optString("notes", "");
            boolean noRuntime = BuildConfig.FLAVOR != null && BuildConfig.FLAVOR.toLowerCase().contains("noruntime");
            String url = noRuntime
                    ? mobile.optString("noRuntimeApkUrl", mobile.optString("apkUrl", ""))
                    : mobile.optString("apkUrl", "");
            if (code <= 0 || url.isEmpty()) {
                return null;
            }
            return new UpdateInfo(code, name, notes, url);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static UpdateInfo tryGitHubRelease() {
        try {
            String raw = httpGet(GITHUB_RELEASE_URL);
            JSONObject rel = new JSONObject(raw);
            int code = rel.optInt("id", 0) > 0 ? parseVersionCodeFromBody(rel.optString("body", ""), rel.optString("tag_name", "")) : 0;
            if (code <= 0) {
                return null;
            }
            String tagName = rel.optString("tag_name", "");
            String notes = rel.optString("body", "");
            boolean noRuntime = BuildConfig.FLAVOR != null && BuildConfig.FLAVOR.toLowerCase().contains("noruntime");
            String targetAsset = noRuntime ? "Lychee-Client-Mobile-NoRuntime.apk" : "Lychee-Client-Mobile.apk";
            JSONArray assets = rel.optJSONArray("assets");
            String downloadUrl = null;
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject asset = assets.optJSONObject(i);
                    if (asset != null && targetAsset.equalsIgnoreCase(asset.optString("name"))) {
                        downloadUrl = asset.optString("browser_download_url", null);
                        break;
                    }
                }
            }
            return downloadUrl != null ? new UpdateInfo(code, tagName, notes, downloadUrl) : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static int parseVersionCodeFromBody(String body, String tag) {
        if (tag != null && tag.startsWith("v")) {
            String[] parts = tag.substring(1).split("\\.");
            if (parts.length == 3) {
                try {
                    return Integer.parseInt(parts[2]);
                } catch (NumberFormatException ignored) {}
            }
        }
        return 0;
    }

    private static String httpGet(String urlStr) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setConnectTimeout(6000);
        conn.setReadTimeout(6000);
        conn.setRequestProperty("User-Agent", "LycheeClientMobile/" + BuildConfig.VERSION_NAME);
        int status = conn.getResponseCode();
        if (status < 200 || status >= 300) {
            throw new IllegalStateException("HTTP " + status);
        }
        try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
            return sb.toString();
        } finally {
            conn.disconnect();
        }
    }

    private static final class UpdateInfo {
        final int versionCode;
        final String versionName;
        final String notes;
        final String downloadUrl;

        UpdateInfo(int versionCode, String versionName, String notes, String downloadUrl) {
            this.versionCode = versionCode;
            this.versionName = versionName;
            this.notes = notes;
            this.downloadUrl = downloadUrl;
        }
    }
}
