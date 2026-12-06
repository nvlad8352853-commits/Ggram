package org.telegram.ui;

import android.Manifest;
import android.app.Activity;
import android.content.ContentUris;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;

public class LocalMusicActivity extends Activity {

    private static class Track {
        long id;
        String title;
        String artist;
        Uri uri;
    }

    private final ArrayList<Track> tracks = new ArrayList<>();
    private MediaPlayer mediaPlayer;
    private int currentIndex = -1;
    private TextView countView;
    private TextView nowPlayingTitle;
    private TextView playPauseBtn;
    private BaseAdapter adapter;

    private int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private GradientDrawable roundedBg(int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            getWindow().setStatusBarColor(Color.parseColor("#F5F7F6"));
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }

        Typeface googleFont = Typeface.create("google-sans", Typeface.BOLD);
        Typeface googleRegular = Typeface.create("google-sans", Typeface.NORMAL);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#F5F7F6"));
        root.setFitsSystemWindows(true);

        // Шапка
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(16), dp(14), dp(16), dp(10));

        TextView backBtn = new TextView(this);
        backBtn.setText("←");
        backBtn.setTextSize(24);
        backBtn.setTextColor(Color.parseColor("#2E3A32"));
        backBtn.setPadding(dp(4), dp(4), dp(16), dp(4));
        backBtn.setOnClickListener(v -> finish());
        header.addView(backBtn);

        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);

        TextView titleView = new TextView(this);
        titleView.setText("Музыка");
        titleView.setTextSize(22);
        titleView.setTypeface(googleFont);
        titleView.setTextColor(Color.parseColor("#5CA974"));
        titleBox.addView(titleView);

        countView = new TextView(this);
        countView.setText("Загрузка треков...");
        countView.setTextSize(13);
        countView.setTypeface(googleRegular);
        countView.setTextColor(Color.parseColor("#7A867E"));
        titleBox.addView(countView);

        header.addView(titleBox);
        root.addView(header);

        // Список треков (карточки как чаты)
        ListView listView = new ListView(this);
        listView.setDivider(null);
        listView.setDividerHeight(dp(8));
        listView.setPadding(dp(12), dp(4), dp(12), dp(12));
        listView.setClipToPadding(false);
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        root.addView(listView, listParams);

        adapter = new BaseAdapter() {
            @Override public int getCount() { return tracks.size(); }
            @Override public Object getItem(int i) { return tracks.get(i); }
            @Override public long getItemId(int i) { return tracks.get(i).id; }

            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                Track t = tracks.get(position);
                boolean isPlaying = (position == currentIndex);

                LinearLayout card = new LinearLayout(LocalMusicActivity.this);
                card.setOrientation(LinearLayout.HORIZONTAL);
                card.setGravity(Gravity.CENTER_VERTICAL);
                card.setPadding(dp(12), dp(10), dp(14), dp(10));
                card.setBackground(roundedBg(isPlaying ? Color.parseColor("#E3F4E8") : Color.WHITE, 18));

                // Круглая аватарка трека
                TextView avatar = new TextView(LocalMusicActivity.this);
                avatar.setText(isPlaying ? "▶" : "♪");
                avatar.setTextSize(18);
                avatar.setGravity(Gravity.CENTER);
                avatar.setTextColor(isPlaying ? Color.WHITE : Color.parseColor("#5CA974"));
                avatar.setBackground(roundedBg(isPlaying ? Color.parseColor("#78C291") : Color.parseColor("#EAF5ED"), 24));
                LinearLayout.LayoutParams avParams = new LinearLayout.LayoutParams(dp(46), dp(46));
                avParams.rightMargin = dp(12);
                card.addView(avatar, avParams);

                LinearLayout textCol = new LinearLayout(LocalMusicActivity.this);
                textCol.setOrientation(LinearLayout.VERTICAL);

                TextView name = new TextView(LocalMusicActivity.this);
                name.setText(t.title);
                name.setTextSize(15);
                name.setTypeface(googleFont);
                name.setTextColor(Color.parseColor("#1D2420"));
                name.setSingleLine(true);
                name.setEllipsize(TextUtils.TruncateAt.END);
                textCol.addView(name);

                TextView sub = new TextView(LocalMusicActivity.this);
                sub.setText(t.artist);
                sub.setTextSize(13);
                sub.setTypeface(googleRegular);
                sub.setTextColor(Color.parseColor("#7A867E"));
                sub.setSingleLine(true);
                sub.setEllipsize(TextUtils.TruncateAt.END);
                textCol.addView(sub);

                card.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                return card;
            }
        };
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((p, v, pos, id) -> playTrack(pos));

        // Нижняя панель плеера
        LinearLayout playerBar = new LinearLayout(this);
        playerBar.setOrientation(LinearLayout.VERTICAL);
        playerBar.setPadding(dp(16), dp(12), dp(16), dp(14));
        playerBar.setBackground(roundedBg(Color.WHITE, 22));
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        barParams.setMargins(dp(12), dp(4), dp(12), dp(12));

        nowPlayingTitle = new TextView(this);
        nowPlayingTitle.setText("Выберите трек");
        nowPlayingTitle.setTextSize(14);
        nowPlayingTitle.setTypeface(googleFont);
        nowPlayingTitle.setTextColor(Color.parseColor("#1D2420"));
        nowPlayingTitle.setSingleLine(true);
        nowPlayingTitle.setEllipsize(TextUtils.TruncateAt.END);
        nowPlayingTitle.setGravity(Gravity.CENTER);
        playerBar.addView(nowPlayingTitle);

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER);
        controls.setPadding(0, dp(10), 0, 0);

        TextView prevBtn = makeControlBtn("⏮", false);
        prevBtn.setOnClickListener(v -> {
            if (!tracks.isEmpty()) playTrack((currentIndex - 1 + tracks.size()) % tracks.size());
        });

        playPauseBtn = makeControlBtn("▶", true);
        playPauseBtn.setOnClickListener(v -> togglePlayPause());

        TextView nextBtn = makeControlBtn("⏭", false);
        nextBtn.setOnClickListener(v -> {
            if (!tracks.isEmpty()) playTrack((currentIndex + 1) % tracks.size());
        });

        controls.addView(prevBtn);
        controls.addView(playPauseBtn);
        controls.addView(nextBtn);
        playerBar.addView(controls);

        root.addView(playerBar, barParams);
        setContentView(root);

        checkAndLoadTracks();
    }

    private TextView makeControlBtn(String label, boolean primary) {
        TextView btn = new TextView(this);
        btn.setText(label);
        btn.setTextSize(primary ? 20 : 18);
        btn.setGravity(Gravity.CENTER);
        btn.setTextColor(primary ? Color.WHITE : Color.parseColor("#4E9A65"));
        btn.setBackground(roundedBg(primary ? Color.parseColor("#78C291") : Color.parseColor("#EAF5ED"), 24));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(primary ? 56 : 46), dp(primary ? 56 : 46));
        lp.setMargins(dp(10), 0, dp(10), 0);
        btn.setLayoutParams(lp);
        return btn;
    }

    private void checkAndLoadTracks() {
        String perm = Build.VERSION.SDK_INT >= 33
                ? Manifest.permission.READ_MEDIA_AUDIO
                : Manifest.permission.READ_EXTERNAL_STORAGE;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && checkSelfPermission(perm) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{perm}, 101);
        } else {
            loadTracks();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode == 101 && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            loadTracks();
        } else {
            countView.setText("Нет доступа к аудиофайлам");
        }
    }

    private void loadTracks() {
        tracks.clear();
        String[] proj = {MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST};
        try (Cursor c = getContentResolver().query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, proj,
                MediaStore.Audio.Media.IS_MUSIC + "!= 0", null,
                MediaStore.Audio.Media.TITLE + " ASC")) {
            if (c != null) {
                while (c.moveToNext()) {
                    Track t = new Track();
                    t.id = c.getLong(0);
                    t.title = c.getString(1);
                    t.artist = c.getString(2);
                    if (t.artist == null || t.artist.equals("<unknown>")) t.artist = "Неизвестный исполнитель";
                    t.uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, t.id);
                    tracks.add(t);
                }
            }
        } catch (Exception e) {
            Toast.makeText(this, "Ошибка чтения треков", Toast.LENGTH_SHORT).show();
        }
        countView.setText("Треков: " + tracks.size());
        adapter.notifyDataSetChanged();
    }

    private void playTrack(int index) {
        if (index < 0 || index >= tracks.size()) return;
        try {
            if (mediaPlayer != null) {
                mediaPlayer.stop();
                mediaPlayer.release();
            }
            mediaPlayer = new MediaPlayer();
            mediaPlayer.setDataSource(this, tracks.get(index).uri);
            mediaPlayer.prepare();
            mediaPlayer.start();
            mediaPlayer.setOnCompletionListener(mp -> playTrack((currentIndex + 1) % tracks.size()));
            currentIndex = index;
            nowPlayingTitle.setText(tracks.get(index).title);
            playPauseBtn.setText("⏸");
            adapter.notifyDataSetChanged();
        } catch (Exception e) {
            Toast.makeText(this, "Не удалось воспроизвести трек", Toast.LENGTH_SHORT).show();
        }
    }

    private void togglePlayPause() {
        if (mediaPlayer == null) {
            if (!tracks.isEmpty()) playTrack(0);
            return;
        }
        if (mediaPlayer.isPlaying()) {
            mediaPlayer.pause();
            playPauseBtn.setText("▶");
        } else {
            mediaPlayer.start();
            playPauseBtn.setText("⏸");
        }
    }

    @Override
    protected void onDestroy() {
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        super.onDestroy();
    }
}
