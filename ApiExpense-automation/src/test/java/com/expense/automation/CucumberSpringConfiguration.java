package com.expense.automation;

import com.expense.automation.config.AutomationTestContextConfiguration;
import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;

@CucumberContextConfiguration
@SpringBootTest(classes = AutomationTestContextConfiguration.class)
public class CucumberSpringConfiguration {
}
