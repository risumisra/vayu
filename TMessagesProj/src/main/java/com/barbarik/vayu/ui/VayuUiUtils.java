package com.barbarik.vayu.ui;

import androidx.recyclerview.widget.RecyclerView;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

public final class VayuUiUtils {

    private static final Set<RecyclerView> PENDING_DATA_CHANGED = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    private VayuUiUtils() {
    }

    public static void safeNotifyDataSetChanged(RecyclerView rv, RecyclerView.Adapter<?> adapter) {
        if (adapter == null) {
            return;
        }
        if (rv == null) {
            try {
                adapter.notifyDataSetChanged();
            } catch (IllegalStateException ignored) {
            }
            return;
        }
        if (rv.isComputingLayout()) {
            scheduleDeferredNotify(rv, adapter);
            return;
        }
        try {
            adapter.notifyDataSetChanged();
        } catch (IllegalStateException ignored) {
            scheduleDeferredNotify(rv, adapter);
        }
    }

    public static void safeNotifyItemChanged(RecyclerView rv, RecyclerView.Adapter<?> adapter, int position) {
        if (adapter == null || position < 0) {
            return;
        }
        if (rv == null) {
            try {
                adapter.notifyItemChanged(position);
            } catch (IllegalStateException ignored) {
            }
            return;
        }
        if (rv.isComputingLayout()) {
            rv.post(() -> {
                if (rv.isAttachedToWindow() && !rv.isComputingLayout()) {
                    try {
                        adapter.notifyItemChanged(position);
                    } catch (IllegalStateException ignored) {
                    }
                }
            });
            return;
        }
        try {
            adapter.notifyItemChanged(position);
        } catch (IllegalStateException ignored) {
            rv.post(() -> {
                if (rv.isAttachedToWindow() && !rv.isComputingLayout()) {
                    try {
                        adapter.notifyItemChanged(position);
                    } catch (IllegalStateException ignored2) {
                    }
                }
            });
        }
    }

    private static void scheduleDeferredNotify(RecyclerView rv, RecyclerView.Adapter<?> adapter) {
        if (!PENDING_DATA_CHANGED.add(rv)) {
            return;
        }
        rv.post(() -> {
            PENDING_DATA_CHANGED.remove(rv);
            if (!rv.isAttachedToWindow()) {
                return;
            }
            if (rv.isComputingLayout()) {
                rv.post(() -> {
                    if (rv.isAttachedToWindow() && !rv.isComputingLayout()) {
                        try {
                            adapter.notifyDataSetChanged();
                        } catch (IllegalStateException ignored) {
                        }
                    }
                });
                return;
            }
            try {
                adapter.notifyDataSetChanged();
            } catch (IllegalStateException ignored) {
            }
        });
    }
}
