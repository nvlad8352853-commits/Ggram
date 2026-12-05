package org.telegram.ui;

import android.app.Activity;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.MessagesController;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.utils.proxy.ProxySettings;

import java.io.File;
import java.io.FileWriter;

public class VlessServerActivity extends Activity {
    private static Process xrayProcess;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 80, 48, 48);

        TextView title = new TextView(this);
        title.setText("Ggram — Свой VLESS-Reality сервер");
        title.setTextSize(20);
        layout.addView(title);

        EditText input = new EditText(this);
        input.setHint("Вставь vless://uuid@ip:443?...");
        SharedPreferences prefs = getSharedPreferences("ggram_vless", MODE_PRIVATE);
        input.setText(prefs.getString("vless_uri", ""));
        layout.addView(input);

        Button btnConnect = new Button(this);
        btnConnect.setText("Подключить сервер");
        btnConnect.setOnClickListener(v -> {
            String uriStr = input.getText().toString().trim();
            if (!uriStr.startsWith("vless://")) {
                Toast.makeText(this, "Ссылка должна начинаться с vless://", Toast.LENGTH_SHORT).show();
                return;
            }
            prefs.edit().putString("vless_uri", uriStr).apply();
            startXrayAndProxy(uriStr);
        });
        layout.addView(btnConnect);

        Button btnDisconnect = new Button(this);
        btnDisconnect.setText("Отключить");
        btnDisconnect.setOnClickListener(v -> stopXrayAndProxy());
        layout.addView(btnDisconnect);

        setContentView(layout);
    }

    private void startXrayAndProxy(String uriStr) {
        try {
            if (xrayProcess != null) xrayProcess.destroy();
            Uri uri = Uri.parse(uriStr);
            String uuid = uri.getUserInfo();
            String host = uri.getHost();
            int port = uri.getPort() == -1 ? 443 : uri.getPort();
            String sni = uri.getQueryParameter("sni") != null ? uri.getQueryParameter("sni") : "";
            String pbk = uri.getQueryParameter("pbk") != null ? uri.getQueryParameter("pbk") : "";
            String sid = uri.getQueryParameter("sid") != null ? uri.getQueryParameter("sid") : "";
            String fp = uri.getQueryParameter("fp") != null ? uri.getQueryParameter("fp") : "chrome";
            String flow = uri.getQueryParameter("flow") != null ? uri.getQueryParameter("flow") : "";

            String config = "{\n" +
                "  \"inbounds\": [{\"port\": 10808, \"listen\": \"127.0.0.1\", \"protocol\": \"socks\", \"settings\": {\"udp\": true}}],\n" +
                "  \"outbounds\": [{\n" +
                "    \"protocol\": \"vless\",\n" +
                "    \"settings\": {\"vnext\": [{\"address\": \"" + host + "\", \"port\": " + port + ", \"users\": [{\"id\": \"" + uuid + "\", \"encryption\": \"none\", \"flow\": \"" + flow + "\"}]}]},\n" +
                "    \"streamSettings\": {\n" +
                "      \"network\": \"tcp\", \"security\": \"reality\",\n" +
                "      \"realitySettings\": {\"show\": false, \"fingerprint\": \"" + fp + "\", \"serverName\": \"" + sni + "\", \"publicKey\": \"" + pbk + "\", \"shortId\": \"" + sid + "\", \"spiderX\": \"/\"}\n" +
                "    }\n" +
                "  }]\n" +
                "}";

            File cfgFile = new File(getFilesDir(), "xray_config.json");
            try (FileWriter fw = new FileWriter(cfgFile)) { fw.write(config); }

            String xrayBin = getApplicationInfo().nativeLibraryDir + "/libxray.so";
            xrayProcess = new ProcessBuilder(xrayBin, "run", "-c", cfgFile.getAbsolutePath()).start();

            MessagesController.getGlobalMainSettings().edit()
                .putBoolean("proxy_enabled", true)
                .putString("proxy_ip", "127.0.0.1")
                .putInt("proxy_port", 10808)
                .apply();
            ConnectionsManager.setProxySettings(true, ProxySettings.builder().setType(ProxySettings.Type.SOCKS5).setAddress("127.0.0.1").setPort(10808).build());
            Toast.makeText(this, "VLESS-сервер запущен (127.0.0.1:10808)", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Ошибка: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void stopXrayAndProxy() {
        if (xrayProcess != null) {
            xrayProcess.destroy();
            xrayProcess = null;
        }
        MessagesController.getGlobalMainSettings().edit().putBoolean("proxy_enabled", false).apply();
        ConnectionsManager.setProxySettings(false, ProxySettings.EMPTY);
        Toast.makeText(this, "Сервер отключён", Toast.LENGTH_SHORT).show();
    }
}
