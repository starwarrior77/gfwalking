package com.example.walkingmate;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import java.util.ArrayList;

public class CoinShopProfile1Activity extends Fragment {
    ListView listView;
    ArrayList<Item> listItems;
    ItemAdapter adapter;
    ImageButton back;
    ArrayList<Integer> authorizedGifs = CoinManager.getAuthorizedGifs();
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_coinshop_profile, container, false);

        CoinManager.initialize(getContext());

        CoinManager.addCoins(100);//테스트용

        back = root.findViewById(R.id.back_coinshopPro);
        back.setOnClickListener(view -> getActivity().finish());

        listView = root.findViewById(R.id.productview);
        listItems = new ArrayList<>();

        listItems.add(new Item(R.drawable.animal_walk1_with, "10"));
        listItems.add(new Item(R.drawable.animal_walk2_with, "20"));
        listItems.add(new Item(R.drawable.animal_walk3_with, "30"));

        adapter = new ItemAdapter(getContext(), listItems, true);
        listView.setAdapter(adapter);

        listView.setOnItemClickListener((parent, view, position, id) -> {
            Item selectedItem = listItems.get(position);
            showPurchaseDialog(selectedItem);
        });
        TextView userNameTextView = root.findViewById(R.id.userNameTextView);
        TextView coinCountTextView = root.findViewById(R.id.coinCountTextView);

        UserData userData = UserData.loadData(getActivity());
        if (userData != null) {
            userNameTextView.setText(userData.nickname);
            coinCountTextView.setText("x " + CoinManager.getCoins());
        }
        Button resetPurchasesButton = new Button(getContext());
        resetPurchasesButton.setText("Reset Purchases");
        resetPurchasesButton.setOnClickListener(v -> {
            CoinManager.clearPurchasedGifs();
            Toast.makeText(getContext(), "Purchased GIFs cleared", Toast.LENGTH_SHORT).show();
        });

        ((LinearLayout) root.findViewById(R.id.fragment_layout)).addView(resetPurchasesButton);


        return root;
    }





    private void showPurchaseDialog(Item item) {
        // 구매 여부 확인
        if (CoinManager.isGifPurchased(item.getImageResId())) {
            Toast.makeText(getContext(), "이미 구매한 상품입니다.", Toast.LENGTH_SHORT).show();
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("구매 확인");
        builder.setMessage(item.getPrice() + " 코인입니다. 구매하시겠습니까?");
        builder.setPositiveButton("예", (dialog, which) -> {
            // 코인 확인
            if (CoinManager.hasEnoughCoins(Integer.parseInt(item.getPrice()))) {
                // 코인 사용
                CoinManager.useCoins(Integer.parseInt(item.getPrice()));

                // 구매한 GIF를 추가하고 상태를 업데이트
                CoinManager.addPurchasedGif(item.getImageResId());
                CoinManager.updateAuthorizedGifs();

                // 감사 메시지 보여주기
                showThankYouDialog();
            } else {
                showNotEnoughCoinsDialog();
            }
        });
        builder.setNegativeButton("아니오", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }

    private void showThankYouDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setMessage("감사합니다");
        builder.setPositiveButton("닫기", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }


    private void showNotEnoughCoinsDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setMessage("코인이 부족합니다");
        builder.setPositiveButton("닫기", (dialog, which) -> dialog.dismiss());
        builder.create().show();
    }
}
