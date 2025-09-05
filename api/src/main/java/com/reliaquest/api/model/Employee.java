package com.reliaquest.api.model;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Employee {
    private String id;
    private String name;
    private Integer salary;
    private Integer age;
    private String title;
    private String email;
}