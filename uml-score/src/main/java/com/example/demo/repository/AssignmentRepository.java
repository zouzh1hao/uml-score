package com.example.demo.repository;

import com.example.demo.entity.Assignment;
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
public class AssignmentRepository {

    private final JdbcTemplate jdbcTemplate;

    public AssignmentRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<Assignment> rowMapper = new RowMapper<>() {
        @Override
        public Assignment mapRow(ResultSet rs, int rowNum) throws SQLException {
            Assignment a = new Assignment();
            a.setId(rs.getLong("id"));
            a.setAssignmentName(rs.getString("assignment_name"));
            a.setAssignmentDescription(rs.getString("assignment_description"));
            a.setAssignmentType(rs.getString("assignment_type"));
            a.setReferenceImage(rs.getString("reference_image"));
            a.setCreateTime(rs.getTimestamp("create_time").toLocalDateTime());
            a.setDeleted(rs.getInt("deleted"));
            return a;
        }
    };

    public List<Assignment> findAll() {
        return jdbcTemplate.query("SELECT * FROM assignment WHERE deleted = 0 ORDER BY create_time DESC", rowMapper);
    }

    public Assignment findById(Long id) {
        List<Assignment> list = jdbcTemplate.query("SELECT * FROM assignment WHERE id = ? AND deleted = 0", rowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public Long save(Assignment assignment) {
        String sql = "INSERT INTO assignment (assignment_name, assignment_description, assignment_type, reference_image, create_time, deleted) VALUES (?, ?, ?, ?, ?, 0)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, assignment.getAssignmentName());
            ps.setString(2, assignment.getAssignmentDescription());
            ps.setString(3, assignment.getAssignmentType());
            ps.setString(4, assignment.getReferenceImage());
            ps.setTimestamp(5, java.sql.Timestamp.valueOf(assignment.getCreateTime()));
            return ps;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    public void update(Assignment assignment) {
        String sql = "UPDATE assignment SET assignment_name = ?, assignment_description = ?, assignment_type = ?, reference_image = ? WHERE id = ?";
        jdbcTemplate.update(sql, assignment.getAssignmentName(), assignment.getAssignmentDescription(), assignment.getAssignmentType(), assignment.getReferenceImage(), assignment.getId());
    }

    public void delete(Long id) {
        String sql = "UPDATE assignment SET deleted = 1 WHERE id = ?";
        jdbcTemplate.update(sql, id);
    }
}
