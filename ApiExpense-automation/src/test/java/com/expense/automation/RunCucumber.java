package com.expense.automation;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

@Suite
@IncludeEngines("cucumber")
@SelectClasspathResource("com/expense/automation")
@ConfigurationParameter(key = "cucumber.glue", value = "com.expense.automation")
public class RunCucumber {
}
