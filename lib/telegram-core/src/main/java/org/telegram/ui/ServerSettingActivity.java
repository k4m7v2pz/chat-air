package org.telegram.ui;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import org.telegram.chatair.AiModelFetcher;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeDescription;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.ShadowSectionCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextDetailSettingsCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

/**
 * Created by flyun on 2023/7/13.
 */
public class ServerSettingActivity extends BaseFragment implements NotificationCenter.NotificationCenterDelegate {

    private RecyclerListView listView;
    private ListAdapter adapter;
    private LinearLayoutManager layoutManager;

    private int openAiHeaderRow;
    private int apiKeyRow;
    private int apiServerRow;
    private int openAiSectionRow;

    private int googleHeaderRow;
    private int apiKeyGoogleRow;
    private int apiServerGoogleRow;
    private int googleSectionRow;

    private int claudeHeaderRow;
    private int apiKeyClaudeRow;
    private int apiServerClaudeRow;
    private int claudeSectionRow;

    private int deepseekHeaderRow;
    private int apiKeyDeepseekRow;
    private int apiServerDeepseekRow;
    private int deepseekSectionRow;

    private int openAiModelsRow;
    private int googleModelsRow;   // 占位，Gemini 非 OpenAI 兼容，暂不使用
    private int claudeModelsRow;   // 占位，Claude 走 anthropic 协议，暂不使用
    private int deepseekEffortRow;
    private int deepseekModelsRow;
    private int qwenModelsRow;
    private int bailianModelsRow;
    private int atomgitModelsRow;

    private int bailianHeaderRow;
    private int apiKeyBailianRow;
    private int apiServerBailianRow;
    private int bailianSectionRow;

    private int qwenHeaderRow;
    private int apiKeyQwenRow;
    private int apiServerQwenRow;
    private int qwenSectionRow;

    private int atomgitHeaderRow;
    private int apiKeyAtomgitRow;
    private int apiServerAtomgitRow;
    private int atomgitSectionRow;

    private int rowCount = 0;

    /** Gemini / Claude 两组在 UI 上隐藏（代码保留，说明见 docs/model-providers.md） */
    public static final boolean SHOW_GEMINI_CLAUDE = false;

