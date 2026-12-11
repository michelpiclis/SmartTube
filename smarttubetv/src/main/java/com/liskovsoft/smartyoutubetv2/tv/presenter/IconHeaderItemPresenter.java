package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.leanback.widget.HeaderItem;
import androidx.leanback.widget.ListRow;
import androidx.leanback.widget.PageRow;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.RowHeaderPresenter;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

public class IconHeaderItemPresenter extends RowHeaderPresenter {
    private static final String TAG = IconHeaderItemPresenter.class.getSimpleName();
    private float mUnselectedAlpha;
    private final int mResId;
    private final String mIconUrl;
    private Drawable mDefaultIcon;
    private boolean mIsModernScheme;

    public IconHeaderItemPresenter(int resId, String iconUrl) {
        mResId = resId;
        mIconUrl = iconUrl;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup viewGroup) {
        mUnselectedAlpha = viewGroup.getResources()
                .getFraction(R.fraction.lb_browse_header_unselect_alpha, 1, 1);
        LayoutInflater inflater = (LayoutInflater) viewGroup.getContext()
                .getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        mDefaultIcon = new ColorDrawable(ContextCompat.getColor(viewGroup.getContext(), R.color.lb_grey));

        View view = inflater.inflate(R.layout.icon_header_item, null);
        view.setAlpha(mUnselectedAlpha); // Initialize icons to be at half-opacity.

        mIsModernScheme = isModernScheme(viewGroup.getContext());
        if (mIsModernScheme) {
            int padH = dp(viewGroup.getContext(), 12);
            int padV = dp(viewGroup.getContext(), 8);
            view.setPadding(padH, padV, padH, padV);
            applyModernSizes(view);
            // Set here (not in onBind): ItemBridgeAdapter chains the listener that exists at creation time
            setupPillFocus(view, view.findViewById(R.id.header_icon), view.findViewById(R.id.header_label), mIconUrl == null);
        }

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(Presenter.ViewHolder viewHolder, Object item) {
        HeaderItem headerItem;

        if (item instanceof PageRow) {
            headerItem = ((PageRow) item).getHeaderItem();
        } else {
            headerItem = ((ListRow) item).getHeaderItem();
        }

        View rootView = viewHolder.view;
        rootView.setFocusable(true);

        ImageView iconView = rootView.findViewById(R.id.header_icon);
        if (iconView != null) {
            if (mIconUrl != null) {
                Glide.with(rootView.getContext())
                        .load(mIconUrl)
                        .apply(ViewUtil.glideOptions().error(mDefaultIcon))
                        .listener(mErrorListener)
                        .into(iconView);

                //ViewUtil.makeMonochrome(iconView);
            } else {
                Drawable icon = mResId > 0 ? ContextCompat.getDrawable(rootView.getContext(), mResId) : mDefaultIcon;
                iconView.setImageDrawable(icon);
            }
        }

        TextView label = rootView.findViewById(R.id.header_label);
        if (label != null) {
            label.setText(headerItem.getName());
        }
    }

    /**
     * Modern scheme: the focused menu item becomes a white rounded "pill" with dark icon and text.
     */
    private static void setupPillFocus(View rootView, ImageView iconView, TextView label, boolean tintIcon) {
        GradientDrawable pill = new GradientDrawable();
        pill.setColor(Color.parseColor("#F1F1F1"));
        pill.setCornerRadius(dp(rootView.getContext(), 12));
        int dark = Color.parseColor("#0F0F0F");
        ColorStateList labelColors = label != null ? label.getTextColors() : null;

        // NOTE: the chained listener may receive a wrapper view, so always style rootView
        rootView.setOnFocusChangeListener((v, hasFocus) -> {
            rootView.setBackground(hasFocus ? pill : null);
            if (label != null) {
                if (hasFocus) {
                    label.setTextColor(dark);
                } else if (labelColors != null) {
                    label.setTextColor(labelColors);
                }
            }
            if (iconView != null && tintIcon) {
                if (hasFocus) {
                    iconView.setColorFilter(dark, PorterDuff.Mode.SRC_IN);
                } else {
                    iconView.clearColorFilter();
                }
            }
        });
    }

    /**
     * Modern scheme: thinner look like a regular menu (smaller icon, lighter text, more space).
     */
    private static void applyModernSizes(View view) {
        Context context = view.getContext();
        View icon = view.findViewById(R.id.header_icon);
        if (icon != null && icon.getLayoutParams() != null) {
            icon.getLayoutParams().width = dp(context, 24);
            icon.getLayoutParams().height = dp(context, 24);
        }
        TextView label = view.findViewById(R.id.header_label);
        if (label != null) {
            label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
            if (label.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) label.getLayoutParams();
                lp.setMarginStart(dp(context, 18));
                lp.topMargin = dp(context, 1);
            }
        }
        if (view instanceof LinearLayout) {
            ((LinearLayout) view).setGravity(Gravity.CENTER_VERTICAL);
        }
    }

    private static boolean isModernScheme(Context context) {
        MainUIData.ColorScheme scheme = MainUIData.instance(context).getColorScheme();
        return scheme != null && scheme.nameResId == com.liskovsoft.smartyoutubetv2.common.R.string.color_scheme_modern;
    }

    private static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    @Override
    public void onUnbindViewHolder(Presenter.ViewHolder viewHolder) {
        // NOP
    }

    // TODO: This is a temporary fix. Remove me when leanback onCreateViewHolder no longer sets the
    // mUnselectAlpha, and also assumes the xml inflation will return a RowHeaderView.
    @Override
    protected void onSelectLevelChanged(RowHeaderPresenter.ViewHolder holder) {
        holder.view.setAlpha(mUnselectedAlpha + holder.getSelectLevel() *
                (1.0f - mUnselectedAlpha));
    }

    private final RequestListener<Drawable> mErrorListener = new RequestListener<Drawable>() {
        @Override
        public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {
            Log.e(TAG, "Glide load failed: " + e);
            return false;
        }

        @Override
        public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {
            return false;
        }
    };
}
