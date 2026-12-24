package com.college.certsystem.entity;

public enum RequestStatus {
    SUBMITTED,
    UNDER_REVIEW,
    AWAITING_FIRST_SIGNATURE,
    REJECTED_BY_FIRST_SIGNATORY,
    AWAITING_SECOND_SIGNATURE,
    REJECTED_BY_SECOND_SIGNATORY,
    AWAITING_FINAL_ISSUANCE,
    ISSUED,
    REJECTED_BY_ADMIN,
    CANCELLED;

    public boolean isRejected() {
        return this == REJECTED_BY_FIRST_SIGNATORY
                || this == REJECTED_BY_SECOND_SIGNATORY
                || this == REJECTED_BY_ADMIN;
    }

    public boolean isTerminal() {
        return isRejected() || this == ISSUED || this == CANCELLED;
    }
}
