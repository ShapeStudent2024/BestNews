package com.example.bestnews;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.RequestOptions;
import java.util.List;

public class NewsAdapter extends RecyclerView.Adapter<NewsAdapter.NewsViewHolder> {

    private Context context;
    private List<News> newsList;

    public NewsAdapter(Context context, List<News> newsList) {
        this.context = context;
        this.newsList = newsList;
    }

    @NonNull
    @Override
    public NewsViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_news, parent, false);
        return new NewsViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NewsViewHolder holder, int position) {
        News news = newsList.get(position);

        holder.titleTextView.setText(news.getTitle());
        holder.dateTextView.setText(news.getDate());

        // Show news summary (limit character count)
        String summary = news.getText();
        if (summary.length() > 100) {
            summary = summary.substring(0, 100) + "...";
        }
        holder.summaryTextView.setText(summary);

        // Set category label color and text
        setCategoryColor(holder.categoryTextView, news.getCategory());

        // Load network images using Glide
        loadNewsImage(holder.newsImageView, news.getImage());

        // Click event - jump to news detail page
        holder.itemView.setOnClickListener(v -> {
            Intent detailIntent = new Intent(context, NewsDetailActivity.class);
            detailIntent.putExtra("news", news);
            context.startActivity(detailIntent);
        });
    }

    private void loadNewsImage(ImageView imageView, String imageUrl) {
        RequestOptions requestOptions = new RequestOptions()
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_report_image)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .centerCrop();

        if (imageUrl != null && !imageUrl.isEmpty() &&
                !imageUrl.contains("Image-not-found.png")) {

            Glide.with(context)
                    .load(imageUrl)
                    .apply(requestOptions)
                    .into(imageView);
        } else {
            Glide.with(context)
                    .load(android.R.drawable.ic_menu_gallery)
                    .apply(requestOptions)
                    .into(imageView);
        }
    }

    @Override
    public int getItemCount() {
        return newsList.size();
    }

    private void setCategoryColor(TextView categoryView, String category) {
        switch (category.toLowerCase()) {
            case "local":
                categoryView.setBackgroundColor(context.getResources().getColor(android.R.color.holo_blue_bright));
                categoryView.setText(context.getString(R.string.category_local));
                break;
            case "greater-china":
                categoryView.setBackgroundColor(context.getResources().getColor(android.R.color.holo_red_light));
                categoryView.setText(context.getString(R.string.category_greater_china));
                break;
            case "world-news":
                categoryView.setBackgroundColor(context.getResources().getColor(android.R.color.holo_green_light));
                categoryView.setText(context.getString(R.string.category_world_news));
                break;
            case "finance":
                categoryView.setBackgroundColor(context.getResources().getColor(android.R.color.holo_orange_light));
                categoryView.setText(context.getString(R.string.category_finance));
                break;
            case "sport":
                categoryView.setBackgroundColor(context.getResources().getColor(android.R.color.holo_purple));
                categoryView.setText(context.getString(R.string.category_sport));
                break;
            default:
                categoryView.setBackgroundColor(context.getResources().getColor(android.R.color.darker_gray));
                categoryView.setText(category.toUpperCase());
                break;
        }
    }

    public void updateNews(List<News> newNewsList) {
        this.newsList = newNewsList;
        notifyDataSetChanged();
    }

    static class NewsViewHolder extends RecyclerView.ViewHolder {
        TextView titleTextView, dateTextView, summaryTextView, categoryTextView;
        ImageView newsImageView;

        public NewsViewHolder(@NonNull View itemView) {
            super(itemView);
            titleTextView = itemView.findViewById(R.id.text_news_title);
            dateTextView = itemView.findViewById(R.id.text_news_date);
            summaryTextView = itemView.findViewById(R.id.text_news_summary);
            categoryTextView = itemView.findViewById(R.id.text_news_category);
            newsImageView = itemView.findViewById(R.id.image_news);
        }
    }
}