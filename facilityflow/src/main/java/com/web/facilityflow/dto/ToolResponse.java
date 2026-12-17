package com.web.facilityflow.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ToolResponse<T> {
    private boolean ok;
    private T data;
    private String errorCode;
    private String message;

    public static <T> ToolResponse<T> ok(T data) { return new ToolResponse<>(true, data, null, null); }
    public static <T> ToolResponse<T> fail(String code, String message) { return new ToolResponse<>(false, null, code, message); }
}