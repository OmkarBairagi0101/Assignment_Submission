package com.reliaquest.api.model;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DeleteByNameRequest {
    private String name;
}