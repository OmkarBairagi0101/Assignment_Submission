package com.reliaquest.api.service.serviceImpl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.reliaquest.api.config.RestConfig;
import com.reliaquest.api.model.*;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.*;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

// Test for EmployeeServiceImpl
class EmployeeServiceImplTest {

    private RestTemplate rest;
    private MockRestServiceServer server;
    private EmployeeServiceImpl service;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setup() {
        // Build a RestTemplate that can serialize/deserialize JSON
        rest = new RestConfig().restTemplate(new org.springframework.boot.web.client.RestTemplateBuilder()
                .additionalMessageConverters(new MappingJackson2HttpMessageConverter()));
        server = MockRestServiceServer.createServer(rest);
        service = new EmployeeServiceImpl(rest);
        // Override @Value baseUrl for tests
        try {
            var f = EmployeeServiceImpl.class.getDeclaredField("baseUrl");
            f.setAccessible(true);
            f.set(service, "http://mock/api/v1/employee");
        } catch (Exception ignored) {}
    }

    @Test
    void getAll_mapsCorrectly() throws Exception {
        // Arrange a fake server response
        var se = ServerEmployee.builder().id("1").name("Alice").salary(10).build();
        var body = new ServerResponse<>(List.of(se), "ok", null);
        var json = mapper.writeValueAsString(body);

        // Client getting to base URL getting 200 response with JSON body
        server.expect(once(), requestTo("http://mock/api/v1/employee"))
                .andExpect(method(GET))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        // Act
        var list = service.getAll();

        //Assert
        assertThat(list).hasSize(1);
        assertThat(list.get(0).getName()).isEqualTo("Alice");
    }

    @Test
    void create_mapsCorrectly() throws Exception {
        // Arrange a fake server response
        var se = ServerEmployee.builder().id("9").name("Neo").salary(999).build();
        var body = new ServerResponse<>(se, "ok", null);
        var json = mapper.writeValueAsString(body);

        // Client getting to base URL getting 200 response with JSON body
        server.expect(once(), requestTo("http://mock/api/v1/employee"))
                .andExpect(method(POST))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

        // Act
        var created = service.create(new CreateEmployeeInput("Neo", 999, 33, "Architect"));

        // Assert
        assertThat(created.getId()).isEqualTo("9");
    }
}