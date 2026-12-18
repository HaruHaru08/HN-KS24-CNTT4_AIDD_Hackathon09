package com.stockroom.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.databind.JsonNode;

public class IncreaseQuantityRequest {
    private Integer newQuantity;

    public Integer getNewQuantity() {
        return newQuantity;
    }

    @JsonSetter("newQuantity")
    public void setNewQuantity(JsonNode value) {
        if (value != null && value.isInt()) {
            this.newQuantity = value.intValue();
        } else {
            this.newQuantity = null;
        }
    }
}
