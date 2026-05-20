package com.staffsync.model;

public enum PayrollStatus {
    DRAFT,      // computed but not yet reviewed
    PROCESSED,  // reviewed and approved by admin
    PAID        // disbursed to employee
}
