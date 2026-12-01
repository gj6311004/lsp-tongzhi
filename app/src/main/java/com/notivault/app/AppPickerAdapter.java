package com.notivault.app;

import android.graphics.Bitmap;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class AppPickerAdapter extends RecyclerView.Adapter<AppPickerAdapter.VH> {

    public static class AppEntry {
        public String pkg;
        public String label;
        public Bitmap icon;
    }

    public interface Callback {
        void onToggle(String pkg, boolean checked);
    }

    private final List<AppEntry> items = new ArrayList<>();
    private final Set<String> selected;
    private final Callback callback;

    public AppPickerAdapter(Set<String> selected, Callback callback) {
        this.selected = selected;
        this.callback = callback;
    }

    public void submit(List<AppEntry> data) {
        items.clear();
        if (data != null) {
            items.addAll(data);
        }
        notifyDataSetChanged();
    }

    public void refresh() {
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_app, parent, false);
        return new VH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        AppEntry e = items.get(position);
        holder.label.setText(TextUtils.isEmpty(e.label) ? e.pkg : e.label);
        holder.pkg.setText(e.pkg);
        if (e.icon != null) {
            holder.icon.setImageBitmap(e.icon);
        } else {
            holder.icon.setImageResource(R.drawable.ic_app_placeholder);
        }
        holder.check.setChecked(selected.contains(e.pkg));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class VH extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView label;
        final TextView pkg;
        final CheckBox check;

        VH(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.icon);
            label = itemView.findViewById(R.id.label);
            pkg = itemView.findViewById(R.id.pkg);
            check = itemView.findViewById(R.id.check);
            check.setClickable(false);
            check.setFocusable(false);

            itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    int pos = getAdapterPosition();
                    if (pos == RecyclerView.NO_POSITION) {
                        return;
                    }
                    AppEntry e = items.get(pos);
                    boolean nowChecked = !selected.contains(e.pkg);
                    if (nowChecked) {
                        selected.add(e.pkg);
                    } else {
                        selected.remove(e.pkg);
                    }
                    check.setChecked(nowChecked);
                    if (callback != null) {
                        callback.onToggle(e.pkg, nowChecked);
                    }
                }
            });
        }
    }
}
