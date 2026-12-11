package com.example.subscription.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.subscription.model.OrderState;
import com.example.subscription.model.PaymentTerm;
import com.example.subscription.model.PriceSummary;
import com.example.subscription.model.StorageAddon;
import com.example.subscription.model.TariffPlan;

/**
 * Single source of truth for the configurator screen.
 *
 * Activity only observes {@link #getState()} and renders it. The total price
 * and all derived values are produced by {@link #price(OrderState)}.
 */
public class OrderViewModel extends ViewModel {
    public static final int MIN_USERS = 1;

    private final MutableLiveData<OrderState> state =
            new MutableLiveData<>(OrderState.initial());

    public LiveData<OrderState> getState() {
        return state;
    }

    private OrderState current() {
        OrderState value = state.getValue();
        return value != null ? value : OrderState.initial();
    }

    private void publish(OrderState value) {
        state.setValue(value);
    }

    public void setPlan(TariffPlan plan) {
        if (plan == null) {
            return;
        }
        OrderState current = current();
        int users = Math.max(MIN_USERS, Math.min(current.users, plan.maxUsers));
        publish(current.withPlan(plan).withUsers(users));
    }

    public void setTerm(PaymentTerm term) {
        if (term == null) {
            return;
        }
        publish(current().withTerm(term));
    }

    public void setUsers(int users) {
        OrderState current = current();
        int clamped = Math.max(MIN_USERS, Math.min(users, current.plan.maxUsers));
        publish(current.withUsers(clamped));
    }

    public void increaseUsers() {
        setUsers(current().users + 1);
    }

    public void decreaseUsers() {
        setUsers(current().users - 1);
    }

    public void setStorage(StorageAddon storage) {
        if (storage == null) {
            return;
        }
        publish(current().withStorage(storage));
    }

    public void onOrderConfirmed(int orderId) {
        publish(current().withLastOrderId(orderId));
    }

    public void cancelOrder(int orderId) {
        OrderState current = current();
        if (current.lastOrderId == orderId) {
            publish(current.withLastOrderId(0));
        }
    }

    /**
     * The only place where money is calculated.
     *
     * Monthly price = base plan + extra users + storage add-on.
     * Annual price  = 12 monthly payments with the plan's yearly discount.
     */
    public PriceSummary price(OrderState state) {
        int extraUsers = Math.max(0, state.users - state.plan.includedUsers);
        int monthly = state.plan.baseMonthlyPrice
                + extraUsers * state.plan.extraUserPrice
                + state.storage.monthlyPrice;

        int yearAtMonthly = monthly * 12;
        int annual = (yearAtMonthly * (100 - state.plan.annualDiscountPercent) + 50) / 100;
        int total = state.term == PaymentTerm.YEARLY ? annual : monthly;
        int savings = yearAtMonthly - annual;
        float fill = state.users / (float) state.plan.maxUsers;

        return new PriceSummary(monthly, yearAtMonthly, annual, total, savings, fill);
    }
}
