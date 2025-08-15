package com.example.bestnews;

import android.os.Parcel;
import android.os.Parcelable;

public class News implements Parcelable {
    private String category;
    private String created_at;
    private String date;
    private int id;
    private String image;
    private String text;
    private String title;
    private String url;

    // 构造函数
    public News() {}

    public News(String category, String created_at, String date, int id,
                String image, String text, String title, String url) {
        this.category = category;
        this.created_at = created_at;
        this.date = date;
        this.id = id;
        this.image = image;
        this.text = text;
        this.title = title;
        this.url = url;
    }

    // Parcelable构造函数
    protected News(Parcel in) {
        category = in.readString();
        created_at = in.readString();
        date = in.readString();
        id = in.readInt();
        image = in.readString();
        text = in.readString();
        title = in.readString();
        url = in.readString();
    }

    public static final Creator<News> CREATOR = new Creator<News>() {
        @Override
        public News createFromParcel(Parcel in) {
            return new News(in);
        }

        @Override
        public News[] newArray(int size) {
            return new News[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(category);
        dest.writeString(created_at);
        dest.writeString(date);
        dest.writeInt(id);
        dest.writeString(image);
        dest.writeString(text);
        dest.writeString(title);
        dest.writeString(url);
    }

    // Getter和Setter方法
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getCreated_at() { return created_at; }
    public void setCreated_at(String created_at) { this.created_at = created_at; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
}