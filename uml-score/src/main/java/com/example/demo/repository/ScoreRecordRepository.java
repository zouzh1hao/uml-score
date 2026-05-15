package com.example.demo.repository;

import com.example.demo.entity.ScoreRecord;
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
public class ScoreRecordRepository {

    private final JdbcTemplate jdbcTemplate;

    public ScoreRecordRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<ScoreRecord> rowMapper = (rs, rowNum) -> {
        ScoreRecord r = new ScoreRecord();
        r.setId(rs.getLong("id"));
        r.setAssignmentId(rs.getLong("assignment_id"));
        r.setAssignmentName(rs.getString("assignment_name"));
        r.setStudentId(rs.getString("student_id"));
        r.setStudentName(rs.getString("student_name"));
        r.setTotalScore(rs.getInt("total_score"));
        r.setScoreDetail(rs.getString("score_detail"));
        r.setSubmitTime(rs.getTimestamp("submit_time").toLocalDateTime());
        r.setInitialScore(rs.getObject("initial_score") != null ? rs.getInt("initial_score") : null);
        r.setIgnoredDeductionsPoints(rs.getObject("ignored_deductions_points") != null ? rs.getInt("ignored_deductions_points") : null);
        r.setAccuracyScore(rs.getObject("accuracy_score") != null ? rs.getDouble("accuracy_score") : null);
        return r;
    };

    public List<ScoreRecord> findByAssignmentId(Long assignmentId) {
        return jdbcTemplate.query("SELECT * FROM score_record WHERE assignment_id = ? ORDER BY submit_time DESC", rowMapper, assignmentId);
    }

    public ScoreRecord findById(Long id) {
        List<ScoreRecord> list = jdbcTemplate.query("SELECT * FROM score_record WHERE id = ?", rowMapper, id);
        return list.isEmpty() ? null : list.get(0);
    }

    public Long save(ScoreRecord record) {
        String sql = "INSERT INTO score_record (assignment_id, assignment_name, student_id, student_name, total_score, score_detail, initial_score, ignored_deductions_points, accuracy_score) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, record.getAssignmentId());
            ps.setString(2, record.getAssignmentName());
            ps.setString(3, record.getStudentId());
            ps.setString(4, record.getStudentName());
            ps.setInt(5, record.getTotalScore());
            ps.setString(6, record.getScoreDetail());
            if (record.getInitialScore() != null) {
                ps.setInt(7, record.getInitialScore());
            } else {
                ps.setNull(7, java.sql.Types.INTEGER);
            }
            if (record.getIgnoredDeductionsPoints() != null) {
                ps.setInt(8, record.getIgnoredDeductionsPoints());
            } else {
                ps.setNull(8, java.sql.Types.INTEGER);
            }
            if (record.getAccuracyScore() != null) {
                ps.setDouble(9, record.getAccuracyScore());
            } else {
                ps.setNull(9, java.sql.Types.DOUBLE);
            }
            return ps;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }
    
    public void update(ScoreRecord record) {
        String sql = "UPDATE score_record SET total_score = ?, score_detail = ?, initial_score = ?, ignored_deductions_points = ?, accuracy_score = ? WHERE id = ?";
        jdbcTemplate.update(sql, record.getTotalScore(), record.getScoreDetail(), record.getInitialScore(), record.getIgnoredDeductionsPoints(), record.getAccuracyScore(), record.getId());
    }

    public int countByAssignmentId(Long assignmentId) {
        Integer count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM score_record WHERE assignment_id = ?", 
            Integer.class, 
            assignmentId
        );
        return count != null ? count : 0;
    }
}
