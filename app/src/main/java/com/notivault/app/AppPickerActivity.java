package com.notivault.app;

import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class AppPickerActivity extends AppCompatActivity implements AppPickerAdapter.Callback {

    private AppPickerAdapter adapter;
    private ProgressBar progress;
    private final Set<String> selected = new HashSet<>();
    private List<AppPickerAdapter.AppEntry> all = new ArrayList<>();
    private String filter = "";
    private TextView summary;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_app_picker);

        ActionBar bar = getSupportActionBar();
        if (bar != null) {
            bar.setDisplayHomeAsUpEnabled(true);
            bar.setTitle(R.string.picker_title);
        }

        selected.addAll(Prefs.getSelected(this));

        RecyclerView listView = findViewById(R.id.list);
        progress = findViewById(R.id.progress);
        summary = findViewById(R.id.summary);
        EditText search = findViewById(R.id.search);
        Button selectAll = findViewById(R.id.btn_select_all);
        Button clearAll = findViewById(R.id.btn_clear_all);
        Button done = findViewById(R.id.btn_done);

        adapter = new AppPickerAdapter(selected, this);
        listView.setLayoutManager(new LinearLayoutManager(this));
        listView.setAdapter(adapter);

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filter = s.toString().trim().toLowerCase(Locale.getDefault());
                applyFilter();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        selectAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                for (AppPickerAdapter.AppEntry e : filtered()) {
                    selected.add(e.pkg);
                }
                persist();
                adapter.refresh();
            }
        });

        clearAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selected.clear();
                persist();
                adapter.refresh();
            }
        });

        done.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        loadAppsAsync();
    }

    private List<AppPickerAdapter.AppEntry> filtered() {
        if (TextUtils.isEmpty(filter)) {
            return all;
        }
        List<AppPickerAdapter.AppEntry> out = new ArrayList<>();
        for (AppPickerAdapter.AppEntry e : all) {
            String label = e.label == null ? "" : e.label.toLowerCase(Locale.getDefault());
            if (label.contains(filter) || e.pkg.toLowerCase(Locale.getDefault()).contains(filter)) {
                out.add(e);
            }
        }
        return out;
    }

    private void applyFilter() {
        adapter.submit(filtered());
        updateSummary();
    }

    private void updateSummary() {
        summary.setText(getString(R.string.picker_summary, selected.size()));
    }

    private void persist() {
        Prefs.setSelected(this, selected);
        updateSummary();
    }

    @Override
    public void onToggle(String pkg, boolean checked) {
        persist();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void loadAppsAsync() {
        progress.setVisibility(View.VISIBLE);
        new Thread(new Runnable() {
            @Override
            public void run() {
                final List<AppPickerAdapter.AppEntry> result = buildAppList();
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        progress.setVisibility(View.GONE);
                        all = result;
                        applyFilter();
                    }
                });
            }
        }).start();
    }

    private List<AppPickerAdapter.AppEntry> buildAppList() {
        PackageManager pm = getPackageManager();
        Set<String> added = new HashSet<>();
        List<AppPickerAdapter.AppEntry> out = new ArrayList<>();

        Intent main = new Intent(Intent.ACTION_MAIN, null);
        main.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> resolved = pm.queryIntentActivities(main, 0);
        for (ResolveInfo ri : resolved) {
            if (ri.activityInfo == null) {
                continue;
            }
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || !added.add(pkg)) {
                continue;
            }
            out.add(entryOf(pm, pkg));
        }

        // 没有桌面入口的应用也允许勾选（部分系统/后台应用）
        for (ApplicationInfo ai : pm.getInstalledApplications(0)) {
            if ((ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0) {
                continue;
            }
            if (ai.packageName.equals(getPackageName()) || !added.add(ai.packageName)) {
                continue;
            }
            out.add(entryOf(pm, ai.packageName));
        }

        Collections.sort(out, new Comparator<AppPickerAdapter.AppEntry>() {
            @Override
            public int compare(AppPickerAdapter.AppEntry a, AppPickerAdapter.AppEntry b) {
                String la = a.label == null ? a.pkg : a.label;
                String lb = b.label == null ? b.pkg : b.label;
                return la.compareToIgnoreCase(lb);
            }
        });
        return out;
    }

    private AppPickerAdapter.AppEntry entryOf(PackageManager pm, String pkg) {
        AppPickerAdapter.AppEntry e = new AppPickerAdapter.AppEntry();
        e.pkg = pkg;
        try {
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            e.label = String.valueOf(pm.getApplicationLabel(ai));
            Drawable drawable = pm.getApplicationIcon(ai);
            e.icon = IconUtils.toBitmap(drawable, 84);
        } catch (Throwable t) {
            e.label = pkg;
        }
        return e;
    }
}
