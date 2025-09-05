package com.reliaquest.api.service.serviceImpl;

import com.reliaquest.api.model.CreateEmployeeInput;
import com.reliaquest.api.model.DeleteByNameRequest;
import com.reliaquest.api.model.Employee;
import com.reliaquest.api.model.ServerEmployee;
import com.reliaquest.api.model.ServerResponse;
import com.reliaquest.api.service.EmployeeService;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

//Talks to mock server http://localhost:8112/api/v1/employee using RestTemplate

@Slf4j
@Service
@RequiredArgsConstructor
public class EmployeeServiceImpl implements EmployeeService {

    private final RestTemplate rest;

    // Base URL for the mock server
    @Value("${upstream.employee.base-url:http://localhost:8112/api/v1/employee}")
    private String baseUrl;

    @Override
    public List<Employee> getAll() {
        log.info("Fetching All Employees from Server");
        var type = new ParameterizedTypeReference<ServerResponse<List<ServerEmployee>>>() {};
        var resp = exchangeWithRetry(baseUrl, HttpMethod.GET, HttpEntity.EMPTY, type);
        var list = Optional.ofNullable(resp.getBody()).map(ServerResponse::getData).orElse(List.of());
        log.debug("List of Existing Employees : {}", list);
        return list.stream().map(this::toEmployee).toList();
    }

    @Override
    public Optional<Employee> getById(String id) {
        var type = new ParameterizedTypeReference<ServerResponse<ServerEmployee>>() {};
        try {
            log.info("Fetching Employees by EmployeeId from Server");
            var resp = exchangeWithRetry(baseUrl + "/" + id, HttpMethod.GET, HttpEntity.EMPTY, type);
            var se = Optional.ofNullable(resp.getBody()).map(ServerResponse::getData).orElse(null);
            log.info("Employee Details : {}", se);
            return se == null ? Optional.empty() : Optional.of(toEmployee(se));
        } catch (HttpClientErrorException.NotFound e) {
            //If Record doesn't exist, passing as optional empty
            return Optional.empty();
        }
    }

    @Override
    public Employee create(CreateEmployeeInput input) {
        log.info("Creating new Employee");
        var type = new ParameterizedTypeReference<ServerResponse<ServerEmployee>>() {};
        var resp = exchangeWithRetry(baseUrl, HttpMethod.POST, new HttpEntity<>(input), type);

        //If creation failed, throwing 502 bad gateway/network error response
        var se = Optional.ofNullable(resp.getBody()).map(ServerResponse::getData)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Empty create response"));
        return toEmployee(se);
    }

    @Override
    public String deleteById(String id) {
        log.info("Deleting Employee by employeeId : {}", id);
        var empOpt = getById(id);

        //If record doesn't exist, throwing 404 not found error response
        if (empOpt.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found");
        }
        var name = empOpt.get().getName();

        var type = new ParameterizedTypeReference<ServerResponse<Boolean>>() {};
        var resp = exchangeWithRetry(baseUrl, HttpMethod.DELETE, new HttpEntity<>(new DeleteByNameRequest(name)), type);
        var ok = Optional.ofNullable(resp.getBody()).map(ServerResponse::getData).orElse(false);

        //If deletion failed, throwing 502 bad gateway/network error response
        if (!ok) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Employee delete failed");
        }
        log.info("Employee record for : {} : deleted successfully", name);
        return name;
    }

    //Map server response to internal employee model
    private Employee toEmployee(ServerEmployee s) {
        return Employee.builder()
                .id(s.getId())
                .name(s.getName())
                .salary(s.getSalary())
                .age(s.getAge())
                .title(s.getTitle())
                .email(s.getEmail())
                .build();
    }

    private <T> ResponseEntity<T> exchangeWithRetry(String url, HttpMethod method, HttpEntity<?> entity, ParameterizedTypeReference<T> type) {
        log.info("Exchanging details : {} : for method : {}", entity, method);
        int attempts = 0;
        long backoffMs = 500;               // initial delay between retries
        final int maxAttempts = 5;          // retry a few times for 429
        final long maxBackoffMs = 2_000;    // sleep limit to avoid long blocks

        while (true) {
            try {
                return rest.exchange(url, method, entity, type);
            } catch (HttpClientErrorException.TooManyRequests e) {
                // Server responded too many requests, so retrying
                attempts++;
                if (attempts >= maxAttempts) {
                    // Max attempts over, informing client to retry later
                    log.info("Max retry attempts are over, please wait and retry after some time.");
                    throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Server rate limited");
                }
                long sleepMs = Math.min(backoffMs, maxBackoffMs);
                log.warn("429 from server (attempt {}/{}), sleeping ~{}ms", attempts, maxAttempts, sleepMs);
                sleep(sleepMs);
                backoffMs = Math.min((long) (backoffMs * 1.8), maxBackoffMs);
            } catch (HttpClientErrorException.NotFound e) {
                throw e;
            } catch (HttpClientErrorException e) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Server 4xx: " + e.getStatusCode());
            } catch (RestClientException e) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Server error", e);
            }
        }
    }

    private void sleep(long ms) {
        try { Thread.sleep(ms); }
        catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
    }
}
