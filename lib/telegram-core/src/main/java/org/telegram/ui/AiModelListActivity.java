package org.telegram.ui;

import android.content.Context;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.chatair.AiModelFetcher;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.CheckBoxCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 从服务商的 OpenAI 兼容 /models 接口拉取模型，勾选后写进本地模型列表。
 * 只读写本地配置 + 一次只读 GET，不改服务端任何东西。
 */
public class AiModelListActivity extends BaseFragment {

    private final static int done_button = 1;

    private final String providerKey;   // OpenAi / Deepseek / Qwen / Bailian
    private final String apiKey;
    private final String server;

    private RecyclerListView listView;
    private StatusAdapter adapter;
    private TextView statusView;

    private final List<String> models = new ArrayList<>();
    private final Set<String> selected = new LinkedHashSet<>();

    public AiModelListActivity(String providerKey, String apiKey, String server) {
        this.providerKey = providerKey;
        this.apiKey = apiKey;
        this.server = server;
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(LocaleController.getString("AiModelListTitle", R.string.AiModelListTitle));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == done_button) {
                    saveSelection();
                }
            }
        });
        ActionBarMenu menu = actionBar.createMenu();
        menu.addItemWithWidth(done_button, R.drawable.ic_ab_done, AndroidUtilities.dp(56),
                LocaleController.getString("Done", R.string.Done));

        FrameLayout frameLayout = new FrameLayout(context);
        fragmentView = frameLayout;
        frameLayout.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));

        listView = new RecyclerListView(context);
        listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));
        listView.setVerticalScrollBarEnabled(false);
        listView.setAdapter(adapter = new StatusAdapter(context));
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        listView.setOnItemClickListener((view, position, x, y) -> {
            if (position < 0 || position >= models.size()) return;
            String id = models.get(position);
            if (!selected.remove(id)) selected.add(id);
            adapter.notifyItemChanged(position);
        });

        statusView = new TextView(context);
        statusView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        statusView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText8));
        statusView.setGravity(Gravity.CENTER);
        statusView.setText(LocaleController.getString("AiModelListLoading", R.string.AiModelListLoading));
        frameLayout.addView(statusView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER, 24, 0, 24, 0));

        loadSelected();
        loadModels();
        return fragmentView;
    }

    private void loadSelected() {
        String raw = UserConfig.getInstance(currentAccount).getExtraModels(providerKey);
        if (!TextUtils.isEmpty(raw)) {
            selected.addAll(Arrays.asList(raw.split("\n")));
        }
    }

    private void loadModels() {
        new Thread(() -> {
            AiModelFetcher.Result result = AiModelFetcher.fetch(server, apiKey);
            AndroidUtilities.runOnUIThread(() -> {
                if (getParentActivity() == null || fragmentView == null) return;
                models.clear();
                models.addAll(result.models);
                if (models.isEmpty()) {
                    statusView.setVisibility(View.VISIBLE);
                    statusView.setText(result.error != null
                            ? LocaleController.getString("AiModelListFailed", R.string.AiModelListFailed) + "\n" + result.error
                            : LocaleController.getString("AiModelListEmpty", R.string.AiModelListEmpty));
                } else {
                    statusView.setVisibility(View.GONE);
                }
                adapter.notifyDataSetChanged();
            });
        }).start();
    }

    private void saveSelection() {
        StringBuilder sb = new StringBuilder();
        for (String id : selected) {
            if (TextUtils.isEmpty(id)) continue;
            if (sb.length() > 0) sb.append("\n");
            sb.append(id);
        }
        UserConfig.getInstance(currentAccount).setExtraModels(providerKey, sb.toString());
        finishFragment();
    }

    private class StatusAdapter extends RecyclerListView.SelectionAdapter {

        private final Context mContext;

        StatusAdapter(Context context) {
            mContext = context;
        }

        @Override
        public int getItemCount() {
            return models.size();
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            return true;
        }

        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            CheckBoxCell cell = new CheckBoxCell(mContext, 4, getResourceProvider());
            cell.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            return new RecyclerListView.Holder(cell);
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            CheckBoxCell cell = (CheckBoxCell) holder.itemView;
            String id = models.get(position);
            cell.setText(id, "", selected.contains(id), false);
        }
    }
}