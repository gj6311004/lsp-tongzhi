package com.notivault.app;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity implements RecordAdapter.Callback {

    private static final int LIST_LIMIT = 3000;

    private RecordAdapter adapter;
    private TextView emptyView;
    private View banner;
    private String query = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        RecyclerView listView = findViewById(R.id.list);
        emptyView = findViewById(R.id.empty);
        banner = findViewById(R.id.banner);
        EditText search = findViewById(R.id.search);
        Button grant = findViewById(R.id.btn_grant);

        adapter = new RecordAdapter(this);
        listView.setLayoutManager(new LinearLayoutManager(this));
        listView.setAdapter(adapter);
        listView.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));

        grant.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openListenerSettings();
            }
        });

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                query = s.toString().trim();
                reload();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean enabled = NotificationManagerCompat.getEnabledListenerPackages(this)
                .contains(getPackageName());
        banner.setVisibility(enabled ? View.GONE : View.VISIBLE);
        reload();
    }

    private void reload() {
        DbHelper db = DbHelper.get(this);
        boolean searching = !TextUtils.isEmpty(query);
        // 平时只加载最近 N 条保证流畅；搜索时不限条数，几年前的记录也能翻到
        List<Record> data = db.list(query, searching ? 0 : LIST_LIMIT);
        adapter.submit(data);
        boolean empty = data.isEmpty();
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        emptyView.setText(searching ? R.string.empty_search : R.string.empty_text);

        androidx.appcompat.app.ActionBar bar = getSupportActionBar();
        if (bar != null) {
            int total = db.count();
            if (total == 0) {
                bar.setSubtitle(null);
            } else if (searching) {
                bar.setSubtitle(getString(R.string.subtitle_search, data.size(), total));
            } else {
                bar.setSubtitle(getString(R.string.subtitle_count, total));
            }
        }
    }

    private void openListenerSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        } catch (Throwable t) {
            Toast.makeText(this, R.string.open_settings_failed, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_apps) {
            startActivity(new Intent(this, AppPickerActivity.class));
            return true;
        }
        if (id == R.id.action_export) {
            exportCsv();
            return true;
        }
        if (id == R.id.action_clear) {
            confirmClear();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onItemClick(Record r) {
        StringBuilder sb = new StringBuilder();
        sb.append("应用：").append(TextUtils.isEmpty(r.appLabel) ? r.pkg : r.appLabel)
                .append("（").append(r.pkg).append("）\n");
        sb.append("时间：")
                .append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                        .format(new Date(r.postedAt)))
                .append("\n");
        if (!TextUtils.isEmpty(r.category)) {
            sb.append("类别：").append(r.category).append("\n");
        }
        if (!TextUtils.isEmpty(r.subText)) {
            sb.append("副标题：").append(r.subText).append("\n");
        }
        sb.append("\n标题：").append(TextUtils.isEmpty(r.title) ? "(无)" : r.title);
        sb.append("\n\n内容：\n").append(TextUtils.isEmpty(r.body) ? "(无)" : r.body);

        final String text = sb.toString();
        new AlertDialog.Builder(this)
                .setTitle(R.string.detail_title)
                .setMessage(text)
                .setPositiveButton(R.string.copy, (dialog, which) -> {
                    ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(ClipData.newPlainText("notification", text));
                        Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(R.string.close, null)
                .show();
    }

    @Override
    public void onItemLongClick(final Record r) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_title)
                .setMessage(R.string.delete_confirm)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    DbHelper.get(this).delete(r.id);
                    reload();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void confirmClear() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.clear_title)
                .setMessage(R.string.clear_confirm)
                .setPositiveButton(R.string.clear_ok, (dialog, which) -> {
                    DbHelper.get(this).deleteAll();
                    reload();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void exportCsv() {
        List<Record> data = DbHelper.get(this).list(null, 200000);
        if (data.isEmpty()) {
            Toast.makeText(this, R.string.export_empty, Toast.LENGTH_SHORT).show();
            return;
        }
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        StringBuilder sb = new StringBuilder();
        sb.append("时间,应用,包名,标题,内容,副标题\n");
        for (Record r : data) {
            sb.append(csv(fmt.format(new Date(r.postedAt)))).append(',')
                    .append(csv(r.appLabel)).append(',')
                    .append(csv(r.pkg)).append(',')
                    .append(csv(r.title)).append(',')
                    .append(csv(r.body)).append(',')
                    .append(csv(r.subText)).append('\n');
        }
        try {
            File dir = new File(getCacheDir(), "exports");
            if (!dir.exists()) {
                dir.mkdirs();
            }
            String name = "notivault_"
                    + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date())
                    + ".csv";
            File out = new File(dir, name);
            FileOutputStream fos = new FileOutputStream(out);
            fos.write(0xEF);
            fos.write(0xBB);
            fos.write(0xBF);
            OutputStreamWriter writer = new OutputStreamWriter(fos, "UTF-8");
            writer.write(sb.toString());
            writer.close();

            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", out);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/csv");
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.putExtra(Intent.EXTRA_SUBJECT, "NotiVault 通知记录");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent, getString(R.string.export)));
        } catch (Throwable t) {
            Toast.makeText(this, getString(R.string.export_failed) + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private static String csv(String value) {
        if (value == null) {
            return "";
        }
        String v = value.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ');
        if (v.indexOf(',') >= 0 || v.indexOf('"') >= 0) {
            v = "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }
}