    @Override
    public boolean onFragmentCreate() {

        getNotificationCenter().addObserver(this, NotificationCenter.updateInterfaces);
        getNotificationCenter().addObserver(this, NotificationCenter.updateDeepseekApiKey);
        getNotificationCenter().addObserver(this, NotificationCenter.updateDeepseekApiServer);

        openAiHeaderRow = rowCount++;
        apiServerRow = rowCount++;
        apiKeyRow = rowCount++;
        openAiModelsRow = rowCount++;
        openAiSectionRow = rowCount++;
        googleModelsRow = -1;   // 在下方 Gemini 组里具体排
        claudeModelsRow = -1;

        if (SHOW_GEMINI_CLAUDE) {
            googleHeaderRow = rowCount++;
            apiServerGoogleRow = rowCount++;
            apiKeyGoogleRow = rowCount++;
            googleModelsRow = rowCount++;
            googleSectionRow = rowCount++;

            claudeHeaderRow = rowCount++;
            apiServerClaudeRow = rowCount++;
            apiKeyClaudeRow = rowCount++;
            claudeModelsRow = rowCount++;
            claudeSectionRow = rowCount++;
        } else {
            googleHeaderRow = -1;
            apiServerGoogleRow = -1;
            apiKeyGoogleRow = -1;
            claudeHeaderRow = -1;
            apiServerClaudeRow = -1;
            apiKeyClaudeRow = -1;
            claudeModelsRow = -1;
            claudeSectionRow = -1;
        }

        deepseekHeaderRow = rowCount++;
        apiServerDeepseekRow = rowCount++;
        apiKeyDeepseekRow = rowCount++;
        deepseekEffortRow = rowCount++;
        deepseekModelsRow = rowCount++;
        deepseekSectionRow = rowCount++;

        qwenHeaderRow = rowCount++;
        apiServerQwenRow = rowCount++;
        apiKeyQwenRow = rowCount++;
        qwenModelsRow = rowCount++;
        qwenSectionRow = rowCount++;

        bailianHeaderRow = rowCount++;
        apiServerBailianRow = rowCount++;
        apiKeyBailianRow = rowCount++;
        bailianModelsRow = rowCount++;
        bailianSectionRow = rowCount++;

        atomgitHeaderRow = rowCount++;
        apiServerAtomgitRow = rowCount++;
        apiKeyAtomgitRow = rowCount++;
        atomgitModelsRow = rowCount++;
        atomgitSectionRow = rowCount++;
        return super.onFragmentCreate();
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        getNotificationCenter().removeObserver(this, NotificationCenter.updateInterfaces);
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(LocaleController.getString("ApiServerSetting", R.string.ApiServerSetting));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        fragmentView = new FrameLayout(context);
        FrameLayout frameLayout = (FrameLayout) fragmentView;
        frameLayout.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));

        listView = new RecyclerListView(context);
        listView.setItemAnimator(null);
        listView.setLayoutAnimation(null);
        listView.setLayoutManager(layoutManager = new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false) {
            @Override
            public boolean supportsPredictiveItemAnimations() {
                return false;
            }
        });
        listView.setVerticalScrollBarEnabled(false);
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        listView.setAdapter(adapter = new ListAdapter(context));

        //点击
        listView.setOnItemClickListener((view, position, x, y) ->{

            if (getParentActivity() == null) {
                return;
            }

            if (position == apiKeyRow) {
                presentFragment(new ChangeApiKeyActivity(getResourceProvider()));
                AndroidUtilities.logEvent("ChangeApiKey", "");

            } else if (position == apiServerRow){
                presentFragment(new ChangeApiServerActivity(getResourceProvider()));
                AndroidUtilities.logEvent("ChangeApiServer", "");
            } else if (position == apiKeyGoogleRow) {
                presentFragment(new ChangeGoogleApiKeyActivity(getResourceProvider()));
                AndroidUtilities.logEvent("ChangeGoogleApiKey", "");
            } else if (position == apiServerGoogleRow){
                presentFragment(new ChangeGoogleApiServerActivity(getResourceProvider()));
                AndroidUtilities.logEvent("ChangeGoogleApiServer", "");
            } else if (position == apiKeyClaudeRow) {
                presentFragment(new ChangeClaudeApiKeyActivity(getResourceProvider()));
                AndroidUtilities.logEvent("ChangeClaudeApiKey", "");
            } else if (position == apiServerClaudeRow){
                presentFragment(new ChangeClaudeApiServerActivity(getResourceProvider()));
                AndroidUtilities.logEvent("ChangeClaudeApiServer", "");
            } else if (position == apiKeyDeepseekRow) {
                presentFragment(new ChangeDeepseekApiKeyActivity(getResourceProvider()));
                AndroidUtilities.logEvent("ChangeDeepseekApiKey", "");
            } else if (position == apiServerDeepseekRow){
                presentFragment(new ChangeDeepseekApiServerActivity(getResourceProvider()));
                AndroidUtilities.logEvent("ChangeDeepseekApiServer", "");
            } else if (position == apiKeyQwenRow) {
                presentFragment(new ChangeQwenApiKeyActivity(getResourceProvider()));
                AndroidUtilities.logEvent("ChangeQwenApiKey", "");
            } else if (position == apiServerQwenRow){
                presentFragment(new ChangeQwenApiServerActivity(getResourceProvider()));
                AndroidUtilities.logEvent("ChangeQwenApiServer", "");
            } else if (position == apiKeyBailianRow) {
                presentFragment(new ChangeBailianApiKeyActivity(getResourceProvider()));
                AndroidUtilities.logEvent("ChangeBailianApiKey", "");
            } else if (position == apiServerBailianRow){
                presentFragment(new ChangeBailianApiServerActivity(getResourceProvider()));
                AndroidUtilities.logEvent("ChangeBailianApiServer", "");
            } else if (position == apiKeyAtomgitRow) {
                presentFragment(new ChangeAtomgitApiKeyActivity(getResourceProvider()));
                AndroidUtilities.logEvent("ChangeAtomgitApiKey", "");
            } else if (position == apiServerAtomgitRow){
                presentFragment(new ChangeAtomgitApiServerActivity(getResourceProvider()));
                AndroidUtilities.logEvent("ChangeAtomgitApiServer", "");
            } else if (position == atomgitModelsRow) {
                presentFragment(new AiModelListActivity("Atomgit",
                        UserConfig.getInstance(currentAccount).apiKeyAtomgit,
                        UserConfig.getInstance(currentAccount).getApiServerAtomgit(),
                        AiModelFetcher.PROTOCOL_OPENAI));
            } else if (position == openAiModelsRow) {
                presentFragment(new AiModelListActivity("OpenAi",
                        UserConfig.getInstance(currentAccount).apiKey,
                        UserConfig.getInstance(currentAccount).apiServer,
                        AiModelFetcher.PROTOCOL_OPENAI));
            } else if (position == googleModelsRow) {
                presentFragment(new AiModelListActivity("Google",
                        UserConfig.getInstance(currentAccount).apiKeyGoogle,
                        UserConfig.getInstance(currentAccount).apiServerGoogle,
                        AiModelFetcher.PROTOCOL_GEMINI));
            } else if (position == claudeModelsRow) {
                presentFragment(new AiModelListActivity("Claude",
                        UserConfig.getInstance(currentAccount).apiKeyClaude,
                        UserConfig.getInstance(currentAccount).apiServerClaude,
                        AiModelFetcher.PROTOCOL_ANTHROPIC));
            } else if (position == deepseekEffortRow) {
                adapter.showDeepseekEffortDialog();
            } else if (position == deepseekModelsRow) {
                presentFragment(new AiModelListActivity("Deepseek",
                        UserConfig.getInstance(currentAccount).apiKeyDeepseek,
                        UserConfig.getInstance(currentAccount).apiServerDeepseek,
                        AiModelFetcher.PROTOCOL_OPENAI));
            } else if (position == qwenModelsRow) {
                presentFragment(new AiModelListActivity("Qwen",
                        UserConfig.getInstance(currentAccount).apiKeyQwen,
                        UserConfig.getInstance(currentAccount).apiServerQwen,
                        AiModelFetcher.PROTOCOL_OPENAI));
            } else if (position == bailianModelsRow) {
                presentFragment(new AiModelListActivity("Bailian",
                        UserConfig.getInstance(currentAccount).apiKeyBailian,
                        UserConfig.getInstance(currentAccount).getApiServerBailian(),
                        AiModelFetcher.PROTOCOL_OPENAI));
            }

        });

        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        // 从密钥/模型页返回后要重新绑定，否则这一页还显示「无」
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private class ListAdapter extends RecyclerListView.SelectionAdapter {

        private final Context mContext;
        private final static int
                VIEW_TYPE_HEADER = 1,
                VIEW_TYPE_SELECT = 2,
                VIEW_TYPE_DETAIL_TIPS = 3,
                VIEW_TYPE_SHADOW = 4,
                VIEW_TYPE_TEXT_DETAIL = 5;

        public ListAdapter(Context context) {
            mContext = context;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int type = holder.getItemViewType();
            return type != VIEW_TYPE_HEADER && type != VIEW_TYPE_SHADOW;
        }

        @Override
        public int getItemCount() {
            return rowCount;
        }

        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view;
            switch (viewType) {
                case VIEW_TYPE_HEADER: {
                    view = new HeaderCell(mContext);
                    view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                    break;
                }
                case VIEW_TYPE_TEXT_DETAIL:
                    view = new TextDetailSettingsCell(mContext);
                    view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
                    break;
                case VIEW_TYPE_SHADOW: {
                    view = new ShadowSectionCell(mContext);
                    break;
                }
                default: {
                    view = new TextInfoPrivacyCell(mContext);
                    break;
                }
            }
            return new RecyclerListView.Holder(view);
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            switch (holder.getItemViewType()) {
                case VIEW_TYPE_HEADER: {
                    HeaderCell headerCell = (HeaderCell) holder.itemView;
                    if (position == openAiHeaderRow) {
                        headerCell.setText(LocaleController.getString("ApiGroupOpenAI", R.string.ApiGroupOpenAI));
                    } else if (position == googleHeaderRow) {
                        headerCell.setText(LocaleController.getString("ApiGroupGemini", R.string.ApiGroupGemini));
                    } else if (position == claudeHeaderRow) {
                        headerCell.setText(LocaleController.getString("ApiGroupClaude", R.string.ApiGroupClaude));
                    } else if (position == deepseekHeaderRow) {
                        headerCell.setText(LocaleController.getString("ApiGroupDeepSeek", R.string.ApiGroupDeepSeek));
                    } else if (position == qwenHeaderRow) {
                        headerCell.setText(LocaleController.getString("ApiGroupQwen", R.string.ApiGroupQwen));
                    } else if (position == bailianHeaderRow) {
                        headerCell.setText(LocaleController.getString("ApiGroupBailian", R.string.ApiGroupBailian));
                    } else if (position == atomgitHeaderRow) {
                        headerCell.setText(LocaleController.getString("ApiGroupAtomgit", R.string.ApiGroupAtomgit));
                    }
                    break;
                }
                case VIEW_TYPE_SHADOW:
                    View sectionCell = holder.itemView;
                    sectionCell.setTag(position);
                    sectionCell.setBackgroundDrawable(Theme.getThemedDrawable(mContext, R.drawable.greydivider, getThemedColor(Theme.key_windowBackgroundGrayShadow)));
                    break;
                case VIEW_TYPE_TEXT_DETAIL: {
                    TextDetailSettingsCell settingsCell = (TextDetailSettingsCell) holder.itemView;
                    settingsCell.setMultilineDetail(true);
                    if (position == apiServerRow) {
                        bindServerCell(settingsCell, UserConfig.getInstance(currentAccount).apiServer, true);
                    } else if (position == apiKeyRow) {
                        bindKeyCell(settingsCell, UserConfig.getInstance(currentAccount).apiKey, false);
                    } else if (position == apiServerGoogleRow) {
                        bindServerCell(settingsCell, UserConfig.getInstance(currentAccount).apiServerGoogle, true);
                    } else if (position == apiKeyGoogleRow) {
                        bindKeyCell(settingsCell, UserConfig.getInstance(currentAccount).apiKeyGoogle, false);
                    } else if (position == apiServerClaudeRow) {
                        bindServerCell(settingsCell, UserConfig.getInstance(currentAccount).apiServerClaude, true);
                    } else if (position == apiKeyClaudeRow) {
                        bindKeyCell(settingsCell, UserConfig.getInstance(currentAccount).apiKeyClaude, false);
                    } else if (position == apiServerDeepseekRow) {
                        bindServerCell(settingsCell, UserConfig.getInstance(currentAccount).apiServerDeepseek, true);
                    } else if (position == openAiModelsRow) {
                        bindModelsCell(settingsCell, "OpenAi");
                    } else if (position == googleModelsRow) {
                        bindModelsCell(settingsCell, "Google");
                    } else if (position == claudeModelsRow) {
                        bindModelsCell(settingsCell, "Claude");
                    } else if (position == deepseekEffortRow) {
                        int effort = UserConfig.getInstance(currentAccount).deepseekEffort;
                        String value = effort <= 0
                                ? LocaleController.getString("DeepseekEffortOff", R.string.DeepseekEffortOff)
                                : effort == 1
                                ? LocaleController.getString("DeepseekEffortLow", R.string.DeepseekEffortLow)
                                : effort == 3
                                ? LocaleController.getString("DeepseekEffortMax", R.string.DeepseekEffortMax)
                                : LocaleController.getString("DeepseekEffortHigh", R.string.DeepseekEffortHigh);
                        settingsCell.setTextAndValue(LocaleController.getString("DeepseekEffort", R.string.DeepseekEffort), value, true);
                    } else if (position == deepseekModelsRow) {
                        bindModelsCell(settingsCell, "Deepseek");
                    } else if (position == qwenModelsRow) {
                        bindModelsCell(settingsCell, "Qwen");
                    } else if (position == bailianModelsRow) {
                        bindModelsCell(settingsCell, "Bailian");
                    } else if (position == apiServerBailianRow) {
                        String server = UserConfig.getInstance(currentAccount).apiServerBailian;
                        if (TextUtils.isEmpty(server)) {
                            server = LocaleController.getString("BailianUsePublicServer", R.string.BailianUsePublicServer);
                        }
                        bindServerCell(settingsCell, server, true);
                    } else if (position == apiKeyBailianRow) {
                        bindKeyCell(settingsCell, UserConfig.getInstance(currentAccount).apiKeyBailian, false);
                    } else if (position == apiServerQwenRow) {
                        bindServerCell(settingsCell, UserConfig.getInstance(currentAccount).apiServerQwen, true);
                    } else if (position == apiKeyQwenRow) {
                        bindKeyCell(settingsCell, UserConfig.getInstance(currentAccount).apiKeyQwen, false);
                    } else if (position == apiKeyDeepseekRow) {
                        bindKeyCell(settingsCell, UserConfig.getInstance(currentAccount).apiKeyDeepseek, false);
                    } else if (position == apiServerAtomgitRow) {
                        bindServerCell(settingsCell, UserConfig.getInstance(currentAccount).getApiServerAtomgit(), true);
                    } else if (position == apiKeyAtomgitRow) {
                        bindKeyCell(settingsCell, UserConfig.getInstance(currentAccount).apiKeyAtomgit, false);
                    } else if (position == atomgitModelsRow) {
                        bindModelsCell(settingsCell, "Atomgit");
                    }
                    break;
                }
            }
        }

        public void showDeepseekEffortDialog() {
            if (getParentActivity() == null) return;
            int current = UserConfig.getInstance(currentAccount).deepseekEffort;
            AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
            builder.setTitle(LocaleController.getString("DeepseekEffort", R.string.DeepseekEffort));
            CharSequence[] items = new CharSequence[]{
                    LocaleController.getString("DeepseekEffortOff", R.string.DeepseekEffortOff),
                    LocaleController.getString("DeepseekEffortLow", R.string.DeepseekEffortLow),
                    LocaleController.getString("DeepseekEffortHigh", R.string.DeepseekEffortHigh),
                    LocaleController.getString("DeepseekEffortMax", R.string.DeepseekEffortMax)
            };
            builder.setItems(items, (dialog, which) -> {
                UserConfig config = UserConfig.getInstance(currentAccount);
                config.deepseekEffort = which;
                config.saveConfig(true);
                notifyDataSetChanged();
            });
            builder.setNegativeButton(LocaleController.getString("Cancel", R.string.Cancel), null);
            showDialog(builder.create());
        }

        private void bindModelsCell(TextDetailSettingsCell cell, String providerKey) {
            String raw = UserConfig.getInstance(currentAccount).getExtraModels(providerKey);
            String value;
            if (TextUtils.isEmpty(raw)) {
                value = LocaleController.getString("AiModelListEmptyTips", R.string.AiModelListEmptyTips);
            } else {
                value = LocaleController.formatString("AiModelListCount", R.string.AiModelListCount, raw.split("\n").length);
            }
            cell.setTextAndValue(LocaleController.getString("AiModelListRow", R.string.AiModelListRow), value, false);
            cell.getTextView().setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            cell.getValueTextView().setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteValueText));
        }

        private void bindKeyCell(TextDetailSettingsCell cell, String key, boolean divider) {
            String value = LocaleController.formatApiKey(key);
            if (value == null || value.length() == 0) {
                value = LocaleController.getString("ApiKeyTips", R.string.ApiKeyTips);
            }
            cell.setTextAndValue(LocaleController.getString("ApiKey", R.string.ApiKey), value, divider);
        }

        private void bindServerCell(TextDetailSettingsCell cell, String server, boolean divider) {
            if (server == null || server.length() == 0) {
                server = LocaleController.getString("ApiServerTips", R.string.ApiServerTips);
            }
            cell.setTextAndValue(LocaleController.getString("ApiServer", R.string.ApiServer), server, divider);
        }

        @Override
        public int getItemViewType(int position) {
            if (position == openAiHeaderRow || position == googleHeaderRow
                    || position == claudeHeaderRow || position == deepseekHeaderRow
                    || position == qwenHeaderRow || position == bailianHeaderRow
                    || position == atomgitHeaderRow) {
                return VIEW_TYPE_HEADER;
            } else if (position == apiKeyRow || position == apiServerRow
                    || position == apiKeyGoogleRow || position == apiServerGoogleRow
                    || position == apiKeyClaudeRow || position == apiServerClaudeRow
                    || position == apiKeyDeepseekRow || position == apiServerDeepseekRow
                    || position == apiKeyQwenRow || position == apiServerQwenRow
                    || position == apiKeyBailianRow || position == apiServerBailianRow
                    || position == openAiModelsRow || position == googleModelsRow
                    || position == claudeModelsRow || position == deepseekModelsRow
                    || position == deepseekEffortRow
                    || position == qwenModelsRow || position == bailianModelsRow
                    || position == apiKeyAtomgitRow || position == apiServerAtomgitRow
                    || position == atomgitModelsRow) {
                return VIEW_TYPE_TEXT_DETAIL;
            } else if (position == openAiSectionRow || position == googleSectionRow
                    || position == claudeSectionRow || position == deepseekSectionRow
                    || position == qwenSectionRow || position == bailianSectionRow
                    || position == atomgitSectionRow) {
                return VIEW_TYPE_SHADOW;
            }
            return VIEW_TYPE_HEADER;
        }
    }

    @Override
    public void didReceivedNotification(int id, int account, final Object... args) {
        if (id == NotificationCenter.updateInterfaces) {
            int mask = (Integer) args[0];
            if ((mask & MessagesController.UPDATE_MASK_API_KEY) != 0) {
                if (adapter != null) adapter.notifyItemChanged(apiKeyRow);
            } else if ((mask & MessagesController.UPDATE_MASK_API_SERVER) != 0) {
                if (adapter != null) adapter.notifyItemChanged(apiServerRow);
            } else if ((mask & MessagesController.UPDATE_MASK_GOOGLE_API_KEY) != 0) {
                if (adapter != null) adapter.notifyItemChanged(apiKeyGoogleRow);
            } else if ((mask & MessagesController.UPDATE_MASK_GOOGLE_API_SERVER) != 0) {
                if (adapter != null) adapter.notifyItemChanged(apiServerGoogleRow);
            } else if ((mask & MessagesController.UPDATE_MASK_CLAUDE_API_KEY) != 0) {
                if (adapter != null) adapter.notifyItemChanged(apiKeyClaudeRow);
            } else if ((mask & MessagesController.UPDATE_MASK_CLAUDE_API_SERVER) != 0) {
                if (adapter != null) adapter.notifyItemChanged(apiServerClaudeRow);
            }
        } else if ((id == NotificationCenter.updateDeepseekApiKey)) {
            if (adapter != null) adapter.notifyItemChanged(apiKeyDeepseekRow);
        } else if ((id == NotificationCenter.updateDeepseekApiServer)) {
            if (adapter != null) adapter.notifyItemChanged(apiServerDeepseekRow);
        }
    }

    @Override
    public ArrayList<ThemeDescription> getThemeDescriptions(){
        ArrayList<ThemeDescription> themeDescriptions = new ArrayList<>();

        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_CELLBACKGROUNDCOLOR, new Class[]{HeaderCell.class, TextCheckCell.class, TextSettingsCell.class, TextDetailSettingsCell.class}, null, null, null, Theme.key_windowBackgroundWhite));
        themeDescriptions.add(new ThemeDescription(fragmentView, ThemeDescription.FLAG_BACKGROUND, null, null, null, null, Theme.key_windowBackgroundGray));

        themeDescriptions.add(new ThemeDescription(actionBar, ThemeDescription.FLAG_BACKGROUND, null, null, null, null, Theme.key_actionBarDefault));
        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_LISTGLOWCOLOR, null, null, null, null, Theme.key_actionBarDefault));
        themeDescriptions.add(new ThemeDescription(actionBar, ThemeDescription.FLAG_AB_ITEMSCOLOR, null, null, null, null, Theme.key_actionBarDefaultIcon));
        themeDescriptions.add(new ThemeDescription(actionBar, ThemeDescription.FLAG_AB_TITLECOLOR, null, null, null, null, Theme.key_actionBarDefaultTitle));
        themeDescriptions.add(new ThemeDescription(actionBar, ThemeDescription.FLAG_AB_SELECTORCOLOR, null, null, null, null, Theme.key_actionBarDefaultSelector));

        themeDescriptions.add(new ThemeDescription(listView, ThemeDescription.FLAG_SELECTOR, null, null, null, null, Theme.key_listSelector));

        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{View.class}, Theme.dividerPaint, null, null, Theme.key_divider));

        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{HeaderCell.class}, new String[]{"textView"}, null, null, null, Theme.key_windowBackgroundWhiteBlueHeader));


        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{TextDetailSettingsCell.class}, new String[]{"textView"}, null, null, null, Theme.key_windowBackgroundWhiteBlackText));
        themeDescriptions.add(new ThemeDescription(listView, 0, new Class[]{TextDetailSettingsCell.class}, new String[]{"valueTextView"}, null, null, null, Theme.key_windowBackgroundWhiteGrayText2));


        return themeDescriptions;
    }
}
