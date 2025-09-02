package com.example.walkingmate;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RankingFragment extends Fragment {

    private FirebaseFirestore db = FirebaseFirestore.getInstance();
    private CollectionReference users = db.collection("users");
    private CollectionReference challenges = db.collection("challenge");

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_ranking, container, false);

        // 1등, 2등, 3등 ImageView 및 TextView 참조
        ImageView rankingFirstImage = view.findViewById(R.id.ranking_first_image);
        TextView rankingFirstName = view.findViewById(R.id.ranking_first_name);
        TextView rankingFirstStep = view.findViewById(R.id.ranking_first_step);

        ImageView rankingSecondImage = view.findViewById(R.id.ranking_second_image);
        TextView rankingSecondName = view.findViewById(R.id.ranking_second_name);
        TextView rankingSecondStep = view.findViewById(R.id.ranking_second_step);

        ImageView rankingThirdImage = view.findViewById(R.id.ranking_third_image);
        TextView rankingThirdName = view.findViewById(R.id.ranking_third_name);
        TextView rankingThirdStep = view.findViewById(R.id.ranking_third_step);

        // 4등부터 10등까지의 목록을 참조하여 동적으로 데이터 설정
        LinearLayout rankingList = view.findViewById(R.id.ranking_list);



        // 갱신 버튼 참조 및 클릭 리스너 설정
        ImageButton refreshButton = view.findViewById(R.id.button_refresh);
        refreshButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                loadRankingData(rankingFirstImage, rankingFirstName, rankingFirstStep,
                        rankingSecondImage, rankingSecondName, rankingSecondStep,
                        rankingThirdImage, rankingThirdName, rankingThirdStep,
                        rankingList);
            }
        });

        // 초기 데이터 로드
        loadRankingData(rankingFirstImage, rankingFirstName, rankingFirstStep,
                rankingSecondImage, rankingSecondName, rankingSecondStep,
                rankingThirdImage, rankingThirdName, rankingThirdStep,
                rankingList);

        return view;
    }

    private void loadRankingData(ImageView rankingFirstImage, TextView rankingFirstName, TextView rankingFirstStep,
                                 ImageView rankingSecondImage, TextView rankingSecondName, TextView rankingSecondStep,
                                 ImageView rankingThirdImage, TextView rankingThirdName, TextView rankingThirdStep,
                                 LinearLayout rankingList) {

        // 갱신할 때 기존 리스트를 초기화
        rankingList.removeAllViews();

        challenges.orderBy("step", Query.Direction.DESCENDING).get().addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
            @Override
            public void onComplete(@NonNull Task<QuerySnapshot> task) {
                if (task.isSuccessful()) {
                    List<DocumentSnapshot> challengeDocs = task.getResult().getDocuments();
                    Map<String, DocumentSnapshot> userDocs = new HashMap<>();

                    for (DocumentSnapshot doc : challengeDocs) {
                        String userId = doc.getId();
                        if (!userDocs.containsKey(userId)) {
                            users.document(userId).get().addOnCompleteListener(new OnCompleteListener<DocumentSnapshot>() {
                                @Override
                                public void onComplete(@NonNull Task<DocumentSnapshot> task) {
                                    if (task.isSuccessful()) {
                                        DocumentSnapshot userDoc = task.getResult();
                                        if (userDoc.exists()) {
                                            userDocs.put(userId, userDoc);
                                            if (userDocs.size() == challengeDocs.size()) {
                                                updateUI(challengeDocs, userDocs, rankingFirstImage, rankingFirstName, rankingFirstStep,
                                                        rankingSecondImage, rankingSecondName, rankingSecondStep,
                                                        rankingThirdImage, rankingThirdName, rankingThirdStep,
                                                        rankingList);
                                            }
                                        }
                                    }
                                }
                            });
                        }
                    }
                } else {
                    Log.d("RankingFragment", "Error getting documents: ", task.getException());
                }
            }
        });
    }


    private void updateUI(List<DocumentSnapshot> challengeDocs, Map<String, DocumentSnapshot> userDocs,
                          ImageView rankingFirstImage, TextView rankingFirstName, TextView rankingFirstStep,
                          ImageView rankingSecondImage, TextView rankingSecondName, TextView rankingSecondStep,
                          ImageView rankingThirdImage, TextView rankingThirdName, TextView rankingThirdStep,
                          LinearLayout rankingList) {

        // 랭킹 1등
        if (challengeDocs.size() > 0) {
            DocumentSnapshot firstDoc = challengeDocs.get(0);
            String firstUserId = firstDoc.getId();
            DocumentSnapshot firstUserDoc = userDocs.get(firstUserId);
            if (firstUserDoc != null) {
                String firstName = firstUserDoc.getString("appname");
                String firstImageUrl = firstUserDoc.getString("profileImagesmall");
                int firstStep = firstDoc.getLong("step").intValue(); // step 값을 가져옴
                rankingFirstName.setText(firstName);
                rankingFirstStep.setText(firstStep + " 걸음"); // step 값을 설정하고 "걸음"을 추가
                Glide.with(requireContext()).load(firstImageUrl).into(rankingFirstImage);
            }
        }

        // 랭킹 2등
        if (challengeDocs.size() > 1) {
            DocumentSnapshot secondDoc = challengeDocs.get(1);
            String secondUserId = secondDoc.getId();
            DocumentSnapshot secondUserDoc = userDocs.get(secondUserId);
            if (secondUserDoc != null) {
                String secondName = secondUserDoc.getString("appname");
                String secondImageUrl = secondUserDoc.getString("profileImagesmall");
                int secondStep = secondDoc.getLong("step").intValue(); // step 값을 가져옴
                rankingSecondName.setText(secondName);
                rankingSecondStep.setText(secondStep + " 걸음"); // step 값을 설정하고 "걸음"을 추가
                Glide.with(requireContext()).load(secondImageUrl).into(rankingSecondImage);
            }
        }

        // 랭킹 3등
        if (challengeDocs.size() > 2) {
            DocumentSnapshot thirdDoc = challengeDocs.get(2);
            String thirdUserId = thirdDoc.getId();
            DocumentSnapshot thirdUserDoc = userDocs.get(thirdUserId);
            if (thirdUserDoc != null) {
                String thirdName = thirdUserDoc.getString("appname");
                String thirdImageUrl = thirdUserDoc.getString("profileImagesmall");
                int thirdStep = thirdDoc.getLong("step").intValue(); // step 값을 가져옴
                rankingThirdName.setText(thirdName);
                rankingThirdStep.setText(thirdStep + " 걸음"); // step 값을 설정하고 "걸음"을 추가
                Glide.with(requireContext()).load(thirdImageUrl).into(rankingThirdImage);
            }
        }

        // 4등부터 8등까지 처리
        // 4등부터 8등까지 처리
        for (int i = 3; i < Math.min(8, challengeDocs.size()); i++) {
            DocumentSnapshot doc = challengeDocs.get(i);
            String userId = doc.getId();
            DocumentSnapshot userDoc = userDocs.get(userId);
            if (userDoc != null) {
                View itemView = LayoutInflater.from(requireContext()).inflate(R.layout.ranking_item, rankingList, false);
                ImageView itemImage = itemView.findViewById(R.id.ranking_item_image);
                TextView itemName = itemView.findViewById(R.id.ranking_item_name);
                TextView itemStep = itemView.findViewById(R.id.ranking_item_step);
                TextView itemRank = itemView.findViewById(R.id.ranking_item_rank); // 순위 TextView 추가

                String name = userDoc.getString("appname");
                String imageUrl = userDoc.getString("profileImagesmall");
                int step = doc.getLong("step").intValue(); // step 값을 가져옴

                itemName.setText(name);
                itemStep.setText(step + " 걸음"); // step 값을 설정하고 "걸음"을 추가
                Glide.with(requireContext()).load(imageUrl).into(itemImage);

                // 순위 설정 (4등부터 시작)
                itemRank.setText(String.valueOf(i + 1));

                rankingList.addView(itemView);
            }
        }

// 부족한 항목을 8등까지 맞추기
        int rankingCount = Math.min(8, challengeDocs.size());
        int additionalViews = Math.max(0, 8 - rankingCount); // 부족한 항목 수 계산

        for (int i = 0; i < additionalViews; i++) {
            View itemView = LayoutInflater.from(requireContext()).inflate(R.layout.ranking_item, rankingList, false);
            ImageView itemImage = itemView.findViewById(R.id.ranking_item_image);
            TextView itemName = itemView.findViewById(R.id.ranking_item_name);
            TextView itemStep = itemView.findViewById(R.id.ranking_item_step);
            TextView itemRank = itemView.findViewById(R.id.ranking_item_rank); // 순위 TextView 추가

            itemName.setText("Rank " + (rankingCount + 1 + i));
            itemStep.setText("N/A"); // 기본값 설정
            itemImage.setImageResource(R.drawable.blank_profile);

            // 순위 설정 (빈 항목의 경우 계속 증가하도록 설정)
            itemRank.setText(String.valueOf(rankingCount + 1 + i));

            rankingList.addView(itemView);
        }

    }
}