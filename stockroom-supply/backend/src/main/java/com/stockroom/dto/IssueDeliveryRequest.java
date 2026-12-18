package com.stockroom.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.databind.JsonNode;

public class IssueDeliveryRequest {
    private JsonNode deliveryType;

    public JsonNode getDeliveryType() {
        return deliveryType;
    }

    @JsonSetter("deliveryType")
    public void setDeliveryType(JsonNode deliveryType) {
        this.deliveryType = deliveryType;
    }
}
