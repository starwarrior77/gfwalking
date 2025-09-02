package com.example.walkingmate;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.mikhaellopez.circularimageview.CircularImageView;
import com.mikhaellopez.circularprogressbar.CircularProgressBar;

import java.text.SimpleDateFormat;
import java.util.Date;

public class MusicPlayActivity extends AppCompatActivity {

    CircularProgressBar progressBar;
    CircularImageView musicPlay_img;
    TextView tv_title, tv_playingTime, tv_playTime, tv_category;
    ImageButton btnPlay, btnPlayNext, btnPlayPre, btnPrevious;
    int[] songs_happy, songs_exciting, songs_piano, songs_comfort;
    String[] title_happy, title_exciting, title_piano, title_comfort;
    Integer[] imgs_happy, imgs_exciting, imgs_piano, imgs_comfort;

    MediaPlayer mediaPlayer;
    int currentPos = 0, category = 0;
    boolean isPlaying = false;

    private static final String CHANNEL_ID = "music_channel";
    private static final int NOTIFICATION_ID = 1;

    @SuppressLint("ClickableViewAccessibility")
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.walking_music_play);

        // Initialize views
        progressBar = findViewById(R.id.music_progressbar);
        btnPrevious = findViewById(R.id.btnPrevious);
        btnPlay = findViewById(R.id.btn_music_play);
        btnPlayNext = findViewById(R.id.btn_music_next);
        btnPlayPre = findViewById(R.id.btn_music_pre);
        musicPlay_img = findViewById(R.id.musicPlay_img);

        tv_title = findViewById(R.id.music_name);
        tv_title.setSingleLine(true);
        tv_title.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        tv_title.setSelected(true);

        tv_playingTime = findViewById(R.id.tv_playingTime);
        tv_playTime = findViewById(R.id.tv_playTime);
        tv_category = findViewById(R.id.music_category);

        // Initialize music resources
        songs_happy = new int[]{R.raw.whitechristmas, R.raw.memories, R.raw.sea_bottom_segue, R.raw.peaceful, R.raw.shaboozey};
        songs_exciting = new int[]{R.raw.deltarune, R.raw.feel, R.raw.flowerdance, R.raw.friday, R.raw.halflife2, R.raw.city, R.raw.lesion,
                R.raw.nights, R.raw.rusty, R.raw.satomisprings, R.raw.steel, R.raw.super1, R.raw.training};

        songs_piano = new int[]{R.raw.tokio, R.raw.deathsmiles, R.raw.demolition, R.raw.casino_park,
                R.raw.frozen_factory, R.raw.infinite, R.raw.keys, R.raw.metallic, R.raw.nobody, R.raw.space, R.raw.thunderzone2, R.raw.tuning};

        songs_comfort = new int[]{R.raw.sanguine_fountain, R.raw.hyperspace, R.raw.planet_belligerence, R.raw.gaur_plain};

        title_happy = new String[]{"White Christmas", "Memories of the City", "Sea Bottom Segue", "Peaceful Snow", "Shaboozey"};
        title_exciting = new String[]{"Deltarune Chapter", "Feel the Heat", "Flower Dance", "Friday Night Funkin", "Half-Life 2", "In the City", "Lesion X",
                "Nights Pinball", "Rusty Ruin Zone", "Satomi Springs", "Steel Red", "Super Bell Hill", "Training Forest"};

        title_piano = new String[]{"498 Tokio", "Deathsmiles", "Demolition and Destruction", "Casino Park", "Frozen Factory",
                "Infinite", "Keys the Ruin", "Metallic Madness Zone", "Nobody", "Space Trip Steps", "Thunderzone 2", "Tuning"};

        title_comfort = new String[]{"Sanguine Fountain", "Hyperspace", "Planet Belligerence", "Gaur Plain"};

        imgs_happy = new Integer[]{R.drawable.chrimas, R.drawable.cheer_sax, R.drawable.sea, R.drawable.cheer_new, R.drawable.guitar};

        imgs_exciting = new Integer[]{R.drawable.delt, R.drawable.feel, R.drawable.flowerdance, R.drawable.friday,
                R.drawable.exciting_passion, R.drawable.exciting_rainbow, R.drawable.exciting_passion, R.drawable.exciting_rainbow, R.drawable.exciting_passion,
                R.drawable.exciting_rainbow, R.drawable.exciting_passion, R.drawable.exciting_rainbow, R.drawable.exciting_rainbow};

        imgs_piano = new Integer[]{R.drawable.piano_lullaby, R.drawable.piano_heaven, R.drawable.piano_dream, R.drawable.piano_express, R.drawable.piano_sonata,
                R.drawable.piano_river, R.drawable.piano_lullaby, R.drawable.piano_heaven, R.drawable.piano_dream, R.drawable.piano_express, R.drawable.piano_sonata,
                R.drawable.piano_river};

        imgs_comfort = new Integer[]{R.drawable.comfort_quiet, R.drawable.comfort_winter, R.drawable.comfort_dawn, R.drawable.comfort_rainbow};

        // Load data from Intent
        Intent intent = getIntent();
        category = intent.getIntExtra("category", 0);
        currentPos = intent.getIntExtra("position", 0);
        String title = intent.getStringExtra("title");

        // Start playing music
        setupMediaPlayer();

        btnPrevious.setOnClickListener(view -> {
            stopMusic();
            finish();
        });

        btnPlay.setOnClickListener(view -> {
            if (isPlaying) {
                pauseMusic();
            } else {
                startMusic();
            }
        });

        btnPlayPre.setOnClickListener(view -> {
            playPrevious();
        });

        btnPlayNext.setOnClickListener(view -> {
            playNext();
        });

        // Set up the touch listener for CircularProgressBar
        progressBar.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN || event.getAction() == MotionEvent.ACTION_MOVE) {
                    // CircularProgressBar의 중심
                    float centerX = progressBar.getWidth() / 2;
                    float centerY = progressBar.getHeight() / 2;

                    // 터치 좌표
                    float touchX = event.getX();
                    float touchY = event.getY();

                    // 터치 좌표와 중심 사이의 벡터
                    float vectorX = touchX - centerX;
                    float vectorY = touchY - centerY;

                    // 벡터의 길이
                    double distance = Math.sqrt(vectorX * vectorX + vectorY * vectorY);
                    double radius = progressBar.getWidth() / 2;

                    // 터치가 프로그레스바 내에 있는지 확인
                    if (distance <= radius) {
                        // 벡터의 각도 계산 (라디안 단위)
                        double angle = Math.atan2(vectorY, vectorX);

                        // 각도를 0에서 2π 범위로 변환
                        if (angle < 0) angle += 2 * Math.PI;

                        // 원형 프로그레스바의 전체 각도는 2π이므로, 이를 진행 상태로 변환
                        double progress = angle / (2 * Math.PI);

                        // 미디어 플레이어의 총 길이
                        int duration = mediaPlayer.getDuration();
                        int newProgress = (int) (progress * duration);

                        // 미디어 플레이어의 진행 위치와 프로그레스바 업데이트
                        mediaPlayer.seekTo(newProgress);
                        progressBar.setProgress(newProgress);
                        tv_playingTime.setText(formatTime(newProgress));
                    }
                }
                return true;
            }
        });

        createNotificationChannel();
        showNotification();

        // BroadcastReceiver 등록
        registerReceiver(musicControlReceiver, new IntentFilter("PLAY_PAUSE"));
        registerReceiver(musicControlReceiver, new IntentFilter("NEXT"));
        registerReceiver(musicControlReceiver, new IntentFilter("PREV"));
        registerReceiver(musicControlReceiver, new IntentFilter("STOP"));
    }

    private void setupMediaPlayer() {
        int[] currentSongs = getCurrentSongs();
        Integer[] currentImages = getCurrentImages();
        String[] currentTitles = getCurrentTitles();

        mediaPlayer = MediaPlayer.create(getApplicationContext(), currentSongs[currentPos]);
        tv_title.setText(currentTitles[currentPos]);
        tv_category.setText(getCategoryString());
        Glide.with(this).load(currentImages[currentPos]).into(musicPlay_img);

        progressBar.setProgress(0);
        progressBar.setProgressMax(mediaPlayer.getDuration());
        tv_playTime.setText(formatTime(mediaPlayer.getDuration()));

        mediaPlayer.setOnCompletionListener(mp -> playNext());

        startMusic();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "Music Playback";
            String description = "Channel for music playback controls";
            int importance = NotificationManager.IMPORTANCE_LOW;
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);

            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            notificationManager.createNotificationChannel(channel);
        }
    }

    private void showNotification() {
        Intent contentIntent = new Intent(this, MusicPlayActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, contentIntent, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        PendingIntent playPauseIntent = PendingIntent.getBroadcast(this, 0, new Intent("PLAY_PAUSE"), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent nextIntent = PendingIntent.getBroadcast(this, 0, new Intent("NEXT"), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent prevIntent = PendingIntent.getBroadcast(this, 0, new Intent("PREV"), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent stopIntent = PendingIntent.getBroadcast(this, 0, new Intent("STOP"), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.start_tracking)
                .setContentTitle(tv_title.getText())
                .setContentText(tv_category.getText())
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .setStyle(new androidx.media.app.NotificationCompat.MediaStyle()
                        .setShowActionsInCompactView(1, 2, 3) // Show Play/Pause, Next, and Stop buttons in compact view
                        .setShowCancelButton(true)
                        .setCancelButtonIntent(stopIntent)) // Change to stopIntent
                .addAction(R.drawable.btn_play_pre, "Previous", prevIntent)
                .addAction(isPlaying ? R.drawable.pause_icon : R.drawable.btn_play, "Play/Pause", playPauseIntent)
                .addAction(R.drawable.btn_play_next, "Next", nextIntent)
                .addAction(R.drawable.stop_icon, "Stop", stopIntent) // Add stop action
                .setPriority(NotificationCompat.PRIORITY_LOW);

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(this);
        notificationManager.notify(NOTIFICATION_ID, builder.build());
    }

    private int[] getCurrentSongs() {
        switch (category) {
            case 0:
                return songs_happy;
            case 1:
                return songs_exciting;
            case 2:
                return songs_piano;
            case 3:
                return songs_comfort;
            default:
                return new int[0];
        }
    }

    private Integer[] getCurrentImages() {
        switch (category) {
            case 0:
                return imgs_happy;
            case 1:
                return imgs_exciting;
            case 2:
                return imgs_piano;
            case 3:
                return imgs_comfort;
            default:
                return new Integer[0];
        }
    }

    private String[] getCurrentTitles() {
        switch (category) {
            case 0:
                return title_happy;
            case 1:
                return title_exciting;
            case 2:
                return title_piano;
            case 3:
                return title_comfort;
            default:
                return new String[0];
        }
    }

    private String getCategoryString() {
        switch (category) {
            case 0:
                return "느린 템포";
            case 1:
                return "중간 템포";
            case 2:
                return "빠른 템포";
            case 3:
                return "매우 빠른 템포";
            default:
                return "";
        }
    }

    private void startMusic() {
        if (mediaPlayer != null) {
            mediaPlayer.start();
            isPlaying = true;
            btnPlay.setImageResource(R.drawable.btn_pause);
            updateProgress();
            showNotification(); // Update notification
        }
    }


    private void pauseMusic() {
        if (mediaPlayer != null) {
            mediaPlayer.pause();
            isPlaying = false;
            btnPlay.setImageResource(R.drawable.btn_play);
            showNotification(); // Update notification
        }
    }

    private void stopMusic() {
        if (mediaPlayer != null) {
            mediaPlayer.pause();
            mediaPlayer.seekTo(0);
            isPlaying = false;
            btnPlay.setImageResource(R.drawable.btn_play);
            NotificationManagerCompat.from(this).cancel(NOTIFICATION_ID); // Remove the notification
        }
    }


    private void playPrevious() {
        if (mediaPlayer != null) {
            stopMusic();
            currentPos = (currentPos - 1 + getCurrentSongs().length) % getCurrentSongs().length;
            setupMediaPlayer();
        }
    }

    private void playNext() {
        if (mediaPlayer != null) {
            stopMusic();
            currentPos = (currentPos + 1) % getCurrentSongs().length;
            setupMediaPlayer();
        }
    }

    private void updateProgress() {
        new Thread(() -> {
            while (isPlaying && mediaPlayer != null) {
                runOnUiThread(() -> {
                    int time = mediaPlayer.getCurrentPosition();
                    progressBar.setProgress(time);
                    tv_playingTime.setText(formatTime(time));
                });
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        }).start();
    }

    private String formatTime(int milliseconds) {
        SimpleDateFormat sdf = new SimpleDateFormat("m:ss");
        Date time = new Date(milliseconds);
        return sdf.format(time);
    }

    @Override
    public void onBackPressed() {
        stopMusic();
        super.onBackPressed();
    }

    private final BroadcastReceiver musicControlReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (action != null) {
                switch (action) {
                    case "PLAY_PAUSE":
                        if (isPlaying) {
                            pauseMusic();
                        } else {
                            startMusic();
                        }
                        break;
                    case "NEXT":
                        playNext();
                        break;
                    case "PREV":
                        playPrevious();
                        break;
                    case "STOP":
                        stopMusic();
                        break;
                }
            }
        }
    };



    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Unregister BroadcastReceivers
        unregisterReceiver(musicControlReceiver);
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        // Cancel the notification
        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(this);
        notificationManager.cancel(NOTIFICATION_ID);
    }



}
