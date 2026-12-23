package com.retailconnect.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AdminDashboardDTO {

    private long totalUsers;

    private long activeUsers;

    private long inactiveUsers;

    private long pendingShopkeepers;

    private long totalShopkeepers;
    private long approvedShopkeepers;
    private long totalProducts;
    private long totalOrders;
    private long pendingOrders;
    private long completedOrders;
    private long openComplaints;
    private long resolvedComplaints;
    private long totalCustomerUsers;
}