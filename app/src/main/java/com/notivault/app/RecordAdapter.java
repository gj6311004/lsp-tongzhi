package com.notivault.app;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.text.TextUtils;
import android.util.LruCache;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class RecordAdapter extends RecyclerView.Adapter<RecordAdapter.VH> {

    public interface Callback {
        void onItemClick(Record record);

        void onItemLongClick(Record record);
    }

    private final List<Record> items = new ArrayList<>();
    private final Callback callback;
    private final LruCache<String, Bitmap> iconCache = new LruCache<String, Bitmap>(6 * 1024 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };

    public RecordAdapter(Callback callback) {
        this.callback = callback;
        setHasStableIds(false);
    }

    public void submit(List<Record> data) {
        items.clear();
        if (data != null) {
            items.addAll(data);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_record, parent, false);
        return new VH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Record r = items.get(position);

        if (TextUtils.isEmpty(r.title)) {
            holder.title.setText(R.string.untitled);
            holder.title.setTextColor(0xFF9E9E9E);
        } else {
            holder.title.setText(r.title);
            holder.title.setTextColor(0xFF212121);
        }

        holder.body.setText(TextUtils.isEmpty(r.body) ? "" : r.body);
        holder.body.setVisibility(TextUtils.isEmpty(r.body) ? View.GONE : View.VISIBLE);

        StringBuilder meta = new StringBuilder();
        meta.append(TextUtils.isEmpty(r.appLabel) ? r.pkg : r.appLabel);
        if (!TextUtils.isEmpty(r.subText)) {
            meta.append(" · ").append(r.subText);
        }
        meta.append("  ").append(formatTime(r.postedAt));
        holder.meta.setText(meta.toString());

        Bitmap bitmap = null;
        if (!TextUtils.isEmpty(r.iconPath)) {
            bitmap = iconCache.get(r.iconPath);
            if (bitmap == null) {
                bitmap = BitmapFactory.decodeFile(r.iconPath);
                if (bitmap != null) {
                    iconCache.put(r.iconPath, bitmap);
                }
            }
        }
        if (bitmap != null) {
            holder.icon.setImageBitmap(bitmap);
        } else {
            holder.icon.setImageResource(R.drawable.ic_app_placeholder);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static String formatTime(long time) {
        Calendar now = Calendar.getInstance();
        Calendar then = Calendar.getInstance();
        then.setTimeInMillis(time);
        boolean sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR)
                && now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR);
        String pattern = sameDay ? "HH:mm:ss" : "MM-dd HH:mm";
        return new SimpleDateFormat(pattern, Locale.getDefault()).format(new Date(time));
    }

    class VH extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView title;
        final TextView body;
        final TextView meta;

        VH(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.icon);
            title = itemView.findViewById(R.id.title);
            body = itemView.findViewById(R.id.body);
            meta = itemView.findViewById(R.id.meta);

            itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    int pos = getAdapterPosition();
                    if (pos != RecyclerView.NO_POSITION && callback != null) {
                        callback.onItemClick(items.get(pos));
                    }
                }
            });
            itemView.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    int pos = getAdapterPosition();
                    if (pos != RecyclerView.NO_POSITION && callback != null) {
                        callback.onItemLongClick(items.get(pos));
                        return true;
                    }
                    return false;
                }
            });
        }
    }
}
