package com.fushu.mmceguiext.common.integration.ae;

import com.fushu.mmceguiext.MMCEGuiExt;

import javax.annotation.Nullable;

/**
 * Logs an AE network failure once until a later successful operation.
 */
public final class AENetworkFailureReporter {
    private boolean failureActive;

    public void report(String operation, @Nullable Throwable failure) {
        if (this.failureActive) {
            return;
        }
        this.failureActive = true;
        String detail = failure == null ? "network unavailable" : failure.toString();
        MMCEGuiExt.logger().warn("AE network operation '{}' is unavailable: {}", operation, detail);
    }

    public void clear() {
        this.failureActive = false;
    }
}
