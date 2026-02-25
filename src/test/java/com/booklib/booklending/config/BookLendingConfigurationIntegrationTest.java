package com.booklib.booklending.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class BookLendingConfigurationIntegrationTest {

    @Nested
    @DisplayName("Default Property Values")
    class DefaultValuesTest {

        private final ApplicationContextRunner defaultContextRunner = new ApplicationContextRunner()
                .withUserConfiguration(BookLendingConfiguration.class);

        @Test
        void shouldUseDefaultValues_WhenNoPropertiesProvided() {
            defaultContextRunner.run(context -> {
                BookLendingConfiguration config = context.getBean(BookLendingConfiguration.class);
                assertNotNull(config);
                assertEquals(14, config.getLoanPeriodDays());
                assertEquals(5, config.getMaxLoansPerMember());
                assertEquals(3, config.getLateFineDays());
                assertEquals(7, config.getRenewalPeriodDays());
                assertEquals(1, config.getMaxRenewals());
            });
        }
    }

    @Nested
    @DisplayName("Custom Property Values")
    class CustomValuesTest {

        private final ApplicationContextRunner customContextRunner = new ApplicationContextRunner()
                .withUserConfiguration(BookLendingConfiguration.class)
                .withPropertyValues(
                        "app.rules.loan-period-days=21",
                        "app.rules.max-loans-per-member=3",
                        "app.rules.late-fine-days=5",
                        "app.rules.renewal-period-days=10",
                        "app.rules.max-renewals=2"
                );

        @Test
        void shouldLoadContext_WhenCustomPropertiesProvided() {
            customContextRunner.run(context -> {
                BookLendingConfiguration config = context.getBean(BookLendingConfiguration.class);
                assertNotNull(config);
            });
        }

        @ParameterizedTest
        @CsvSource({
                "loan-period-days, 21",
                "max-loans-per-member, 3",
                "late-fine-days, 5",
                "renewal-period-days, 10",
                "max-renewals, 2"
        })
        void shouldInjectCustomProperty_WhenProvided(String propertyKey, int expectedValue) {
            customContextRunner.run(context -> {
                BookLendingConfiguration config = context.getBean(BookLendingConfiguration.class);
                
                switch (propertyKey) {
                    case "loan-period-days" -> assertEquals(expectedValue, config.getLoanPeriodDays());
                    case "max-loans-per-member" -> assertEquals(expectedValue, config.getMaxLoansPerMember());
                    case "late-fine-days" -> assertEquals(expectedValue, config.getLateFineDays());
                    case "renewal-period-days" -> assertEquals(expectedValue, config.getRenewalPeriodDays());
                    case "max-renewals" -> assertEquals(expectedValue, config.getMaxRenewals());
                    default -> throw new IllegalArgumentException("Unknown property: " + propertyKey);
                }
            });
        }

        @Test
        void shouldInjectAllCustomProperties_WhenProvided() {
            customContextRunner.run(context -> {
                BookLendingConfiguration config = context.getBean(BookLendingConfiguration.class);
                
                assertEquals(21, config.getLoanPeriodDays());
                assertEquals(3, config.getMaxLoansPerMember());
                assertEquals(5, config.getLateFineDays());
                assertEquals(10, config.getRenewalPeriodDays());
                assertEquals(2, config.getMaxRenewals());
            });
        }
    }

    @Nested
    @DisplayName("Property Validation")
    class PropertyValidationTest {

        @Test
        void shouldHandlePartialPropertyOverride_WhenSomePropertiesProvided() {
            new ApplicationContextRunner()
                    .withUserConfiguration(BookLendingConfiguration.class)
                    .withPropertyValues("app.rules.loan-period-days=30")
                    .run(context -> {
                        BookLendingConfiguration config = context.getBean(BookLendingConfiguration.class);
                        
                        assertEquals(30, config.getLoanPeriodDays());
                        assertEquals(5, config.getMaxLoansPerMember()); // default value
                        assertEquals(3, config.getLateFineDays()); // default value
                        assertEquals(7, config.getRenewalPeriodDays()); // default value
                        assertEquals(1, config.getMaxRenewals()); // default value
                    });
        }

        @Test
        void shouldHandleZeroValues_WhenPropertiesSetToZero() {
            new ApplicationContextRunner()
                    .withUserConfiguration(BookLendingConfiguration.class)
                    .withPropertyValues("app.rules.loan-period-days=0")
                    .run(context -> {
                        BookLendingConfiguration config = context.getBean(BookLendingConfiguration.class);
                        assertEquals(0, config.getLoanPeriodDays());
                        assertEquals(5, config.getMaxLoansPerMember()); // default value
                    });
        }
    }
}
