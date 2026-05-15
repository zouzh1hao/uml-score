package com.example.demo.repository;

import com.example.demo.entity.ModelCapability;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class ModelCapabilityRepository {

    private final JdbcTemplate jdbcTemplate;

    public ModelCapabilityRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<ModelCapability> rowMapper = (rs, rowNum) -> {
        ModelCapability mc = new ModelCapability();
        mc.setId(rs.getLong("id"));
        mc.setModelName(rs.getString("model_name"));
        mc.setCapabilityScore(rs.getDouble("capability_score"));
        mc.setTotalEvaluations(rs.getInt("total_evaluations"));
        mc.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        mc.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
        return mc;
    };

    public ModelCapability findByModelName(String modelName) {
        List<ModelCapability> list = jdbcTemplate.query(
                "SELECT * FROM model_capability WHERE model_name = ?",
                rowMapper,
                modelName
        );
        return list.isEmpty() ? null : list.get(0);
    }

    public List<ModelCapability> findAll() {
        return jdbcTemplate.query("SELECT * FROM model_capability ORDER BY capability_score DESC", rowMapper);
    }

    public void insert(ModelCapability mc) {
        jdbcTemplate.update(
                "INSERT INTO model_capability (model_name, capability_score, total_evaluations) VALUES (?, ?, ?)",
                mc.getModelName(),
                mc.getCapabilityScore(),
                mc.getTotalEvaluations()
        );
    }

    public void update(ModelCapability mc) {
        jdbcTemplate.update(
                "UPDATE model_capability SET capability_score = ?, total_evaluations = ? WHERE model_name = ?",
                mc.getCapabilityScore(),
                mc.getTotalEvaluations(),
                mc.getModelName()
        );
    }
}
