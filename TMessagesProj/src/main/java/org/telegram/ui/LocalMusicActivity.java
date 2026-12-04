package org.telegram.ui;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import java.util.ArrayList;

public class LocalMusicActivity extends Activity {
    private MediaPlayer player;
    private ArrayList<String> titles = new ArrayList<>();
    private ArrayList<String> paths = new ArrayList<>();
    private TextView status;
    private int currentIdx = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#121212"));
        root.setPadding(32, 48, 32, 32);

        status = new TextView(this);
        status.setText("Ggram Локальная музыка");
        status.setTextColor(Color.WHITE);
        status.setTextSize(18);
        status.setPadding(0, 0, 0, 24);
        root.addView(status);

        LinearLayout controls = new LinearLayout(this);
        Button prev = new Button(this); prev.setText("⏮");
        Button play = new Button(this); play.setText("⏯ Пауза");
        Button next = new Button(this); next.setText("⏭");
        controls.addView(prev); controls.addView(play); controls.addView(next);
        root.addView(controls);

        ListView list = new ListView(this);
        root.addView(list);
        setContentView(root);

        prev.setOnClickListener(v -> { if (currentIdx > 0) playTrack(currentIdx - 1); });
        next.setOnClickListener(v -> { if (currentIdx + 1 < paths.size()) playTrack(currentIdx + 1); });
        play.setOnClickListener(v -> {
            if (player != null) {
                if (player.isPlaying()) player.pause(); else player.start();
            }
        });

        list.setOnItemClickListener((p, v, pos, id) -> playTrack(pos));

        String perm = Build.VERSION.SDK_INT >= 33 ? Manifest.permission.READ_MEDIA_AUDIO : Manifest.permission.READ_EXTERNAL_STORAGE;
        if (checkSelfPermission(perm) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{perm}, 101);
        } else {
            loadAudio(list);
        }
    }

    private void loadAudio(ListView list) {
        titles.clear(); paths.clear();
        Uri uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        Cursor c = getContentResolver().query(uri, new String[]{MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.DATA}, MediaStore.Audio.Media.IS_MUSIC + "!=0", null, MediaStore.Audio.Media.TITLE + " ASC");
        if (c != null) {
            while (c.moveToNext()) {
                titles.add(c.getString(0));
                paths.add(c.getString(1));
            }
            c.close();
        }
        list.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, titles));
        status.setText("Найдено треков: " + titles.size());
    }

    private void playTrack(int idx) {
        try {
            if (player != null) { player.stop(); player.release(); }
            currentIdx = idx;
            player = new MediaPlayer();
            player.setDataSource(paths.get(idx));
            player.prepare();
            player.start();
            status.setText("Играет: " + titles.get(idx));
        } catch (Exception e) {
            status.setText("Ошибка: " + e.getMessage());
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (player != null) player.release();
    }
}
