package org.telegram.ui;

import android.content.Context;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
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
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.CheckBoxCell;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 从服务商拉取模型列表，勾选写进本地；已添加的条目可长按改名（显示名）或删除。
 * 存储格式：每行 {@code id} 或 {@code id<TAB>别名}，id 永远是发给服务端的真名。
 */
public class AiModelListActivity extends BaseFragment {

    private final static int done_button = 1;

    private final String providerKey;   // OpenAi / Deepseek / Qwen / Bailian / Google / Claude
    private final String apiKey;
    private final String server;
    private final int protocol;

    private RecyclerListView listView;
    private StatusAdapter adapter;
    private TextView statusView;

    private final List<String> models = new ArrayList<>();
    /** id -> 显示别名（可为空串） */
    private final LinkedHashMap<String, String> selected = new LinkedHashMap<>();

    public AiModelListActivity(String providerKey, String apiKey, String server, int protocol) {
        this.providerKey = providerKey;
        this.apiKey = apiKey;
        this.server = server;
        this.protocol = protocol;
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
            String id = idAt(position);
            if (TextUtils.isEmpty(id)) return;
            if (selected.containsKey(id)) {
                selected.remove(id);
            } else {
                selected.put(id, "");
            }
            adapter.notifyDataSetChanged();
        });
        listView.setOnItemLongClickListener((view, position) -> {
            String id = idAt(position);
            if (TextUtils.isEmpty(id) || !selected.containsKey(id)) return false;
            showManageDialog(id);
            return true;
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

    private String idAt(int position) {
        if (position < 0 || position >= models.size()) return null;
        return models.get(position);
    }

    private void loadSelected() {
        String raw = UserConfig.getInstance(currentAccount).getExtraModels(providerKey);
        if (TextUtils.isEmpty(raw)) return;
        for (String line : raw.split("\n")) {
            if (TextUtils.isEmpty(line)) continue;
            String id = line;
            String alias = "";
            int tab = line.indexOf('\t');
            if (tab >= 0) {
                id = line.substring(0, tab);
                alias = line.substring(tab + 1);
            }
            if (!TextUtils.isEmpty(id)) selected.put(id, alias);
        }
    }

    private void loadModels() {
        new Thread(() -> {
            AiModelFetcher.Result result = AiModelFetcher.fetch(server, apiKey, protocol);
            AndroidUtilities.runOnUIThread(() -> {
                if (getParentActivity() == null || fragmentView == null) return;
                models.clear();
                // 已保存的模型即使这次没拉回来也要能看见、能删能改名
                for (String id : selected.keySet()) models.add(id);
                for (String id : result.models) {
                    if (!models.contains(id)) models.add(id);
                }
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

    private void showManageDialog(String id) {
        if (getParentActivity() == null) return;
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(id);
        builder.setItems(new CharSequence[]{
                LocaleController.getString("AiModelRename", R.string.AiModelRename),
                LocaleController.getString("AiModelDelete", R.string.AiModelDelete)
        }, (dialog, which) -> {
            if (which == 0) {
                showRenameDialog(id);
            } else {
                selected.remove(id);
                adapter.notifyDataSetChanged();
            }
        });
        builder.setNegativeButton(LocaleController.getString("Cancel", R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void showRenameDialog(String id) {
        if (getParentActivity() == null) return;
        Context context = getParentActivity();
        final EditTextBoldCursor editText = new EditTextBoldCursor(context);
        editText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17);
        editText.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        editText.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        editText.setHint(id);
        editText.setSingleLine(true);
        editText.setInputType(InputType.TYPE_CLASS_TEXT);
        editText.setBackground(null);
        editText.setText(selected.get(id) == null ? "" : selected.get(id));

        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(AndroidUtilities.dp(24), 0, AndroidUtilities.dp(24), 0);
        TextView hint = new TextView(context);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        hint.setTextColor(Theme.getColor(Theme.key_dialogTextGray2));
        hint.setText(LocaleController.getString("AiModelRenameHint", R.string.AiModelRenameHint));
        container.addView(hint, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 6));
        container.addView(editText, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 4));

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(LocaleController.getString("AiModelRename", R.string.AiModelRename));
        builder.setView(container);
        builder.setPositiveButton(LocaleController.getString("OK", R.string.OK), (dialog, which) -> {
            String alias = editText.getText().toString().trim();
            selected.put(id, alias.equals(id) ? "" : alias);
            adapter.notifyDataSetChanged();
        });
        builder.setNegativeButton(LocaleController.getString("Cancel", R.string.Cancel), null);
        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(d -> {
            editText.requestFocus();
            AndroidUtilities.showKeyboard(editText);
        });
        showDialog(dialog);
    }

    private void saveSelection() {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : selected.entrySet()) {
            String id = entry.getKey();
            if (TextUtils.isEmpty(id)) continue;
            if (sb.length() > 0) sb.append("\n");
            sb.append(id);
            String alias = entry.getValue();
            if (!TextUtils.isEmpty(alias)) sb.append('\t').append(alias.replace("\n", " "));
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
            String alias = selected.get(id);
            String text = id;
            String value = "";
            if (alias != null && !alias.isEmpty()) {
                text = alias;
                value = id;
            }
            cell.setText(text, value, selected.containsKey(id), false);
        }
    }
}