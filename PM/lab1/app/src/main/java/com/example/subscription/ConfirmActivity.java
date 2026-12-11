package com.example.subscription;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.subscription.databinding.ActivityConfirmBinding;

import java.util.Random;

/**
 * Confirmation screen. It receives the order only through Intent extras and
 * returns the generated order id through setResult(RESULT_OK, data).
 */
public class ConfirmActivity extends AppCompatActivity {
    public static final String EXTRA_PLAN = "extra_plan";
    public static final String EXTRA_TERM = "extra_term";
    public static final String EXTRA_USERS = "extra_users";
    public static final String EXTRA_STORAGE = "extra_storage";
    public static final String EXTRA_MONTHLY = "extra_monthly";
    public static final String EXTRA_ANNUAL = "extra_annual";
    public static final String EXTRA_SAVINGS = "extra_savings";
    public static final String EXTRA_TOTAL = "extra_total";
    public static final String EXTRA_SAVINGS_VISIBLE = "extra_savings_visible";
    public static final String EXTRA_ORDER_ID = "extra_order_id";

    private static final String STATE_ORDER_ID = "state_order_id";

    private ActivityConfirmBinding binding;
    private int orderId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityConfirmBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
        binding.toolbar.setNavigationContentDescription(R.string.back);
        binding.toolbar.setNavigationOnClickListener(v ->
                getOnBackPressedDispatcher().onBackPressed());

        if (savedInstanceState != null) {
            orderId = savedInstanceState.getInt(STATE_ORDER_ID, 0);
        }
        if (orderId == 0) {
            orderId = 100_000 + new Random().nextInt(900_000);
        }

        Intent intent = getIntent();
        binding.planValue.setText(intent.getStringExtra(EXTRA_PLAN));
        binding.termValue.setText(intent.getStringExtra(EXTRA_TERM));
        binding.usersValue.setText(intent.getStringExtra(EXTRA_USERS));
        binding.storageValue.setText(intent.getStringExtra(EXTRA_STORAGE));
        binding.monthlyValue.setText(intent.getStringExtra(EXTRA_MONTHLY));
        binding.annualValue.setText(intent.getStringExtra(EXTRA_ANNUAL));
        binding.savingsValue.setText(intent.getStringExtra(EXTRA_SAVINGS));
        binding.totalValue.setText(intent.getStringExtra(EXTRA_TOTAL));

        boolean showSavings = intent.getBooleanExtra(EXTRA_SAVINGS_VISIBLE, false);
        binding.savingsRow.setVisibility(showSavings ? View.VISIBLE : View.GONE);

        binding.confirmButton.setOnClickListener(v -> {
            Intent data = new Intent();
            data.putExtra(EXTRA_ORDER_ID, orderId);
            setResult(RESULT_OK, data);
            finish();
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_ORDER_ID, orderId);
    }
}
