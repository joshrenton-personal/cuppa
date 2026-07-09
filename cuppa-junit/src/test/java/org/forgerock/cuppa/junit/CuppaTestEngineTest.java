/*
 * Copyright 2015-2016 ForgeRock AS.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.forgerock.cuppa.junit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.forgerock.cuppa.Cuppa.*;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectUniqueId;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.assertj.core.api.Assertions;
import org.forgerock.cuppa.functions.TestFunction;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.TestSource;
import org.junit.platform.engine.support.descriptor.ClassSource;
import org.junit.platform.engine.support.descriptor.FilePosition;
import org.junit.platform.launcher.Launcher;
import org.junit.platform.launcher.LauncherDiscoveryRequest;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.TestPlan;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.testng.annotations.Test;

public class CuppaTestEngineTest {

    /** The line of the {@code describe} in {@link SourceLocationTest}; the {@code when} and {@code it} follow it. */
    private static final int SOURCE_LOCATION_DESCRIBE_LINE = 665;

    @Test
    public void shouldReportPassingTest() {

        //When
        RecordingListener result = execute(PassingTest.class);

        //Then
        assertThat(result.failureCount()).isEqualTo(0);
        assertThat(result.started).isEqualTo(1);
        assertThat(result.skipped).isEqualTo(0);
    }

    @Test
    public void shouldReportFailingTest() {

        //When
        RecordingListener result = execute(FailingTest.class);

        //Then
        assertThat(result.started).isEqualTo(1);
        assertThat(result.skipped).isEqualTo(0);
        assertThat(result.failureCount()).isEqualTo(1);
    }

    @Test
    public void shouldReportFailingTestDescription() {

        //When
        RecordingListener result = execute(FailingTest.class);

        //Then
        assertThat(result.failedTests()).hasSize(1);
        assertThat(result.failedTests().get(0).getDisplayName()).isEqualTo("shows a failing test as failing");
    }

    @Test
    public void shouldReportErroringTest() {

        //When
        RecordingListener result = execute(ErroringTest.class);

        //Then
        assertThat(result.started).isEqualTo(1);
        assertThat(result.skipped).isEqualTo(0);
        assertThat(result.failureCount()).isEqualTo(1);
    }

    @Test
    public void shouldReportErroringTestDescription() {

        //When
        RecordingListener result = execute(ErroringTest.class);

        //Then
        assertThat(result.failedTests()).hasSize(1);
        TestIdentifier failed = result.failedTests().get(0);
        assertThat(failed.getDisplayName()).isEqualTo("erroring test");
        assertThat(result.throwableFor(failed)).hasMessage("Test is bad").isInstanceOf(RuntimeException.class);
    }

    @Test
    public void shouldReportPendingTest() {

        //When
        RecordingListener result = execute(PendingTest.class);

        //Then
        assertThat(result.failureCount()).isEqualTo(0);
        assertThat(result.started).isEqualTo(0);
        assertThat(result.skipped).isEqualTo(1);
    }

    @Test
    public void shouldReportSkippedTest() {

        //When
        RecordingListener result = execute(SkippedTest.class);

        //Then
        assertThat(result.failureCount()).isEqualTo(0);
        assertThat(result.started).isEqualTo(0);
        assertThat(result.skipped).isEqualTo(1);
    }

    @Test
    public void shouldReportFailingBeforeHookTest() {

        //When
        RecordingListener result = execute(FailingBeforeHookTest.class);

        //Then
        assertThat(result.started).isEqualTo(0);
        assertThat(result.skipped).isEqualTo(1);
        assertThat(result.failureCount()).isEqualTo(1);
    }

    @Test
    public void shouldReportFailingAfterHookTest() {

        //When
        RecordingListener result = execute(FailingAfterHookTest.class);

        //Then
        assertThat(result.started).isEqualTo(1);
        assertThat(result.skipped).isEqualTo(0);
        assertThat(result.failureCount()).isEqualTo(1);
    }

    @Test
    public void shouldReportFailingBeforeEachHookTest() {

        //When
        RecordingListener result = execute(FailingBeforeEachHookTest.class);

        //Then
        assertThat(result.started).isEqualTo(0);
        assertThat(result.skipped).isEqualTo(1);
        assertThat(result.failureCount()).isEqualTo(1);
    }

    @Test
    public void shouldReportFailingAfterEachHookTest() {

        //When
        RecordingListener result = execute(FailingAfterEachHookTest.class);

        //Then
        assertThat(result.started).isEqualTo(1);
        assertThat(result.skipped).isEqualTo(0);
        assertThat(result.failureCount()).isEqualTo(1);
    }

    @Test
    public void shouldReportCorrectStructureOfSuite() {

        //When
        TestPlan testPlan = discover(PassingTest.class);

        //Then
        List<TestIdentifier> roots = new ArrayList<>(testPlan.getRoots());
        assertThat(roots).hasSize(1);
        TestIdentifier engine = roots.get(0);
        assertThat(engine.getDisplayName()).isEqualTo("Cuppa");

        List<TestIdentifier> describeChildren = children(testPlan, engine);
        assertThat(describeChildren).hasSize(1);
        TestIdentifier describe = describeChildren.get(0);
        assertThat(describe.isContainer()).isTrue();
        assertThat(describe.getDisplayName()).isEqualTo("Cuppa");

        List<TestIdentifier> whenChildren = children(testPlan, describe);
        assertThat(whenChildren).hasSize(1);
        TestIdentifier when = whenChildren.get(0);
        assertThat(when.isContainer()).isTrue();
        assertThat(when.getDisplayName()).isEqualTo("when running with CuppaRunner");

        List<TestIdentifier> testChildren = children(testPlan, when);
        assertThat(testChildren).hasSize(1);
        TestIdentifier test = testChildren.get(0);
        assertThat(test.isTest()).isTrue();
        assertThat(test.getDisplayName()).isEqualTo("shows a passing test as passing");
    }

    @Test
    public void shouldReportSameTestIdentifiersAsGivenBeforeStart() {

        //When
        TestPlan testPlan = discover(PassingTest.class);
        RecordingListener result = execute(PassingTest.class);

        //Then
        List<String> discoveredTestIds = new ArrayList<>();
        collectTests(testPlan, testPlan.getRoots(), discoveredTestIds);
        List<String> startedTestIds = new ArrayList<>();
        result.startedTests.forEach(t -> startedTestIds.add(t.getUniqueId()));

        assertThat(startedTestIds).hasSize(1);
        assertThat(startedTestIds).isEqualTo(discoveredTestIds);
    }

    @Test
    public void shouldReportDistinctIdentifiersForTestsWithSameName() {

        //When
        TestPlan testPlan = discover(DuplicateTests.class);

        //Then
        List<String> testIds = new ArrayList<>();
        collectTests(testPlan, testPlan.getRoots(), testIds);

        assertThat(testIds).hasSize(2);
        assertThat(testIds.get(0)).isNotEqualTo(testIds.get(1));
    }

    @Test
    public void shouldReportDistinctIdentifiersForTestBlocksWithSameName() {

        //When
        TestPlan testPlan = discover(DuplicateTestBlocks.class);

        //Then
        List<TestIdentifier> whenBlocks = new ArrayList<>();
        collectContainersNamed(testPlan, testPlan.getRoots(), "when duplicate test blocks", whenBlocks);

        assertThat(whenBlocks).hasSize(2);
        assertThat(whenBlocks.get(0).getUniqueId()).isNotEqualTo(whenBlocks.get(1).getUniqueId());
    }

    @Test
    public void shouldReportDescriptionsInCorrectOrder() {

        //When
        TestPlan testPlan = discover(TestsAndTestBlocks.class);

        //Then
        TestIdentifier engine = new ArrayList<>(testPlan.getRoots()).get(0);
        TestIdentifier describe = children(testPlan, engine).get(0);
        List<TestIdentifier> describeChildren = children(testPlan, describe);

        assertThat(describeChildren).hasSize(3);
        assertThat(describeChildren.get(0).getDisplayName()).startsWith("a");
        assertThat(describeChildren.get(1).getDisplayName()).startsWith("b");
        assertThat(describeChildren.get(2).getDisplayName()).startsWith("when c");
        assertThat(children(testPlan, describeChildren.get(2)).get(0).getDisplayName()).startsWith("d");
    }

    @Test
    public void shouldIgnoreClassNotAnnotatedWithCuppaTest() {

        //When
        TestPlan testPlan = discover(NotACuppaTest.class);

        //Then
        List<String> testIds = new ArrayList<>();
        collectTests(testPlan, testPlan.getRoots(), testIds);
        assertThat(testIds).isEmpty();
    }

    @Test
    public void shouldDiscoverClassAnnotatedWithCuppaTestMetaAnnotation() {

        //When
        TestPlan testPlan = discover(CuppaTestAnnotatedTest.class);

        //Then
        List<String> testIds = new ArrayList<>();
        collectTests(testPlan, testPlan.getRoots(), testIds);
        assertThat(testIds).hasSize(1);
    }

    @Test
    public void shouldReportSourceLineForBlocksAndTests() {

        //When
        TestPlan testPlan = discover(SourceLocationTest.class);

        //Then
        TestIdentifier engine = new ArrayList<>(testPlan.getRoots()).get(0);
        TestIdentifier describe = children(testPlan, engine).get(0);
        TestIdentifier when = children(testPlan, describe).get(0);
        TestIdentifier test = children(testPlan, when).get(0);

        int describeLine = lineOf(describe);
        int whenLine = lineOf(when);
        int testLine = lineOf(test);

        // Each node points at its own definition site, in source order, not at the class declaration.
        assertThat(describeLine).isLessThan(whenLine);
        assertThat(whenLine).isLessThan(testLine);
        assertThat(describeLine).isEqualTo(SOURCE_LOCATION_DESCRIBE_LINE);
        assertThat(whenLine).isEqualTo(SOURCE_LOCATION_DESCRIBE_LINE + 1);
        assertThat(testLine).isEqualTo(SOURCE_LOCATION_DESCRIBE_LINE + 2);
    }

    private static int lineOf(TestIdentifier identifier) {
        TestSource source = identifier.getSource()
                .orElseThrow(() -> new AssertionError("no source for " + identifier.getDisplayName()));
        FilePosition position = ((ClassSource) source).getPosition()
                .orElseThrow(() -> new AssertionError("no file position for " + identifier.getDisplayName()));
        return position.getLine();
    }

    @Test
    public void shouldRunOnlySelectedTestWhenRunByUniqueId() {

        //Given
        TestPlan testPlan = discover(MultipleTestsForSelection.class);
        TestIdentifier engine = new ArrayList<>(testPlan.getRoots()).get(0);
        TestIdentifier describe = children(testPlan, engine).get(0);
        TestIdentifier targetTest = children(testPlan, describe).stream()
                .filter(TestIdentifier::isTest)
                .filter(t -> t.getDisplayName().equals("second test"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("second test not found in plan"));

        //When
        RecordingListener result = executeByUniqueId(targetTest.getUniqueId());

        //Then
        assertThat(result.started).isEqualTo(1);
        assertThat(result.startedTests.get(0).getDisplayName()).isEqualTo("second test");
        assertThat(result.failureCount()).isEqualTo(0);
    }

    @Test
    public void shouldRunOnlySelectedBlockWhenRunByUniqueId() {

        //Given
        TestPlan testPlan = discover(MultipleBlocksForSelection.class);
        TestIdentifier engine = new ArrayList<>(testPlan.getRoots()).get(0);
        TestIdentifier describe = children(testPlan, engine).get(0);
        TestIdentifier targetBlock = children(testPlan, describe).stream()
                .filter(TestIdentifier::isContainer)
                .filter(t -> t.getDisplayName().equals("when second block"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("second block not found in plan"));

        //When
        RecordingListener result = executeByUniqueId(targetBlock.getUniqueId());

        //Then
        assertThat(result.started).isEqualTo(1);
        assertThat(result.startedTests.get(0).getDisplayName()).isEqualTo("test in second block");
        assertThat(result.failureCount()).isEqualTo(0);
    }

    private static RecordingListener execute(Class<?> testClass) {
        Launcher launcher = LauncherFactory.create();
        RecordingListener listener = new RecordingListener();
        launcher.execute(requestFor(testClass), listener);
        return listener;
    }

    private static RecordingListener executeByUniqueId(String uniqueId) {
        Launcher launcher = LauncherFactory.create();
        RecordingListener listener = new RecordingListener();
        LauncherDiscoveryRequest request = LauncherDiscoveryRequestBuilder.request()
                .selectors(selectUniqueId(uniqueId)).build();
        launcher.execute(request, listener);
        return listener;
    }

    private static TestPlan discover(Class<?> testClass) {
        return LauncherFactory.create().discover(requestFor(testClass));
    }

    private static LauncherDiscoveryRequest requestFor(Class<?> testClass) {
        return LauncherDiscoveryRequestBuilder.request().selectors(selectClass(testClass)).build();
    }

    private static List<TestIdentifier> children(TestPlan testPlan, TestIdentifier parent) {
        return new ArrayList<>(testPlan.getChildren(parent));
    }

    private static void collectTests(TestPlan testPlan, Iterable<TestIdentifier> identifiers, List<String> testIds) {
        for (TestIdentifier identifier : identifiers) {
            if (identifier.isTest()) {
                testIds.add(identifier.getUniqueId());
            }
            collectTests(testPlan, testPlan.getChildren(identifier), testIds);
        }
    }

    private static void collectContainersNamed(TestPlan testPlan, Iterable<TestIdentifier> identifiers,
            String displayName, List<TestIdentifier> matches) {
        for (TestIdentifier identifier : identifiers) {
            if (identifier.isContainer() && displayName.equals(identifier.getDisplayName())) {
                matches.add(identifier);
            }
            collectContainersNamed(testPlan, testPlan.getChildren(identifier), displayName, matches);
        }
    }

    /**
     * Records execution events so that the assertions can mirror the counts the JUnit 4 {@code Result}
     * used to provide. Hook failures are reported by the engine as failures of the containing block, so a
     * "failure" for the purposes of these tests is a failed test or a failed container.
     */
    private static final class RecordingListener implements TestExecutionListener {
        int started;
        int skipped;
        private final List<TestIdentifier> startedTests = new ArrayList<>();
        private final List<TestIdentifier> failedTests = new ArrayList<>();
        private final List<TestExecutionResult> failedTestResults = new ArrayList<>();
        private int failedContainers;

        @Override
        public void executionStarted(TestIdentifier testIdentifier) {
            if (testIdentifier.isTest()) {
                started++;
                startedTests.add(testIdentifier);
            }
        }

        @Override
        public void executionSkipped(TestIdentifier testIdentifier, String reason) {
            if (testIdentifier.isTest()) {
                skipped++;
            }
        }

        @Override
        public void executionFinished(TestIdentifier testIdentifier, TestExecutionResult testExecutionResult) {
            if (testExecutionResult.getStatus() != TestExecutionResult.Status.FAILED) {
                return;
            }
            if (testIdentifier.isTest()) {
                failedTests.add(testIdentifier);
                failedTestResults.add(testExecutionResult);
            } else {
                failedContainers++;
            }
        }

        int failureCount() {
            return failedTests.size() + failedContainers;
        }

        List<TestIdentifier> failedTests() {
            return failedTests;
        }

        Throwable throwableFor(TestIdentifier testIdentifier) {
            int index = failedTests.indexOf(testIdentifier);
            Optional<Throwable> throwable = failedTestResults.get(index).getThrowable();
            return throwable.orElse(null);
        }
    }

    @org.forgerock.cuppa.Test
    public static class PassingTest {
        {
            describe("Cuppa", () -> {
                when("running with CuppaRunner", () -> {
                    it("shows a passing test as passing", TestFunction.identity());
                });
            });
        }
    }

    @org.forgerock.cuppa.Test
    public static class FailingTest {
        {
            describe("Cuppa", () -> {
                when("running with CuppaRunner", () -> {
                    it("shows a failing test as failing", () -> {
                        Assertions.assertThat(true).isFalse();
                    });
                });
            });
        }
    }

    @org.forgerock.cuppa.Test
    public static class ErroringTest {
        {
            describe("Cuppa", () -> {
                when("running with CuppaRunner", () -> {
                    it("erroring test", () -> {
                        throw new RuntimeException("Test is bad");
                    });
                });
            });
        }
    }

    @org.forgerock.cuppa.Test
    public static class PendingTest {
        {
            describe("Cuppa", () -> {
                when("running with CuppaRunner", () -> {
                    it("pending test");
                });
            });
        }
    }

    @org.forgerock.cuppa.Test
    public static class SkippedTest {
        {
            describe("Cuppa", () -> {
                when("running with CuppaRunner", () -> {
                    skip().it("skipped test", TestFunction.identity());
                });
            });
        }
    }

    @org.forgerock.cuppa.Test
    public static class FailingBeforeHookTest {
        {
            describe("Cuppa", () -> {
                when("running with CuppaRunner", () -> {
                    before("failing before hook", () -> {
                        throw new RuntimeException("Before hook is bad");
                    });
                    it("does not run this test", TestFunction.identity());
                });
            });
        }
    }

    @org.forgerock.cuppa.Test
    public static class FailingAfterHookTest {
        {
            describe("Cuppa", () -> {
                when("running with CuppaRunner", () -> {
                    after("failing after hook", () -> {
                        throw new RuntimeException("After hook is bad");
                    });
                    it("shows a passing test as passing", TestFunction.identity());
                });
            });
        }
    }

    @org.forgerock.cuppa.Test
    public static class FailingBeforeEachHookTest {
        {
            describe("Cuppa", () -> {
                when("running with CuppaRunner", () -> {
                    beforeEach("failing before each hook", () -> {
                        throw new RuntimeException("Before each hook is bad");
                    });
                    it("does not run this test", TestFunction.identity());
                });
            });
        }
    }

    @org.forgerock.cuppa.Test
    public static class FailingAfterEachHookTest {
        {
            describe("Cuppa", () -> {
                when("running with CuppaRunner", () -> {
                    afterEach("failing after each hook", () -> {
                        throw new RuntimeException("After each hook is bad");
                    });
                    it("shows a passing test as passing", TestFunction.identity());
                });
            });
        }
    }

    @org.forgerock.cuppa.Test
    public static class DuplicateTests {
        {
            describe("Cuppa", () -> {
                when("running with CuppaRunner", () -> {
                    it("is a duplicate test name", TestFunction.identity());
                });
                when("in another block", () -> {
                    it("is a duplicate test name", TestFunction.identity());
                });
            });
        }
    }

    @org.forgerock.cuppa.Test
    public static class DuplicateTestBlocks {
        {
            describe("Cuppa", () -> {
                when("duplicate test blocks", () -> {
                    it("supports tests in both blocks", TestFunction.identity());
                });
            });
            describe("something else", () -> {
                when("duplicate test blocks", () -> {
                    it("supports tests in both blocks but different names", TestFunction.identity());
                });
            });
        }
    }

    @org.forgerock.cuppa.Test
    public static class TestsAndTestBlocks {
        {
            describe("Cuppa", () -> {
                it("a", TestFunction.identity());
                when("c", () -> {
                    it("d", TestFunction.identity());
                });
                it("b", TestFunction.identity());
            });
        }
    }

    /**
     * Deliberately not annotated with {@link org.forgerock.cuppa.Test}, so the engine should ignore it even though
     * it defines Cuppa tests in an initializer block.
     */
    public static class NotACuppaTest {
        {
            describe("Cuppa", () -> {
                it("should not be discovered", TestFunction.identity());
            });
        }
    }

    /**
     * Annotated only with {@link CuppaTest}, which is meta-annotated with {@link org.forgerock.cuppa.Test}, so the
     * engine should discover it without an explicit {@code @Test}.
     */
    @CuppaTest
    public static class CuppaTestAnnotatedTest {
        {
            describe("Cuppa", () -> {
                it("is discovered via the meta-annotation", TestFunction.identity());
            });
        }
    }

    // The describe/when/it below are on three consecutive lines so the test can assert each node reports its own
    // definition line. Keep these three lines together and update the constant if they move.
    @org.forgerock.cuppa.Test
    public static class SourceLocationTest {
        {
            describe("d", () ->
                    when("w", () ->
                            it("t", TestFunction.identity())));
        }
    }

    @org.forgerock.cuppa.Test
    public static class MultipleTestsForSelection {
        {
            describe("suite", () -> {
                it("first test", TestFunction.identity());
                it("second test", TestFunction.identity());
                it("third test", TestFunction.identity());
            });
        }
    }

    @org.forgerock.cuppa.Test
    public static class MultipleBlocksForSelection {
        {
            describe("suite", () -> {
                when("first block", () -> {
                    it("test in first block", TestFunction.identity());
                });
                when("second block", () -> {
                    it("test in second block", TestFunction.identity());
                });
                when("third block", () -> {
                    it("test in third block", TestFunction.identity());
                });
            });
        }
    }
}
