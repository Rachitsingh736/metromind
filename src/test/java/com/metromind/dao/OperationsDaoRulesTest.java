package com.metromind.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class OperationsDaoRulesTest {

    @Test
    void masksCardNumbersWithoutExposingTheFullValue() {
        assertEquals("****", OperationsDAO.mask("12"));
        assertEquals("****7890", OperationsDAO.mask("1234567890"));
    }

    @Test
    void rejectsInvalidCrowdLevelsWithoutMysql() {
        OperationsDAO dao = new OperationsDAO();
        assertThrows(IllegalArgumentException.class,
                () -> dao.recordCrowd(1, 10, "PACKED"));
        assertThrows(IllegalArgumentException.class,
                () -> dao.recordCrowd(1, -1, "LOW"));
    }
}
