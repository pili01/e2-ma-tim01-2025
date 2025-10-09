package com.example.habittrackerrpg.models;

import com.example.habittrackerrpg.enums.RequestStatus;

public class FriendRequest {
    private String requestId;
    private String fromUserId;
    private String toUserId;
    private RequestStatus status;

    public FriendRequest() {
        // Default constructor required for calls to DataSnapshot.getValue(FriendRequest.class)
    }

    public FriendRequest(String requestId, String fromUserId, String toUserId, RequestStatus status) {
        this.requestId = requestId;
        this.fromUserId = fromUserId;
        this.toUserId = toUserId;
        this.status = status;
    }

    public String getRequestId() {
        return requestId;
    }

    public String getFromUserId() {
        return fromUserId;
    }

    public String getToUserId() {
        return toUserId;
    }

    public RequestStatus getStatus() {
        return status;
    }
}
