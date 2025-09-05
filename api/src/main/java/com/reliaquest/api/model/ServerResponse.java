package com.reliaquest.api.model;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ServerResponse<T> {
    private T data;
    private String status;
    private String error;
}