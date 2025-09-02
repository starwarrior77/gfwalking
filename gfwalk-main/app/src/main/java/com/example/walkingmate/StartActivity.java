package com.example.walkingmate;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.daimajia.androidanimations.library.Techniques;
import com.daimajia.androidanimations.library.YoYo;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.nhn.android.naverlogin.OAuthLogin;
import com.nhn.android.naverlogin.OAuthLoginHandler;
import com.nhn.android.naverlogin.ui.view.OAuthLoginButton;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

public class StartActivity extends AppCompatActivity {

    TextView StartText, permlist;
    boolean checkback = false;
    Button permissionbtn, loginbtn, signupbtn;
    EditText username, password;
    String reqperm;
    FirebaseFirestore db = FirebaseFirestore.getInstance();
    private static final String TAG = "NaverLoginActivity";
    private static String OAUTH_CLIENT_ID = "YOUR_NAVER_OAUTH_CLIENT_ID"; // TODO: secrets.xml에서 가져오기
    private static String OAUTH_CLIENT_SECRET = "YOUR_NAVER_OAUTH_CLIENT_SECRET"; // TODO: secrets.xml에서 가져오기
    private static String OAUTH_CLIENT_NAME = "YOUR_NAVER_OAUTH_CLIENT_NAME"; // TODO: secrets.xml에서 가져오기
    private static OAuthLogin mOAuthLoginInstance;
    private static Context mContext;
    private NaverUserModel model;
    private OAuthLoginButton mOAuthLoginButton;
    private SharedPreferences sharedPreferences;
    private static final String PREFS_NAME = "LoginPrefs";
    private static final String PREF_USERID = "UserId";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_start);

        StartText = findViewById(R.id.StartText);
        permlist = findViewById(R.id.permlist);
        permissionbtn = findViewById(R.id.permission);
        loginbtn = findViewById(R.id.login);
        signupbtn = findViewById(R.id.signup);
        username = findViewById(R.id.username);
        password = findViewById(R.id.password);
        mOAuthLoginButton = findViewById(R.id.buttonOAuthLoginImg);
        YoYo.with(Techniques.FadeIn).duration(1000).repeat(0).playOn(StartText);
        mContext = this;

        sharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        // 권한 요청
        String[] Permissions = {Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACTIVITY_RECOGNITION, Manifest.permission.READ_EXTERNAL_STORAGE};
        ActivityCompat.requestPermissions(this, Permissions, 1);

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED ||
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED ||
                ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {

            mOAuthLoginButton.setVisibility(View.INVISIBLE);
            loginbtn.setVisibility(View.INVISIBLE);
            signupbtn.setVisibility(View.INVISIBLE);
            username.setVisibility(View.INVISIBLE);
            password.setVisibility(View.INVISIBLE);

            permissionbtn.setVisibility(View.VISIBLE);
            permlist.setVisibility(View.VISIBLE);
            checkback = true;
        } else {
            checkLoginStatus();
        }

        reqperm = "";
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            reqperm += "위치권한: 항상 허용으로 설정\n";
        }
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) {
            reqperm += "신체활동 권한: 허용으로 설정\n";
        }
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            reqperm += "파일 및 미디어 권한: 허용으로 설정";
        }
        permlist.setText(reqperm);

        permissionbtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent recogIntent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(Uri.parse("package:com.example.walkingmate"));
                startActivity(recogIntent);
            }
        });



        // 로그인 버튼 클릭 이벤트
        loginbtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String inputUsername = username.getText().toString();
                String inputPassword = password.getText().toString();

                if (inputUsername.isEmpty() || inputPassword.isEmpty()) {
                    Toast.makeText(StartActivity.this, "아이디와 비밀번호를 입력해 주세요.", Toast.LENGTH_SHORT).show();
                    return;
                }

                // 사용자 인증 처리
                db.collection("users").document(inputUsername).get().addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                        if (task.isSuccessful()) {
                            DocumentSnapshot document = task.getResult();
                            if (document.exists()) {
                                String storedPassword = document.getString("password");
                                if (inputPassword.equals(storedPassword)) {
                                    // 로그인 성공
                                    SharedPreferences.Editor editor = sharedPreferences.edit();
                                    editor.putString(PREF_USERID, inputUsername);
                                    editor.apply();

                                    String nickname = document.getString("nickname") != null ? document.getString("nickname") : "";
                                    String name = document.getString("name") != null ? document.getString("name") : "";
                                    String birthyear = document.getString("birthyear") != null ? document.getString("birthyear") : "";
                                    String age = document.getString("age") != null ? document.getString("age") : "";
                                    String gender = document.getString("gender") != null ? document.getString("gender") : "";
                                    String profileImagebig = document.getString("profileImagebig") != null ? document.getString("profileImagebig") : "";
                                    String profileImagesmall = document.getString("profileImagesmall") != null ? document.getString("profileImagesmall") : "";
                                    String appname = document.getString("appname") != null ? document.getString("appname") : "";
                                    String title = document.getString("title") != null ? document.getString("title") : "없음";
                                    Double reliability = document.getDouble("reliability") != null ? document.getDouble("reliability") : 0.0;

                                    // UserData 객체 생성
                                    UserData userData = new UserData(
                                            inputUsername, // username
                                            profileImagebig, // profileImagebig
                                            profileImagesmall, // profileImagesmall
                                            appname, // appname
                                            nickname, // nickname
                                            name, // name
                                            age, // 나이 연령대
                                            gender, // 성별 (M 또는 F)
                                            birthyear, // birthyear
                                            title, // title
                                            reliability // reliability
                                    );

                                    // UserData 로컬 저장
                                    UserData.saveData(userData, StartActivity.this);

                                    if (profileImagebig != null && !profileImagebig.isEmpty()) {
                                        Intent intent = new Intent(StartActivity.this, FeedCalendarActivity.class);
                                        intent.putExtra("userid", inputUsername);
                                        intent.putExtra("appname", appname);
                                        startActivity(intent);
                                        finish();
                                    } else {
                                        Intent setprofile = new Intent(StartActivity.this, SettingProfileActivity.class);
                                        setprofile.putExtra("nickname", nickname);
                                        setprofile.putExtra("name", name);
                                        setprofile.putExtra("birthyear", birthyear);
                                        setprofile.putExtra("userid", inputUsername);
                                        setprofile.putExtra("age", age);
                                        setprofile.putExtra("gender", gender);
                                        setprofile.putExtra("password", inputPassword);
                                        startActivity(setprofile);
                                        finish();
                                    }
                                } else {
                                    Toast.makeText(StartActivity.this, "비밀번호가 일치하지 않습니다.", Toast.LENGTH_SHORT).show();
                                }
                            } else {
                                Toast.makeText(StartActivity.this, "아이디가 존재하지 않습니다.", Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            Toast.makeText(StartActivity.this, "로그인 실패. 다시 시도해 주세요.", Toast.LENGTH_SHORT).show();
                        }
                    }
                });

            }
        });




        // 회원가입 버튼 클릭 이벤트
        signupbtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(StartActivity.this, SignupActivity.class);
                startActivity(intent);
            }
        });

        initData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            mOAuthLoginButton.setVisibility(View.INVISIBLE);
            loginbtn.setVisibility(View.INVISIBLE);
            signupbtn.setVisibility(View.INVISIBLE);
            username.setVisibility(View.INVISIBLE);
            password.setVisibility(View.INVISIBLE);
            permissionbtn.setVisibility(View.VISIBLE);
            permlist.setVisibility(View.VISIBLE);
        } else {
            if (checkback) {
                mOAuthLoginButton.setVisibility(View.VISIBLE);
                loginbtn.setVisibility(View.VISIBLE);
                signupbtn.setVisibility(View.VISIBLE);
                username.setVisibility(View.VISIBLE);
                password.setVisibility(View.VISIBLE);
            }

            permissionbtn.setVisibility(View.INVISIBLE);
            permlist.setVisibility(View.INVISIBLE);
        }
        reqperm = "";
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            reqperm += "위치권한: 항상 허용으로 설정\n";
        }
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) {
            reqperm += "신체활동 권한: 허용으로 설정";
        }
        permlist.setText(reqperm);
    }

    private void initData() {
        mOAuthLoginInstance = OAuthLogin.getInstance();
        mOAuthLoginInstance.init(mContext, OAUTH_CLIENT_ID, OAUTH_CLIENT_SECRET, OAUTH_CLIENT_NAME);

        mOAuthLoginButton = findViewById(R.id.buttonOAuthLoginImg);
        mOAuthLoginButton.setOAuthLoginHandler(mOAuthLoginHandler);
    }

    private OAuthLoginHandler mOAuthLoginHandler = new OAuthLoginHandler() {
        @Override
        public void run(boolean success) {
            if (success) {
                String accessToken = mOAuthLoginInstance.getAccessToken(mContext);
                getUser(accessToken);
            } else {
                String errorCode = mOAuthLoginInstance.getLastErrorCode(mContext).getCode();
                String errorDesc = mOAuthLoginInstance.getLastErrorDesc(mContext);
                Toast.makeText(mContext, "errorCode:" + errorCode + ", errorDesc:" + errorDesc, Toast.LENGTH_SHORT).show();
            }
        }
    };

    private void getUser(String token) {
        new GetUserTask().execute(token);
    }

    private class GetUserTask extends ThreadTask<String, String> {
        @Override
        protected String doInBackground(String s) {
            String header = "Bearer " + s;
            String url = "https://openapi.naver.com/v1/nid/me";

            Map<String, String> requestHeaders = new HashMap<>();
            requestHeaders.put("Authorization", header);
            return get(url, requestHeaders);
        }

        private String get(String url, Map<String, String> requestHeaders) {
            HttpURLConnection connection = connect(url);
            try {
                connection.setRequestMethod("GET");
                for (Map.Entry<String, String> header : requestHeaders.entrySet()) {
                    connection.setRequestProperty(header.getKey(), header.getValue());
                }
                int responseCode = connection.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    return readBody(connection.getInputStream());
                } else {
                    return readBody(connection.getErrorStream());
                }
            } catch (IOException e) {
                throw new RuntimeException("API 요청 및 응답 실패");
            } finally {
                connection.disconnect();
            }
        }

        private HttpURLConnection connect(String apiurl) {
            try {
                URL url = new URL(apiurl);
                return (HttpURLConnection) url.openConnection();
            } catch (MalformedURLException e) {
                throw new RuntimeException("API URL이 잘못되었습니다. : " + apiurl, e);
            } catch (IOException e) {
                throw new RuntimeException("연결을 실패했습니다. : " + apiurl, e);
            }
        }

        private String readBody(InputStream body) {
            InputStreamReader streamReader = new InputStreamReader(body);
            try (BufferedReader lineReader = new BufferedReader(streamReader)) {
                StringBuilder responseBody = new StringBuilder();
                String line;
                while ((line = lineReader.readLine()) != null) {
                    responseBody.append(line);
                }
                return responseBody.toString();
            } catch (IOException e) {
                throw new RuntimeException("API 응답을 읽는데 실패했습니다. ", e);
            }
        }

        @Override
        protected void onPostExecute(String s) {
            try {
                JSONObject jsonObject = new JSONObject(s);
                if (jsonObject.getString("resultcode").equals("00")) {
                    JSONObject object = new JSONObject(jsonObject.getString("response"));
                    String id = object.getString("id");
                    String nickname = object.getString("nickname");
                    String name = "name";
                    String age = object.getString("age");
                    String gender = object.getString("gender");
                    String birthyear = object.getString("birthyear");
                    model = new NaverUserModel(id, nickname, name, age, gender, birthyear);
                }
            } catch (JSONException e) {
                e.printStackTrace();
            }

            Map<String, String> user = new HashMap<>();
            user.put("nickname", model.getNickname());
            user.put("name", model.getName());
            user.put("age", model.getAge());
            user.put("gender", model.getGender());
            user.put("birthyear", model.getBirthyear());

            db.collection("users").document(model.getId()).get().addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
                @Override
                public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                    if (task.getResult().exists()) {
                        SharedPreferences.Editor editor = sharedPreferences.edit();
                        editor.putString(PREF_USERID, model.getId());
                        editor.apply();

                        permlist.setVisibility(View.VISIBLE);
                        permlist.setText("접속중...");
                        UserData userDatatmp = new UserData(task.getResult().getId(), (String) task.getResult().get("profileImagebig"),
                                (String) task.getResult().get("profileImagesmall"),
                                (String) task.getResult().get("appname"), model.getNickname(), model.getName(), model.getAge(),
                                model.getGender(), model.getBirthyear(), (String) task.getResult().get("title"),
                                task.getResult().getDouble("reliability"));
                        UserData.saveData(userDatatmp, StartActivity.this);

                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                UserData.saveBitmapToJpeg(UserData.GetBitmapfromURL((String) task.getResult().get("profileImagebig")),
                                        UserData.GetBitmapfromURL((String) task.getResult().get("profileImagesmall")), StartActivity.this);
                                db.collection("challenge").document(model.getId()).get().addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
                                    @Override
                                    public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                                        if (!task.getResult().exists()) {
                                            Map<String, Object> cha = new HashMap<>();
                                            cha.put("step", 0);
                                            cha.put("feedseq", 0);
                                            cha.put("meet", 0);
                                            db.collection("challenge").document(model.getId()).set(cha);
                                        }
                                    }
                                });
                            }
                        }).start();

                        db.collection("users").document(userDatatmp.userid).set(UserData.getHashmap(userDatatmp)).addOnCompleteListener(new OnCompleteListener<Void>() {
                            @Override
                            public void onComplete(@NonNull Task<Void> task) {
                                startActivity(new Intent(StartActivity.this, FeedCalendarActivity.class));
                                finish();
                            }
                        });

                    } else {
                        Intent setprofile = new Intent(StartActivity.this, SettingProfileActivity.class);
                        setprofile.putExtra("nickname", model.getNickname());
                        setprofile.putExtra("name", model.getName());
                        setprofile.putExtra("birthyear", model.getBirthyear());
                        setprofile.putExtra("userid", model.getId());
                        setprofile.putExtra("age", model.getAge());
                        setprofile.putExtra("gender", model.getGender());

                        // 로그인 상태 저장
                        SharedPreferences.Editor editor = sharedPreferences.edit();
                        editor.putString(PREF_USERID, model.getId());
                        editor.apply();

                        startActivity(setprofile);
                        finish();
                    }
                }
            });
        }
    }

    private void checkLoginStatus() {
        String userId = sharedPreferences.getString(PREF_USERID, null);
        String loginType = sharedPreferences.getString("LoginType", "default"); // 기본값을 일반 로그인으로 설정

        if (userId != null) {
            if (loginType.equals("naver")) {
                // 네이버 로그인일 경우
                mOAuthLoginInstance.startOauthLoginActivity(StartActivity.this, mOAuthLoginHandler);
            } else {
                // 일반 로그인일 경우
                db.collection("users").document(userId).get().addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                        if (task.isSuccessful() && task.getResult().exists()) {
                            Intent intent = new Intent(StartActivity.this, FeedCalendarActivity.class);
                            startActivity(intent);
                            finish();
                        } else {
                            showLoginScreen();
                        }
                    }
                }).addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Toast.makeText(getApplicationContext(), "서버접속에 실패하였습니다.", Toast.LENGTH_SHORT).show();
                        showLoginScreen();
                    }
                });
            }
        } else {
            showLoginScreen();
        }
    }


    private void showLoginScreen() {
        mOAuthLoginButton.setVisibility(View.VISIBLE);
        loginbtn.setVisibility(View.VISIBLE);
        signupbtn.setVisibility(View.VISIBLE);
        username.setVisibility(View.VISIBLE);
        password.setVisibility(View.VISIBLE);
        permissionbtn.setVisibility(View.INVISIBLE);
        permlist.setVisibility(View.INVISIBLE);
    }
}
