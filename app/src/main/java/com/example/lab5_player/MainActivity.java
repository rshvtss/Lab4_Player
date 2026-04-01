package com.example.lab5_player;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;

public class MainActivity extends AppCompatActivity {

    private ExoPlayer player;
    private PlayerView playerView;
    private EditText urlInput;
    private static final String TAG = "MediaPlayerLog";
    private static final int PERMISSION_REQUEST_CODE = 101;

    private final ActivityResultLauncher<String[]> filePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(),
            uri -> {
                if (uri != null) {
                    try {
                        getContentResolver().takePersistableUriPermission(uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION);

                        playMedia(uri);
                        Log.d(TAG, "File access granted: " + uri.toString());
                    } catch (Exception e) {
                        Log.e(TAG, "Permission persistence failed: " + e.getMessage());
                        playMedia(uri);
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        playerView = findViewById(R.id.player_view);
        urlInput = findViewById(R.id.url_input);

        checkAndRequestPermissions();
        initializePlayer();

        findViewById(R.id.btn_pick_file).setOnClickListener(v ->
                filePickerLauncher.launch(new String[]{"video/*", "audio/*"}));

        findViewById(R.id.btn_load_url).setOnClickListener(v -> {
            String url = urlInput.getText().toString().trim();
            if (!url.isEmpty()) playMedia(Uri.parse(url));
        });

        findViewById(R.id.btn_play).setOnClickListener(v -> { if (player != null) player.play(); });
        findViewById(R.id.btn_pause).setOnClickListener(v -> { if (player != null) player.pause(); });
        findViewById(R.id.btn_stop).setOnClickListener(v -> { if (player != null) player.stop(); });
    }

    private void initializePlayer() {
        androidx.media3.datasource.HttpDataSource.Factory httpFactory =
                new androidx.media3.datasource.DefaultHttpDataSource.Factory()
                        .setUserAgent("Mozilla/5.0")
                        .setAllowCrossProtocolRedirects(true);

        androidx.media3.datasource.DataSource.Factory dataSourceFactory =
                new androidx.media3.datasource.DefaultDataSource.Factory(this, httpFactory);

        player = new ExoPlayer.Builder(this)
                .setMediaSourceFactory(new androidx.media3.exoplayer.source.DefaultMediaSourceFactory(this)
                        .setDataSourceFactory(dataSourceFactory))
                .build();

        playerView.setPlayer(player);

        player.addListener(new Player.Listener() {
            @Override
            public void onPlayerError(androidx.media3.common.PlaybackException error) {
                Log.e(TAG, "Player Error: " + error.getErrorCodeName() + " - " + error.getMessage());
                Toast.makeText(MainActivity.this, "Error: " + error.getErrorCodeName(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void playMedia(Uri uri) {
        player.stop();
        player.clearMediaItems();

        String mimeType = getContentResolver().getType(uri);
        Log.d(TAG, "New URI: " + uri.toString() + " MIME: " + mimeType);

        MediaItem.Builder mediaItemBuilder = new MediaItem.Builder().setUri(uri);
        if (mimeType != null) {
            mediaItemBuilder.setMimeType(mimeType);
        }

        player.setMediaItem(mediaItemBuilder.build());
        player.prepare();
        player.play();
    }

    private void checkAndRequestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{
                        Manifest.permission.READ_MEDIA_VIDEO, Manifest.permission.READ_MEDIA_AUDIO}, PERMISSION_REQUEST_CODE);
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, PERMISSION_REQUEST_CODE);
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (player != null) player.release();
    }
}