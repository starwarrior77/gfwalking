package com.example.walkingmate;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import com.bumptech.glide.Glide;

import java.util.List;

public class ItemAdapter extends BaseAdapter {
    private Context context;
    private List<Item> itemList;
    private LayoutInflater inflater;
    private boolean isGif;

    public ItemAdapter(Context context, List<Item> itemList, boolean isGif) {
        this.context = context;
        this.itemList = itemList;
        this.inflater = LayoutInflater.from(context);
        this.isGif = isGif;
    }

    @Override
    public int getCount() {
        return itemList.size();
    }

    @Override
    public Object getItem(int position) {
        return itemList.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder viewHolder;

        if (convertView == null) {
            convertView = inflater.inflate(R.layout.activity_coin_item, parent, false);
            viewHolder = new ViewHolder();
            viewHolder.itemImage = convertView.findViewById(R.id.itemImage);
            viewHolder.itemPrice = convertView.findViewById(R.id.itemPrice);
            convertView.setTag(viewHolder);
        } else {
            viewHolder = (ViewHolder) convertView.getTag();
        }

        Item currentItem = (Item) getItem(position);

        if (currentItem != null) {
            if (isGif) {
                Glide.with(context)
                        .asGif()
                        .load(currentItem.getImageResId())
                        .into(viewHolder.itemImage);
            } else {
                Glide.with(context)
                        .load(currentItem.getImageResId())
                        .into(viewHolder.itemImage);
            }

            viewHolder.itemPrice.setText(currentItem.getPrice());

            // 구매 상태에 따라 UI 업데이트
            if (CoinManager.isGifPurchased(currentItem.getImageResId())) {
                viewHolder.itemPrice.setText("구매 완료");
                // 다른 구매 완료 표시 (예: 버튼 비활성화 등)
            } else {
                viewHolder.itemPrice.setText(currentItem.getPrice());
            }
        }

        return convertView;
    }


    private static class ViewHolder {
        ImageView itemImage;
        TextView itemPrice;
    }
}
