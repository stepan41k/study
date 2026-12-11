package com.example.subscription;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.subscription.databinding.ActivityMainBinding;
import com.example.subscription.model.OrderState;
import com.example.subscription.model.PaymentTerm;
import com.example.subscription.model.PriceSummary;
import com.example.subscription.model.StorageAddon;
import com.example.subscription.model.TariffPlan;
import com.example.subscription.viewmodel.OrderViewModel;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private OrderViewModel viewModel;

    private final NumberFormat priceFormat =
            NumberFormat.getIntegerInstance(new Locale("ru", "RU"));
    private final List<MaterialButton> tariffButtons = new ArrayList<>();
    private final List<MaterialButton> termButtons = new ArrayList<>();
    private final List<Chip> storageChips = new ArrayList<>();

    /**
     * Guards callbacks from programmatic check()/setChecked() calls while the
     * screen is rendering a new LiveData value.
     */
    private boolean bindingState;

    private final ActivityResultLauncher<Intent> confirmLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() != RESULT_OK || result.getData() == null) {
                            return;
                        }
                        int orderId = result.getData().getIntExtra(
                                ConfirmActivity.EXTRA_ORDER_ID, -1);
                        if (orderId <= 0) {
                            return;
                        }
                        viewModel.onOrderConfirmed(orderId);
                        Snackbar.make(
                                        binding.getRoot(),
                                        getString(R.string.order_confirmed, orderId),
                                        Snackbar.LENGTH_LONG)
                                .setAction(R.string.undo, v -> {
                                    viewModel.cancelOrder(orderId);
                                    Snackbar.make(
                                                    binding.getRoot(),
                                                    R.string.order_canceled,
                                                    Snackbar.LENGTH_SHORT)
                                            .show();
                                })
                                .show();
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(OrderViewModel.class);

        buildTariffButtons();
        buildTermButtons();
        buildStorageChips();
        setupListeners();

        viewModel.getState().observe(this, this::render);
    }

    private void buildTariffButtons() {
        binding.tariffGroup.removeAllViews();
        tariffButtons.clear();
        binding.tariffGroup.setOrientation(LinearLayout.VERTICAL);
        binding.tariffGroup.setSingleSelection(true);
        binding.tariffGroup.setSelectionRequired(true);

        for (TariffPlan plan : TariffPlan.values()) {
            MaterialButton button = new MaterialButton(
                    this,
                    null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            button.setId(View.generateViewId());
            button.setTag(plan);
            button.setAllCaps(false);
            button.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            button.setText(getString(
                    R.string.plan_option,
                    getString(plan.titleRes),
                    formatPrice(plan.baseMonthlyPrice),
                    plan.maxUsers,
                    plan.includedStorageGb));
            button.setMinimumHeight(dp(64));
            button.setInsetTop(0);
            button.setInsetBottom(0);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            params.topMargin = dp(8);
            binding.tariffGroup.addView(button, params);
            tariffButtons.add(button);
        }
    }

    private void buildTermButtons() {
        binding.termGroup.removeAllViews();
        termButtons.clear();
        binding.termGroup.setOrientation(LinearLayout.HORIZONTAL);
        binding.termGroup.setSingleSelection(true);
        binding.termGroup.setSelectionRequired(true);

        for (PaymentTerm term : PaymentTerm.values()) {
            MaterialButton button = new MaterialButton(
                    this,
                    null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            button.setId(View.generateViewId());
            button.setTag(term);
            button.setAllCaps(false);
            button.setText(getString(term.titleRes));
            button.setMinimumHeight(dp(48));
            button.setInsetTop(0);
            button.setInsetBottom(0);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f);
            if (term == PaymentTerm.YEARLY) {
                params.setMarginStart(dp(8));
            }
            binding.termGroup.addView(button, params);
            termButtons.add(button);
        }
    }

    private void buildStorageChips() {
        binding.storageGroup.removeAllViews();
        storageChips.clear();
        binding.storageGroup.setSingleSelection(true);
        binding.storageGroup.setSelectionRequired(true);

        for (StorageAddon addon : StorageAddon.values()) {
            Chip chip = new Chip(this);
            chip.setId(View.generateViewId());
            chip.setTag(addon);
            chip.setCheckable(true);
            chip.setClickable(true);
            chip.setChipMinHeight(dp(48));
            chip.setEnsureMinTouchTargetSize(true);
            chip.setText(storageText(addon));
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked && !bindingState) {
                    viewModel.setStorage(addon);
                }
            });
            binding.storageGroup.addView(chip);
            storageChips.add(chip);
        }
    }

    private void setupListeners() {
        binding.tariffGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked || bindingState) {
                return;
            }
            View checked = group.findViewById(checkedId);
            if (checked != null && checked.getTag() instanceof TariffPlan) {
                viewModel.setPlan((TariffPlan) checked.getTag());
            }
        });

        binding.termGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked || bindingState) {
                return;
            }
            View checked = group.findViewById(checkedId);
            if (checked != null && checked.getTag() instanceof PaymentTerm) {
                viewModel.setTerm((PaymentTerm) checked.getTag());
            }
        });

        binding.decreaseUsersButton.setOnClickListener(v -> viewModel.decreaseUsers());
        binding.increaseUsersButton.setOnClickListener(v -> viewModel.increaseUsers());

        binding.meterView.setOnTermClickListener(annual ->
                viewModel.setTerm(annual ? PaymentTerm.YEARLY : PaymentTerm.MONTHLY));

        binding.orderButton.setOnClickListener(v -> openConfirmScreen());
    }

    private void render(OrderState state) {
        bindingState = true;

        checkTariff(state.plan);
        checkTerm(state.term);
        updateTermButtonLabels(state.plan);
        checkStorage(state.storage);

        binding.usersValue.setText(getString(
                R.string.users_count,
                state.users,
                state.plan.maxUsers));
        binding.decreaseUsersButton.setEnabled(state.users > OrderViewModel.MIN_USERS);
        binding.increaseUsersButton.setEnabled(state.users < state.plan.maxUsers);

        int extraUsers = Math.max(0, state.users - state.plan.includedUsers);
        binding.usersHint.setText(extraUsers > 0
                ? getString(R.string.users_extra_hint, formatPrice(state.plan.extraUserPrice))
                : getString(R.string.users_extra_hint_none));

        PriceSummary price = viewModel.price(state);

        binding.totalValue.setText(getString(
                state.term == PaymentTerm.YEARLY
                        ? R.string.total_year
                        : R.string.total_month,
                formatPrice(price.total)));

        if (price.savings > 0) {
            binding.savingsValue.setVisibility(View.VISIBLE);
            binding.savingsValue.setText(getString(
                    state.term == PaymentTerm.YEARLY
                            ? R.string.savings_hint
                            : R.string.savings_hint_monthly,
                    formatPrice(price.savings)));
        } else {
            binding.savingsValue.setVisibility(View.GONE);
        }

        String storageLabel = getString(R.string.storage_gb, state.totalStorageGb());
        String details = getString(
                R.string.meter_details,
                state.users,
                state.plan.maxUsers,
                storageLabel);
        binding.meterView.setData(
                price.fillFraction,
                price.monthlyTotal,
                price.annualTotal,
                state.term == PaymentTerm.YEARLY,
                details);

        bindingState = false;
    }

    private void checkTariff(TariffPlan plan) {
        for (MaterialButton button : tariffButtons) {
            if (plan.equals(button.getTag())) {
                if (binding.tariffGroup.getCheckedButtonId() != button.getId()) {
                    binding.tariffGroup.check(button.getId());
                }
                return;
            }
        }
    }

    private void checkTerm(PaymentTerm term) {
        for (MaterialButton button : termButtons) {
            if (term.equals(button.getTag())) {
                if (binding.termGroup.getCheckedButtonId() != button.getId()) {
                    binding.termGroup.check(button.getId());
                }
                return;
            }
        }
    }

    private void checkStorage(StorageAddon storage) {
        for (Chip chip : storageChips) {
            boolean shouldBeChecked = storage.equals(chip.getTag());
            if (chip.isChecked() != shouldBeChecked) {
                chip.setChecked(shouldBeChecked);
            }
        }
    }

    private void updateTermButtonLabels(TariffPlan plan) {
        for (MaterialButton button : termButtons) {
            PaymentTerm term = (PaymentTerm) button.getTag();
            if (term == PaymentTerm.YEARLY) {
                button.setText(getString(
                        R.string.term_yearly_discount,
                        plan.annualDiscountPercent));
            } else {
                button.setText(getString(term.titleRes));
            }
        }
    }

    private void openConfirmScreen() {
        OrderState state = viewModel.getState().getValue();
        if (state == null) {
            return;
        }
        PriceSummary price = viewModel.price(state);

        String termLabel = getString(state.term.titleRes);
        if (state.term == PaymentTerm.YEARLY) {
            termLabel = getString(
                    R.string.term_with_discount,
                    termLabel,
                    state.plan.annualDiscountPercent);
        }

        Intent intent = new Intent(this, ConfirmActivity.class);
        intent.putExtra(ConfirmActivity.EXTRA_PLAN, getString(state.plan.titleRes));
        intent.putExtra(ConfirmActivity.EXTRA_TERM, termLabel);
        intent.putExtra(ConfirmActivity.EXTRA_USERS, getString(
                R.string.users_count,
                state.users,
                state.plan.maxUsers));
        intent.putExtra(ConfirmActivity.EXTRA_STORAGE, getString(
                R.string.storage_gb,
                state.totalStorageGb()));
        intent.putExtra(ConfirmActivity.EXTRA_MONTHLY,
                formatPrice(price.monthlyTotal) + getString(R.string.meter_per_month));
        intent.putExtra(ConfirmActivity.EXTRA_ANNUAL,
                formatPrice(price.annualTotal) + getString(R.string.meter_per_year));
        intent.putExtra(ConfirmActivity.EXTRA_SAVINGS,
                getString(R.string.price_with_currency, formatPrice(price.savings)));
        intent.putExtra(ConfirmActivity.EXTRA_TOTAL, getString(
                state.term == PaymentTerm.YEARLY
                        ? R.string.total_year
                        : R.string.total_month,
                formatPrice(price.total)));
        intent.putExtra(ConfirmActivity.EXTRA_SAVINGS_VISIBLE, price.savings > 0);

        confirmLauncher.launch(intent);
    }

    private String storageText(StorageAddon addon) {
        if (addon.monthlyPrice == 0) {
            return getString(addon.titleRes);
        }
        return getString(
                R.string.storage_option_price,
                getString(addon.titleRes),
                formatPrice(addon.monthlyPrice));
    }

    private String formatPrice(long value) {
        return priceFormat.format(value);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
