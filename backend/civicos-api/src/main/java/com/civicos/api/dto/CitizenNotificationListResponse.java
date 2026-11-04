package com.civicos.api.dto;

import java.util.List;

public class CitizenNotificationListResponse {

    private List<CitizenNotificationResponse> items;
    private long unreadCount;

    public CitizenNotificationListResponse(
            List<CitizenNotificationResponse> items,
            long unreadCount
    ) {
        this.items = items;
        this.unreadCount = unreadCount;
    }

    public List<CitizenNotificationResponse> getItems() {
        return items;
    }

    public long getUnreadCount() {
        return unreadCount;
    }
}
