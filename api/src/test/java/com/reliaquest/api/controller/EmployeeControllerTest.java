package com.reliaquest.api.controller;

import com.reliaquest.api.model.CreateEmployeeInput;
import com.reliaquest.api.model.Employee;
import com.reliaquest.api.service.EmployeeService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Test for EmployeeController
@WebMvcTest(EmployeeController.class)
class EmployeeControllerTest {

    @Autowired MockMvc mvc;
    // Mockito mock of EmployeeService, injected into controller
    @MockBean EmployeeService service;

    //Expects: 200 and a JSON array of size 2.
    @Test
    void list_ok() throws Exception {
        Mockito.when(service.getAll()).thenReturn(List.of(
                Employee.builder().id("1").name("Alice").salary(100).build(),
                Employee.builder().id("2").name("Bob").salary(200).build()
        ));
        mvc.perform(get("/api/v1/employee"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    //Expects: 200 and the employee payload.
    @Test
    void getById_found() throws Exception {
        Mockito.when(service.getById("1"))
                .thenReturn(Optional.of(Employee.builder().id("1").name("Alice").salary(100).build()));
        mvc.perform(get("/api/v1/employee/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice"));
    }

    //Controller maps Optional.empty() to 404.
    @Test
    void getById_notFound() throws Exception {
        Mockito.when(service.getById("x")).thenReturn(Optional.empty());
        mvc.perform(get("/api/v1/employee/x"))
                .andExpect(status().isNotFound());
    }

    //Expect: 200 and JSON with id = "9"
    @Test
    void create_ok() throws Exception {
        Mockito.when(service.create(any(CreateEmployeeInput.class)))
                .thenReturn(Employee.builder().id("9").name("Neo").salary(999).build());

        mvc.perform(post("/api/v1/employee")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Neo\",\"salary\":999,\"age\":33,\"title\":\"Architect\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("9"));
    }

    //Expect: 200 and body "50"
    @Test
    void highestSalary_ok() throws Exception {
        Mockito.when(service.getAll()).thenReturn(List.of(
                Employee.builder().salary(10).build(),
                Employee.builder().salary(50).build(),
                Employee.builder().salary(30).build()
        ));
        mvc.perform(get("/api/v1/employee/highestSalary"))
                .andExpect(status().isOk())
                .andExpect(content().string("50"));
    }

    //Expect: 200 and first name is "B" after sorting by salary desc.
    @Test
    void topTenNames_ok() throws Exception {
        Mockito.when(service.getAll()).thenReturn(List.of(
                Employee.builder().name("A").salary(10).build(),
                Employee.builder().name("B").salary(50).build(),
                Employee.builder().name("C").salary(30).build()
        ));
        mvc.perform(get("/api/v1/employee/topTenHighestEarningEmployeeNames"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("B"));
    }

    //Expect: 200 and body "Alice" (name of the deleted employee).
    @Test
    void delete_returnsName() throws Exception {
        Mockito.when(service.deleteById("1")).thenReturn("Alice");
        mvc.perform(delete("/api/v1/employee/1"))
                .andExpect(status().isOk())
                .andExpect(content().string("Alice"));
    }
}