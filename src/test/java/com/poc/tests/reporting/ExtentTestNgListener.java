package com.poc.tests.reporting;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;
import org.testng.IExecutionListener;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.nio.file.Files;
import java.nio.file.Path;

public class ExtentTestNgListener implements ITestListener, IExecutionListener {
    private static final ThreadLocal<ExtentTest> CURRENT_TEST = new ThreadLocal<>();
    private static ExtentReports extent;

    @Override
    public void onExecutionStart() {
        try {
            Path reportPath = Path.of("target", "extent-reports", "testng.html");
            Files.createDirectories(reportPath.getParent());
            ExtentSparkReporter spark = new ExtentSparkReporter(reportPath.toString());
            spark.config().setDocumentTitle("REST Assured TestNG Results");
            spark.config().setReportName("API Automation - TestNG");
            spark.config().setTheme(Theme.DARK);
            extent = new ExtentReports();
            extent.attachReporter(spark);
            extent.setSystemInfo("Framework", "REST Assured / TestNG");
            extent.setSystemInfo("Java Version", System.getProperty("java.version"));
            extent.setSystemInfo("Operating System", System.getProperty("os.name"));
        } catch (Exception exception) {
            throw new IllegalStateException("Could not initialize the TestNG Extent report", exception);
        }
    }

    @Override
    public void onTestStart(ITestResult result) {
        String testName = result.getMethod().getDescription();
        if (testName == null || testName.isBlank()) {
            testName = result.getMethod().getMethodName();
        }
        CURRENT_TEST.set(extent.createTest(testName)
                .assignCategory(result.getTestClass().getName()));
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        testFor(result).log(Status.PASS, "Test passed");
        CURRENT_TEST.remove();
    }

    @Override
    public void onTestFailure(ITestResult result) {
        testFor(result).log(Status.FAIL, result.getThrowable());
        CURRENT_TEST.remove();
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        testFor(result).log(Status.SKIP, result.getThrowable());
        CURRENT_TEST.remove();
    }

    @Override
    public void onExecutionFinish() {
        if (extent != null) {
            extent.flush();
        }
    }

    private ExtentTest testFor(ITestResult result) {
        ExtentTest test = CURRENT_TEST.get();
        if (test == null) {
            String name = result.getMethod().getDescription();
            if (name == null || name.isBlank()) {
                name = result.getMethod().getMethodName();
            }
            test = extent.createTest(name).assignCategory(result.getTestClass().getName());
            CURRENT_TEST.set(test);
        }
        return test;
    }
}
