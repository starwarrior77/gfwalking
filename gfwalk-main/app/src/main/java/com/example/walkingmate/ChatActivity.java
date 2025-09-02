package com.example.walkingmate;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.drawerlayout.widget.DrawerLayout;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import com.github.mikephil.charting.charts.HorizontalBarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import de.hdodenhof.circleimageview.CircleImageView;

public class ChatActivity extends AppCompatActivity implements DrawerLayout.DrawerListener {
    DatabaseReference dr = FirebaseDatabase.getInstance().getReference("Chatrooms");
    FirebaseFirestore db = FirebaseFirestore.getInstance();
    CollectionReference user = db.collection("users");

    ChildEventListener childEventListener;
    ValueEventListener valueEventListener;

    String roomid;
    ArrayList<String> users = new ArrayList<>();
    HashMap<String, Bitmap> userimgs = new HashMap<>();
    HashMap<String, String> usernames = new HashMap<>();

    EditText msg;
    ImageButton sendmsg;
    ListView msglist;

    UserData userData;

    MsgAdapter msgAdapter;
    UserAdapter userAdapter;

    String starttime = "0";

    DrawerLayout drawerLayout;
    ListView userlist;
    TextView roomtitle;
    ImageButton emojiButton;

    HorizontalBarChart myBarChart, otherBarChart;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN);
        Log.d("채팅방", "activity시작");


        roomtitle = findViewById(R.id.chat_title);
        myBarChart = findViewById(R.id.myBarChart);
        otherBarChart = findViewById(R.id.otherBarChart);
        emojiButton = findViewById(R.id.emojiButton);
        drawerLayout = findViewById(R.id.ChatLayout);
        drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED);
        userlist = findViewById(R.id.chatuserlist);

        userData = UserData.loadData(this);

        Intent intent = getIntent();
        roomid = intent.getStringExtra("roomid");

        settitle(roomid);

        users = intent.getStringArrayListExtra("userids");
        users.remove(userData.userid);

        checkuser();
        loadlocalprofile();

        findViewById(R.id.menu_chat).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                drawerLayout.openDrawer(Gravity.RIGHT);
            }
        });

        findViewById(R.id.back_chat).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                finish();
            }
        });

        msg = findViewById(R.id.msg);
        sendmsg = findViewById(R.id.sendmsg);
        msglist = findViewById(R.id.msglist);

        userAdapter = new UserAdapter(this);
        userlist.setAdapter(userAdapter);
        msgAdapter = new MsgAdapter(this, roomid, userData.userid);
        msglist.setAdapter(msgAdapter);
        if (msgAdapter.getCount() > 0) {
            msglist.setSelection(msgAdapter.getCount() - 1);
        }

        loaduserprofile();

        sendmsg.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                sendmsgs();
                msg.getText().clear();
            }
        });
        emojiButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showEmojiPicker(); // 이모지 선택기를 표시하는 메소드 호출
            }
        });

        setupBarChart(myBarChart);
        setupBarChart(otherBarChart);
        updateBarCharts();

    }
    private void showEmojiPicker() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        LayoutInflater inflater = (LayoutInflater) getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        View emojiPickerView = inflater.inflate(R.layout.emoji_picker_layout, null);
        GridView emojiGridView = emojiPickerView.findViewById(R.id.emoji_grid_view);

        // 기본 이모티콘 이미지 리소스 배열
        int[] defaultEmojiResIds = {
                R.drawable.emoji_1,
                R.drawable.emoji_2,
                R.drawable.emoji_3
        };

        // 구매한 이모티콘 이미지 리소스 배열
        int[] purchasableEmojiResIds = {
                R.drawable.emoji_4,
                R.drawable.emoji_5
        };

        // 표시할 이모티콘 리스트
        List<Integer> emojiResIdsList = new ArrayList<>();
        for (int resId : defaultEmojiResIds) {
            emojiResIdsList.add(resId);
        }
        for (int resId : purchasableEmojiResIds) {
            if (CoinManager.isEmojiPurchased(resId)) {
                emojiResIdsList.add(resId);
            }
        }

        // List<Integer>를 int[]로 변환
        int[] emojiResIds = new int[emojiResIdsList.size()];
        for (int i = 0; i < emojiResIdsList.size(); i++) {
            emojiResIds[i] = emojiResIdsList.get(i);
        }

        EmojiAdapter emojiAdapter = new EmojiAdapter(this, emojiResIds);
        emojiGridView.setAdapter(emojiAdapter);

        emojiGridView.setOnItemClickListener((parent, view, position, id) -> {
            int selectedEmoji = emojiResIds[position];
            msg.setText("emoji:" + selectedEmoji);
        });

        builder.setView(emojiPickerView);
        builder.setTitle("이모티콘 선택");
        builder.setNegativeButton("취소", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }



    private void sendEmoji(int emojiResId) {
        // 이모티콘을 메시지로 전송하는 로직 추가
        // 예를 들어, 이모티콘 리소스 ID를 메시지로 변환하여 전송
        ChatRoom.Comment tmpcomment = new ChatRoom.Comment();
        tmpcomment.userid = userData.userid;
        tmpcomment.msg = "emoji:" + emojiResId;
        tmpcomment.time = new SimpleDateFormat("yyyyMMddHHmmssSS").format(new Date());

        dr.child("/" + roomid + "/comments/").push().setValue(tmpcomment);
    }
    public class EmojiAdapter extends BaseAdapter {
        private Context context;
        private int[] emojiIds;

        public EmojiAdapter(Context context, int[] emojiIds) {
            this.context = context;
            this.emojiIds = emojiIds;
        }

        @Override
        public int getCount() {
            return emojiIds.length;
        }

        @Override
        public Object getItem(int position) {
            return emojiIds[position];
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(context).inflate(R.layout.emoji_item, parent, false);
            }

            ImageView imageView = convertView.findViewById(R.id.emoji_image);
            imageView.setImageResource(emojiIds[position]);

            imageView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ((ChatActivity) context).sendEmoji(emojiIds[position]);
                }
            });

            return convertView;
        }
        private void sendEmoji(int emojiResId) {
            ChatRoom.Comment tmpcomment = new ChatRoom.Comment();
            tmpcomment.userid = userData.userid;
            tmpcomment.msg = "emoji:" + emojiResId;
            tmpcomment.time = new SimpleDateFormat("yyyyMMddHHmmssSS", Locale.getDefault()).format(new Date());

            dr.child("/" + roomid + "/comments/").push().setValue(tmpcomment);
        }
    }
    private void setupBarChart(HorizontalBarChart barChart) {
        barChart.getDescription().setEnabled(false);
        barChart.setTouchEnabled(false);
        barChart.getLegend().setEnabled(false);

        XAxis xAxis = barChart.getXAxis();
        xAxis.setDrawAxisLine(false);
        xAxis.setGranularity(1f);
        xAxis.setTextSize(15f);
        xAxis.setGridColor(Color.parseColor("#80E5E5E5"));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);

        YAxis axisLeft = barChart.getAxisLeft();
        axisLeft.setDrawGridLines(false);
        axisLeft.setDrawAxisLine(false);
        axisLeft.setAxisMinimum(0f);
        axisLeft.setAxisMaximum(1000f); // 목표 걸음수
        axisLeft.setGranularity(1f);
        axisLeft.setDrawLabels(false);

        YAxis axisRight = barChart.getAxisRight();
        axisRight.setTextSize(15f);
        axisRight.setDrawLabels(false);
        axisRight.setDrawGridLines(false);
        axisRight.setDrawAxisLine(false);
    }

    private void updateBarCharts() {
        DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("walk").child(userData.userid);
        userRef.child("currentSteps").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int mySteps = snapshot.getValue(Integer.class);
                updateBarChart(myBarChart, mySteps);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });

        if (users.size() > 0) {
            String otherUserId = users.get(0);
            DatabaseReference otherUserRef = FirebaseDatabase.getInstance().getReference("walk").child(otherUserId);
            otherUserRef.child("currentSteps").addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    int otherSteps = snapshot.getValue(Integer.class);
                    updateBarChart(otherBarChart, otherSteps);
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                }
            });
        }
    }

    private void updateBarChart(HorizontalBarChart barChart, int steps) {
        ArrayList<BarEntry> yValues = new ArrayList<>();
        yValues.add(new BarEntry(0, new float[]{steps, 1000 - steps}));

        BarDataSet dataSet = new BarDataSet(yValues, "걸음 수");
        dataSet.setColors(Color.BLUE, Color.RED); // 파란색은 걸음수, 빨간색은 목표 걸음수 대비 남은 걸음수
        dataSet.setDrawValues(true);
        dataSet.setValueTextSize(15);

        BarData data = new BarData(dataSet);
        data.setBarWidth(0.5f);

        barChart.setData(data);
        barChart.invalidate();
    }

    public void settitle(String roomid) {
        dr.child(roomid).child("roomname").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String title = snapshot.getValue().toString();
                Log.d("채팅방명", title);
                roomtitle.setText(title);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
    }

    public ArrayList<ChatRoom.Comment> setChattingroom(String roomid) {
        String folder = getFilesDir().getAbsolutePath() + "/messages/";
        String result = "";
        String[] results;
        ArrayList<ChatRoom.Comment> resultc = new ArrayList<>();

        File check;
        try {
            check = new File(folder);

            if (!check.isDirectory()) {
                return resultc;
            }
            String dir = folder + roomid + "message.txt";
            File file = new File(dir);
            FileInputStream fis = new FileInputStream(file);
            byte[] buffer = new byte[fis.available()];
            fis.read(buffer);
            fis.close();
            result = new String(buffer);
            results = result.split("\n");
            for (int i = 0; i < results.length; i += 3) {
                ChatRoom.Comment tmpc = new ChatRoom.Comment();
                tmpc.userid = results[i];
                tmpc.msg = results[i + 1];
                tmpc.time = results[i + 2];
                resultc.add(tmpc);
                Log.d("채팅 불러오기", tmpc.msg);
            }
            if (resultc.size() != 0) {
                starttime = resultc.get(resultc.size() - 1).time;
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
        return resultc;
    }

    public void sendmsgs() {
        String tmpmsg = msg.getText().toString();
        if (tmpmsg.equals("")) {
            return;
        }

        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddHHmmssSS", Locale.getDefault());
        Date date = new Date(System.currentTimeMillis());
        String now = sdf.format(date);

        ChatRoom.Comment tmpcomment = new ChatRoom.Comment();
        tmpcomment.userid = userData.userid;

        if (tmpmsg.startsWith("emoji:")) {
            tmpcomment.msg = tmpmsg;
        } else {
            tmpcomment.msg = msg.getText().toString();
        }

        tmpcomment.time = now;
        Log.d("채팅 전송", tmpcomment.msg);

        Log.d("채팅 룸아이디", roomid + "");
        dr.child("/" + roomid + "/comments/").push().setValue(tmpcomment);
        msg.getText().clear();
    }

    public void savemsg(String msg) {
        String folder = getFilesDir().getAbsolutePath() + "/messages/";
        String filename = roomid + "message.txt";
        File file_path;
        try {
            file_path = new File(folder);
            if (!file_path.isDirectory()) {
                file_path.mkdirs();
                Log.d("채팅 데이터 저장", "경로 생성");
            }
            FileWriter fileWriter = new FileWriter(folder + filename, true);
            fileWriter.write(msg + "\n");
            Log.d("채팅 저장", msg);
            fileWriter.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void checkuser() {
        valueEventListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Log.d("채팅방", "새로운 참가자 변동");
                Map<String, Object> tmpusers = new HashMap<>();
                tmpusers = (Map<String, Object>) snapshot.getValue();
                for (String s : tmpusers.keySet()) {
                    if (((Boolean) tmpusers.get(s)) && (!users.contains(s))) {
                        users.add(s);
                    }
                }
                loaduserprofile();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        };
        dr.child(roomid).child("userids").addValueEventListener(valueEventListener);
    }

    public void loadlocalprofile() {
        for (String userid : users) {
            String path = getFilesDir().getAbsolutePath() + "/messages/" + roomid + "@" + userid + ".jpg";
            Bitmap bitmap = null;
            bitmap = BitmapFactory.decodeFile(path);
            if (bitmap != null) {
                userimgs.put(userid, bitmap);
            }
        }
    }

    public void savelocalprofile(Bitmap bitmap, String userid) {
        if (bitmap == null) {
            return;
        }

        String path = getFilesDir().getAbsolutePath() + "/messages/";
        File storage = new File(path);
        String filename = roomid + "@" + userid + ".jpg";
        File tempFile = new File(storage, filename);
        try {

            tempFile.createNewFile();
            FileOutputStream out = new FileOutputStream(tempFile);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out);
            out.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void loaduserprofile() {
        for (String s : users) {
            user.document(s).get().addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
                @Override
                public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                    if (task.isSuccessful()) {
                        String urlstr = (String) task.getResult().get("profileImagesmall");
                        if (usernames.get(s) == null) {
                            usernames.put(s, (String) task.getResult().get("appname"));
                        }
                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    URL imgUrl = new URL(urlstr);
                                    HttpURLConnection connection = (HttpURLConnection) imgUrl.openConnection();
                                    connection.setDoInput(true);
                                    connection.connect();
                                    InputStream is = connection.getInputStream();
                                    Bitmap retBitmap = BitmapFactory.decodeStream(is);

                                    if (userimgs.get(s) == null || userimgs.get(s) != retBitmap) {
                                        userimgs.put(s, retBitmap);
                                    }

                                    savelocalprofile(retBitmap, s);
                                    runOnUiThread(new Runnable() {
                                        @Override
                                        public void run() {
                                            msgAdapter.notifyDataSetChanged();
                                            userAdapter.notifyDataSetChanged();
                                        }
                                    });

                                } catch (Exception e) {
                                    e.printStackTrace();
                                }
                            }
                        }).start();
                    }
                }
            });
        }
    }

    public String gettime(String time) {
        String y = time.substring(0, 4);
        String m = time.substring(4, 6);
        String d = time.substring(6, 8);
        String h = time.substring(8, 10);
        String min = time.substring(10, 12);
        return String.format("%s/%s/%s %s:%s", y, m, d, h, min);
    }

    public class MsgAdapter extends BaseAdapter {

        LayoutInflater layoutInflater;
        Context context;
        ArrayList<ChatRoom.Comment> comments = new ArrayList<>();
        String roomid;
        String userid;

        public MsgAdapter(Context context, String roomid, String userid) {
            this.context = context;
            layoutInflater = LayoutInflater.from(context);
            this.roomid = roomid;
            this.userid = userid;
            comments = setChattingroom(roomid);
            getrecentmsg();
        }

        @Override
        public int getCount() {
            return comments.size();
        }

        @Override
        public Object getItem(int i) {
            return null;
        }

        @Override
        public long getItemId(int i) {
            return i;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View view;
            TextView msgitem, timeitem, username;
            ImageView emojiImage = null;  // 초기화
            CircleImageView userimg = null;

            if (comments.get(position).userid.equals(userid)) {
                view = layoutInflater.inflate(R.layout.layout_mymsg, null);
                msgitem = view.findViewById(R.id.msg_mine);
                timeitem = view.findViewById(R.id.time_mine);
                emojiImage = view.findViewById(R.id.emoji_image_mine);
            } else {
                if (position == 0 || (!comments.get(position).userid.equals(comments.get(position - 1).userid))) {
                    view = layoutInflater.inflate(R.layout.layout_othersmsg, null);
                    msgitem = view.findViewById(R.id.msg_others);
                    timeitem = view.findViewById(R.id.time_others);
                    username = view.findViewById(R.id.name_others);
                    emojiImage = view.findViewById(R.id.emoji_image_others);
                    userimg = view.findViewById(R.id.userimg_others);

                    username.setText(usernames.get(comments.get(position).userid));
                    if (userimgs.get(comments.get(position).userid) != null) {
                        userimg.setImageBitmap(userimgs.get(comments.get(position).userid));
                    }
                } else {
                    view = layoutInflater.inflate(R.layout.layout_othersmsg_noprofile, null);
                    msgitem = view.findViewById(R.id.msg_othersno);
                    timeitem = view.findViewById(R.id.time_othersno);
                    emojiImage = view.findViewById(R.id.emoji_image_others);
                }
            }

            if (comments.size() == 0) {
                return layoutInflater.inflate(R.layout.list_layout_empty, null);
            }

            // 메시지가 이모티콘인지 확인하고 설정
            if (comments.get(position).msg.startsWith("emoji:")) {
                int emojiResId = Integer.parseInt(comments.get(position).msg.substring(6));
                if (emojiImage != null) {  // emojiImage가 초기화된 경우에만 설정
                    emojiImage.setImageResource(emojiResId);
                    emojiImage.setVisibility(View.VISIBLE);
                    msgitem.setVisibility(View.GONE);
                }
            } else {
                if (emojiImage != null) {
                    emojiImage.setVisibility(View.GONE);
                }
                msgitem.setText(comments.get(position).msg);
            }

            timeitem.setText(gettime(comments.get(position).time));
            if (userimg != null) {

                userimg.setOnClickListener(new View.OnClickListener() {

                    @Override

                    public void onClick(View view) {

                        Intent intent = new Intent(ChatActivity.this, UserProfileActivity.class);

                        intent.putExtra("userid", comments.get(position).userid);

                        startActivity(intent);

                    }

                });

            }
            return view;
        }


        public void getrecentmsg() {
            childEventListener = new ChildEventListener() {
                @Override
                public void onChildAdded(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {
                    ChatRoom.Comment tmpcomment = snapshot.getValue(ChatRoom.Comment.class);
                    comments.add(tmpcomment);
                    savemsg(tmpcomment.userid);
                    savemsg(tmpcomment.msg);
                    savemsg(tmpcomment.time);
                    notifyDataSetChanged();
                    if (tmpcomment.userid.equals(userData.userid)) {
                        msglist.setSelection(msgAdapter.getCount() - 1);
                    }
                }

                @Override
                public void onChildChanged(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {

                }

                @Override
                public void onChildRemoved(@NonNull DataSnapshot snapshot) {

                }

                @Override
                public void onChildMoved(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {

                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {

                }
            };
            dr.child(roomid).child("comments").orderByChild("time").startAfter(starttime).addChildEventListener(childEventListener);
        }
    }

    public class UserAdapter extends BaseAdapter {

        LayoutInflater layoutInflater;
        Context context;

        public UserAdapter(Context context) {
            this.context = context;
            layoutInflater = LayoutInflater.from(context);
        }

        @Override
        public int getCount() {
            return users.size();
        }

        @Override
        public Object getItem(int i) {
            return null;
        }

        @Override
        public long getItemId(int i) {
            return i;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View view = layoutInflater.inflate(R.layout.layout_chatuser, null);
            View emptyview = layoutInflater.inflate(R.layout.empty_layout, null);
            if (usernames.size() == 0) {
                return emptyview;
            }
            String userid = users.get(position);
            CircleImageView circleImageView = view.findViewById(R.id.userimg_chatlist);
            TextView usernametxt = view.findViewById(R.id.name_chatlist);
            LinearLayout body = view.findViewById(R.id.chatuserlist_body);
            body.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    Intent intent = new Intent(ChatActivity.this, UserProfileActivity.class);
                    intent.putExtra("userid", userid);
                    startActivity(intent);
                }
            });
            circleImageView.setImageBitmap(userimgs.get(userid));
            usernametxt.setText(usernames.get(userid));

            Log.d("유저리스트 콜", usernames.get(userid) + "");

            return view;
        }
    }

    @Override
    public void onDrawerSlide(@NonNull View drawerView, float slideOffset) {

    }

    @Override
    public void onDrawerOpened(@NonNull View drawerView) {
        userAdapter.notifyDataSetChanged();
    }

    @Override
    public void onDrawerClosed(@NonNull View drawerView) {

    }

    @Override
    public void onDrawerStateChanged(int newState) {

    }

    @Override
    protected void onStop() {
        super.onStop();
        dr.child(roomid).child("comments").orderByChild("time").startAfter(starttime).removeEventListener(childEventListener);
        dr.child(roomid).child("userids").removeEventListener(valueEventListener);
    }
}
