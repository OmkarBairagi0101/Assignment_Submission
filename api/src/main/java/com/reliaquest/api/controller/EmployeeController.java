package com.reliaquest.api.controller;

import com.reliaquest.api.model.CreateEmployeeInput;
import com.reliaquest.api.model.Employee;
import com.reliaquest.api.service.EmployeeService;
import jakarta.validation.Valid;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

//REST controller mapping HTTP routes -> EmployeeServiceImpl -> forms HTTP response

@RestController
@RequestMapping("/api/v1/employee")
@RequiredArgsConstructor
public class EmployeeController implements IEmployeeController<Employee, CreateEmployeeInput> {

    private final EmployeeService service;

    @Override
    @GetMapping
    public ResponseEntity<List<Employee>> getAllEmployees() {
        //Fetches from mock server and return all Employees
        return ResponseEntity.ok(service.getAll());
    }

    @Override
    @GetMapping("/search/{searchString}")
    public ResponseEntity<List<Employee>> getEmployeesByNameSearch(@PathVariable String searchString) {
        //Fetches employee from mock server based on employee's name and returns in response
        var q = searchString == null ? "" : searchString.toLowerCase();
        var result = service.getAll().stream()
                .filter(e -> e.getName() != null && e.getName().toLowerCase().contains(q))
                .toList();
        return ResponseEntity.ok(result);
    }

    @Override
    @GetMapping("/{id}")
    public ResponseEntity<Employee> getEmployeeById(@PathVariable String id) {
        //Fetches employee from mock server based on employee's ID and returns in response
        return service.getById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @Override
    @GetMapping("/highestSalary")
    public ResponseEntity<Integer> getHighestSalaryOfEmployees() {
        //Fetches all employees, by filtering max salary, return that salary as a response
        Integer max = service.getAll().stream()
                .map(Employee::getSalary)
                .filter(s -> s != null)
                .max(Integer::compareTo)
                .orElse(0);
        return ResponseEntity.ok(max);
    }

    @Override
    @GetMapping("/topTenHighestEarningEmployeeNames")
    public ResponseEntity<List<String>> getTopTenHighestEarningEmployeeNames() {
        //Fetches all employees from mock server, after sorting return top 10 salaried employees
        var names = service.getAll().stream()
                .sorted(Comparator.comparing(Employee::getSalary,
                        Comparator.nullsLast(Comparator.naturalOrder())).reversed())
                .limit(10)
                .map(Employee::getName)
                .toList();
        return ResponseEntity.ok(names);
    }

    //Validation runs because controller has @Valid on the body
    @Override
    @PostMapping
    public ResponseEntity<Employee> createEmployee(@Valid @RequestBody CreateEmployeeInput employeeInput) {
        //Create new Employee
        return ResponseEntity.ok(service.create(employeeInput));
    }

    @Override
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteEmployeeById(@PathVariable String id) {
        //Delete employee based on employeeId
        var name = service.deleteById(id);
        return ResponseEntity.ok(name);
    }
}
