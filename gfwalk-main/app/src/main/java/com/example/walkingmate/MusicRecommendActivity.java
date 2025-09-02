package com.example.walkingmate;

import android.content.Context;
import android.database.Cursor;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.List;
import java.util.ArrayList;
import java.util.stream.Collectors;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.Path;

public class MusicRecommendActivity extends AppCompatActivity {

    private static Uri musicUri;
    private MediaPlayer mediaPlayer;
    private MusicService musicService;
    private TextView musicTitleView;
    private LinearLayout similarMusicContainer;

    private final String[] VALID_PREFIXES = {"blues", "classical", "country", "disco", "hiphop", "jazz", "metal", "pop", "reggae", "rock"};

    private List<Runnable> scheduledTasks = new ArrayList<>();
    private Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_music_recommend);

        musicTitleView = findViewById(R.id.music_title);
        similarMusicContainer = findViewById(R.id.similar_music_container);
        Button playMusicButton = findViewById(R.id.play_music_button);
        Button getSimilarMusicButton = findViewById(R.id.get_similar_music_button);
        Button stopMusicButton = findViewById(R.id.stop_music_button);

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("YOUR_INTERNAL_SERVER_URL") // TODO: secrets.xml에서 가져오기
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        musicService = retrofit.create(MusicService.class);

        if (musicUri != null) {
            String musicTitle = getMusicTitle(musicUri);
            musicTitleView.setText("내 음악: " + musicTitle);
        } else {
            Toast.makeText(this, "음악 파일이 없습니다.", Toast.LENGTH_SHORT).show();
        }

        playMusicButton.setOnClickListener(v -> {
            if (musicUri != null) {
                // 음악이 재생 중이면 정지
                if (mediaPlayer != null && mediaPlayer.isPlaying()) {
                    mediaPlayer.stop();
                    mediaPlayer.release();
                    mediaPlayer = null;
                }
                playMusic(musicUri);
                cancelScheduledTasks(); // 예약된 버튼 클릭 취소
            } else {
                Toast.makeText(MusicRecommendActivity.this, "음악 파일이 없습니다.", Toast.LENGTH_SHORT).show();
            }
        });

        getSimilarMusicButton.setOnClickListener(v -> {
            if (musicUri != null) {
                uploadMusicAndFetchSimilar(musicUri);
            } else {
                Toast.makeText(MusicRecommendActivity.this, "음악 파일이 없습니다.", Toast.LENGTH_SHORT).show();
            }
        });

        stopMusicButton.setOnClickListener(v -> {
            // 음악 정지
            if (mediaPlayer != null) {
                mediaPlayer.stop();
                mediaPlayer.release();
                mediaPlayer = null;
            }
            cancelScheduledTasks(); // 예약된 버튼 클릭 취소
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 화면으로 돌아올 때 예약된 작업이 있으면 취소
        cancelScheduledTasks();
    }

    @Override
    protected void onPause() {
        super.onPause();
        // 화면을 벗어날 때 음악을 정지
        if (mediaPlayer != null && mediaPlayer.isPlaying()) {
            mediaPlayer.pause(); // 음악을 정지 상태로 유지
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        // 화면이 완전히 보이지 않을 때 음악을 정지
        if (mediaPlayer != null) {
            mediaPlayer.stop(); // 음악 정지
            mediaPlayer.release(); // MediaPlayer 객체 해제
            mediaPlayer = null;
        }
        cancelScheduledTasks(); // 예약된 버튼 클릭 취소
    }

    public static void setMusicUri(Uri uri) {
        musicUri = uri;
    }

    private String getMusicTitle(Uri uri) {
        Cursor cursor = getContentResolver().query(uri, null, null, null, null);
        if (cursor != null && cursor.moveToFirst()) {
            String title = cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE));
            cursor.close();
            return title;
        }
        return "제목을 가져올 수 없습니다";
    }

    private void playMusic(Uri musicUri) {
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.release();
        }
        mediaPlayer = MediaPlayer.create(this, musicUri);
        mediaPlayer.start();
    }

    private void uploadMusicAndFetchSimilar(Uri musicUri) {
        // 파일 업로드
        File file = new File(getRealPathFromUri(musicUri));
        RequestBody requestFile = RequestBody.create(MediaType.parse("audio/*"), file);
        MultipartBody.Part body = MultipartBody.Part.createFormData("file", file.getName(), requestFile);

        musicService.uploadMusic(body).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    // 업로드 성공
                    try {
                        String responseString = response.body().string();
                        // 파일명 추출
                        String filename = new JSONObject(responseString).getString("filename");
                        fetchSimilarMusic(filename);
                    } catch (Exception e) {
                        e.printStackTrace();
                        Toast.makeText(MusicRecommendActivity.this, "파일 업로드 후 유사 음악 가져오기 실패", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(MusicRecommendActivity.this, "파일 업로드 실패", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                Toast.makeText(MusicRecommendActivity.this, "서버와 연결 실패", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void fetchSimilarMusic(String filename) {
        final int MAX_RETRIES = 5;
        final int[] retryCount = {0}; // 시도 횟수 추적

        musicService.getSimilarSongs(filename).enqueue(new Callback<List<String>>() {
            @Override
            public void onResponse(Call<List<String>> call, Response<List<String>> response) {
                if (response.isSuccessful()) {
                    List<String> similarFilenames = response.body();

                    if (similarFilenames == null || similarFilenames.size() < 5) {
                        if (retryCount[0] < MAX_RETRIES) {
                            retryCount[0]++;
                            // 가져온 음악 수가 5개 미만이면 다시 시도
                            fetchSimilarMusic(filename);
                        } else {
                            Toast.makeText(MusicRecommendActivity.this, "최대 재시도 횟수를 초과했습니다", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        // 조건에 맞는 파일명 필터링
                        List<String> validFilenames = similarFilenames.stream()
                                .filter(f -> {
                                    for (String prefix : VALID_PREFIXES) {
                                        if (f.startsWith(prefix)) {
                                            return true;
                                        }
                                    }
                                    return false;
                                })
                                .collect(Collectors.toList());

                        if (validFilenames.isEmpty()) {
                            if (retryCount[0] < MAX_RETRIES) {
                                retryCount[0]++;
                                // 조건에 맞는 파일명이 없으면 다시 시도
                                fetchSimilarMusic(filename);
                            } else {
                                Toast.makeText(MusicRecommendActivity.this, "최대 재시도 횟수를 초과했습니다", Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            playSimilarMusic(validFilenames);
                        }
                    }
                } else {
                    Toast.makeText(MusicRecommendActivity.this, "유사 음악 가져오기 실패", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<String>> call, Throwable t) {
                Toast.makeText(MusicRecommendActivity.this, "서버 요청 실패: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                if (retryCount[0] < MAX_RETRIES) {
                    retryCount[0]++;
                    // 서버 요청 실패 시 다시 시도
                    fetchSimilarMusic(filename);
                } else {
                    Toast.makeText(MusicRecommendActivity.this, "최대 재시도 횟수를 초과했습니다", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void playSimilarMusic(List<String> filenames) {
        similarMusicContainer.removeAllViews(); // Clear previous views

        List<Button> buttons = new ArrayList<>();
        Button firstButton = null;

        for (String filename : filenames) {
            // 확장자 제거
            String displayName = removeFileExtension(filename);

            // 버튼 생성 및 설정
            Button musicButton = new Button(this);
            musicButton.setText(displayName);
            musicButton.setBackgroundColor(Color.parseColor("#9ACD32")); // 어두운 연두색 배경
            musicButton.setTextColor(Color.BLACK); // 보라색 글자
            musicButton.setOnClickListener(v -> downloadAndPlayMusic(filename));

            // LayoutParams 설정 (간격 추가)
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(0, 16, 0, 16); // 위, 아래, 왼쪽, 오른쪽 여백 설정 (단위는 픽셀)
            musicButton.setLayoutParams(params);

            similarMusicContainer.addView(musicButton);

            // 버튼 리스트에 추가
            buttons.add(musicButton);

            // 첫 번째 버튼 저장
            if (firstButton == null) {
                firstButton = musicButton;
            }
        }

        // 첫 번째 버튼이 존재하면 클릭 이벤트 시뮬레이션
        if (firstButton != null) {
            simulateButtonClicks(buttons);
        }
    }

    // 파일 이름에서 확장자를 제거하는 유틸리티 메소드
    private String removeFileExtension(String filename) {
        int lastDotIndex = filename.lastIndexOf('.');
        if (lastDotIndex != -1) {
            return filename.substring(0, lastDotIndex);
        }
        return filename;
    }


    // 버튼을 순서대로 클릭하도록 시뮬레이션하는 메소드
    private void simulateButtonClicks(List<Button> buttons) {
        cancelScheduledTasks(); // 이전 예약된 작업 취소
        scheduledTasks.clear(); // 예약된 작업 리스트 초기화

        int delay = 0; // 시작 딜레이

        for (Button button : buttons) {
            final Button currentButton = button;
            Runnable task = () -> {
                // 버튼 클릭
                currentButton.performClick();
            };
            scheduledTasks.add(task);
            handler.postDelayed(task, delay);

            // 다음 버튼 클릭을 위한 딜레이를 설정합니다.
            // 이 딜레이는 음악이 끝나는 시간에 맞춰 조정해야 합니다.
            delay += 32000; // 예: 32초 후에 다음 버튼 클릭
        }
    }

    private void cancelScheduledTasks() {
        for (Runnable task : scheduledTasks) {
            handler.removeCallbacks(task);
        }
    }

    private void downloadAndPlayMusic(String filename) {
        musicService.downloadMusic(filename).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    try {
                        // 파일 저장
                        File file = new File(getExternalFilesDir(null), filename);
                        FileOutputStream fos = new FileOutputStream(file);
                        InputStream inputStream = response.body().byteStream();
                        byte[] buffer = new byte[4096];
                        int length;
                        while ((length = inputStream.read(buffer)) > 0) {
                            fos.write(buffer, 0, length);
                        }
                        fos.close();
                        inputStream.close();

                        // 재생
                        playMusic(Uri.fromFile(file));
                    } catch (Exception e) {
                        e.printStackTrace();
                        Toast.makeText(MusicRecommendActivity.this, "파일 다운로드 및 재생 실패", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(MusicRecommendActivity.this, "파일 다운로드 실패", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                Toast.makeText(MusicRecommendActivity.this, "서버와 연결 실패", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String getRealPathFromUri(Uri uri) {
        String[] projection = { MediaStore.Audio.Media.DATA };
        Cursor cursor = getContentResolver().query(uri, projection, null, null, null);
        if (cursor != null) {
            cursor.moveToFirst();
            int columnIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA);
            String path = cursor.getString(columnIndex);
            cursor.close();
            return path;
        }
        return null;
    }

    public interface MusicService {
        @Multipart
        @POST("/upload")
        Call<ResponseBody> uploadMusic(@Part MultipartBody.Part file);

        @GET("/similar_songs/{filename}")
        Call<List<String>> getSimilarSongs(@Path("filename") String filename);

        @GET("/download/{filename}")
        Call<ResponseBody> downloadMusic(@Path("filename") String filename);
    }
}
