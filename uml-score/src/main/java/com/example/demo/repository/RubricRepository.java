package com.example.demo.repository;

import com.example.demo.entity.Rubric;
import com.example.demo.entity.RubricItem;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

@Repository
public class RubricRepository {

    private final JdbcTemplate jdbcTemplate;

    public RubricRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<Rubric> rubricRowMapper = (rs, rowNum) -> {
        Rubric r = new Rubric();
        r.setId(rs.getLong("id"));
        r.setAssignmentId(rs.getLong("assignment_id"));
        r.setTotalScore(rs.getInt("total_score"));
        r.setCreateTime(rs.getTimestamp("create_time").toLocalDateTime());
        return r;
    };

    private final RowMapper<RubricItem> itemRowMapper = (rs, rowNum) -> {
        RubricItem i = new RubricItem();
        i.setId(rs.getLong("id"));
        i.setRubricId(rs.getLong("rubric_id"));
        i.setItemName(rs.getString("item_name"));
        i.setSuggestedAnswer(rs.getString("suggested_answer"));
        i.setScoreRule(rs.getString("score_rule"));
        i.setMaxScore(rs.getInt("max_score"));
        return i;
    };

    public Rubric findByAssignmentId(Long assignmentId) {
        List<Rubric> list = jdbcTemplate.query("SELECT * FROM rubric WHERE assignment_id = ?", rubricRowMapper, assignmentId);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<RubricItem> findItemsByRubricId(Long rubricId) {
        return jdbcTemplate.query("SELECT * FROM rubric_item WHERE rubric_id = ?", itemRowMapper, rubricId);
    }

    public Long saveRubric(Rubric rubric) {
        String sql = "INSERT INTO rubric (assignment_id, total_score) VALUES (?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, rubric.getAssignmentId());
            ps.setInt(2, rubric.getTotalScore());
            return ps;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    public void saveRubricItem(RubricItem item) {
        String sql = "INSERT INTO rubric_item (rubric_id, item_name, suggested_answer, score_rule, max_score) VALUES (?, ?, ?, ?, ?)";
        jdbcTemplate.update(sql, item.getRubricId(), item.getItemName(), item.getSuggestedAnswer(), item.getScoreRule(), item.getMaxScore());
    }

    public void deleteRubricByAssignmentId(Long assignmentId) {
        // Cascade delete will handle items if configured in DB, but let's be safe or rely on DB
        // Assuming DB FK ON DELETE CASCADE
        jdbcTemplate.update("DELETE FROM rubric WHERE assignment_id = ?", assignmentId);
    }
}
