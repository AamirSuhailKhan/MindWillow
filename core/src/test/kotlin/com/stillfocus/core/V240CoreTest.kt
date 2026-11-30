package com.stillfocus.core
import org.junit.jupiter.api.Test
class V240CoreTest {
    @Test fun sourcePatchRegressions() { check(V240RegressionCases.runAll() == 17) }
}
