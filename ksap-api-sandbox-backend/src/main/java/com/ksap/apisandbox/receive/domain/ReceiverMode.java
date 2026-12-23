package com.ksap.apisandbox.receive.domain;

public enum ReceiverMode {
    NORMAL,
    DOWN,
    FAIL_N_THEN_OK,
    REJECT,
    SLOW,
    NO_ACK,
    AUTH_FAIL
}
