package com.example.walkingmate;

public class Item {
    private int imageResId;
    private String price;

    public Item(int imageResId, String price) {
        this.imageResId = imageResId;
        this.price = price;
    }

    public int getImageResId() {
        return imageResId;
    }

    public String getPrice() {
        return price;
    }
}

