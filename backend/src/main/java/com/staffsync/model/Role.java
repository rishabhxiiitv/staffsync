package com.staffsync.model;

public enum Role {
    ADMIN,      // Full access — HR admins, system admins
    MANAGER,    // Can manage their team, approve requests
    EMPLOYEE    // Standard employee — own data only
}
