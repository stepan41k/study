package com.example.subscription.model;

/**
 * Immutable snapshot of everything the user configured.
 *
 * The screen never stores these values in Activity fields: it observes a
 * LiveData of this object and renders it. Any change produces a new instance.
 */
public final class OrderState {
    public final TariffPlan plan;
    public final PaymentTerm term;
    public final int users;
    public final StorageAddon storage;
    public final int lastOrderId;

    private OrderState(TariffPlan plan,
                       PaymentTerm term,
                       int users,
                       StorageAddon storage,
                       int lastOrderId) {
        this.plan = plan;
        this.term = term;
        this.users = users;
        this.storage = storage;
        this.lastOrderId = lastOrderId;
    }

    public static OrderState initial() {
        TariffPlan plan = TariffPlan.STANDARD;
        return new OrderState(plan, PaymentTerm.MONTHLY, plan.includedUsers, StorageAddon.NONE, 0);
    }

    public OrderState withPlan(TariffPlan newPlan) {
        return new OrderState(newPlan, term, users, storage, lastOrderId);
    }

    public OrderState withTerm(PaymentTerm newTerm) {
        return new OrderState(plan, newTerm, users, storage, lastOrderId);
    }

    public OrderState withUsers(int newUsers) {
        return new OrderState(plan, term, newUsers, storage, lastOrderId);
    }

    public OrderState withStorage(StorageAddon newStorage) {
        return new OrderState(plan, term, users, newStorage, lastOrderId);
    }

    public OrderState withLastOrderId(int newOrderId) {
        return new OrderState(plan, term, users, storage, newOrderId);
    }

    public int totalStorageGb() {
        return plan.includedStorageGb + storage.gigabytes;
    }
}
