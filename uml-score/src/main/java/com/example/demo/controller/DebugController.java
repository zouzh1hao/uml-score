package com.example.demo.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class DebugController {

    private final JdbcTemplate jdbcTemplate;

    public DebugController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/api/debug/tables")
    public List<Map<String, Object>> showTables() {
        return jdbcTemplate.queryForList("SHOW TABLES");
    }

    @GetMapping("/api/debug/schema")
    public List<Map<String, Object>> showSchema(@RequestParam String table) {
        return jdbcTemplate.queryForList("DESCRIBE " + table);
    }
}
