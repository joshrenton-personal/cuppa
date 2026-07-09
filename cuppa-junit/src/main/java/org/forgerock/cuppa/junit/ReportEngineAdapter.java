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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.forgerock.cuppa.ReporterSupport;
import org.forgerock.cuppa.model.Hook;
import org.forgerock.cuppa.model.Test;
import org.forgerock.cuppa.model.TestBlock;
import org.forgerock.cuppa.reporters.Reporter;
import org.junit.platform.engine.EngineExecutionListener;
import org.junit.platform.engine.TestDescriptor;
import org.junit.platform.engine.TestExecutionResult;

/**
 * A Cuppa {@link Reporter} that adapts Cuppa's reporter events to the JUnit Platform
 * {@link EngineExecutionListener}. This is the JUnit 5 counterpart to {@link ReportJUnitAdapter},
 * which wraps {@code RunNotifier} for the JUnit 4 {@link CuppaRunner}.
 *
 * <p>Unlike the JUnit 4 model, the platform requires events to be fired against the exact
 * {@link TestDescriptor} instances produced during discovery. Descriptors are therefore looked up
 * from the {@link CuppaEngineDescriptor} by their full description, which is the same identifier
 * used to build the descriptor tree.</p>
 */
final class ReportEngineAdapter implements Reporter {

    private final EngineExecutionListener listener;
    private final CuppaEngineDescriptor engineDescriptor;

    /**
     * Records the first hook failure encountered for a block descriptor. JUnit 5 has no concept of
     * a hook descriptor, so a hook failure is reported as a failure of the block that contains it,
     * emitted when the block finishes.
     */
    private final Map<TestDescriptor, Throwable> blockFailures = new HashMap<>();

    /**
     * Constructs a reporter that adapts events to the JUnit Platform.
     *
     * @param listener The JUnit Platform {@link EngineExecutionListener} instance.
     * @param engineDescriptor The root descriptor, used to resolve descriptors for Cuppa tests and blocks.
     */
    ReportEngineAdapter(EngineExecutionListener listener, CuppaEngineDescriptor engineDescriptor) {
        this.listener = listener;
        this.engineDescriptor = engineDescriptor;
    }

    @Override
    public void testBlockStart(TestBlock testBlock, List<TestBlock> parents) {
        TestDescriptor descriptor = engineDescriptor.descriptorFor(
                ReporterSupport.getFullDescription(testBlock, parents));
        if (descriptor != null) {
            listener.executionStarted(descriptor);
        }
    }

    @Override
    public void testBlockEnd(TestBlock testBlock, List<TestBlock> parents) {
        TestDescriptor descriptor = engineDescriptor.descriptorFor(
                ReporterSupport.getFullDescription(testBlock, parents));
        if (descriptor != null) {
            Throwable failure = blockFailures.remove(descriptor);
            listener.executionFinished(descriptor, failure == null
                    ? TestExecutionResult.successful()
                    : TestExecutionResult.failed(failure));
        }
    }

    @Override
    public void testStart(Test test, List<TestBlock> parents) {
        listener.executionStarted(descriptorFor(test, parents));
    }

    @Override
    public void testPass(Test test, List<TestBlock> parents) {
        listener.executionFinished(descriptorFor(test, parents), TestExecutionResult.successful());
    }

    @Override
    public void testFail(Test test, List<TestBlock> parents, Throwable cause) {
        ReporterSupport.filterStackTrace(cause);
        listener.executionFinished(descriptorFor(test, parents), TestExecutionResult.failed(cause));
    }

    @Override
    public void testEnd(Test test, List<TestBlock> parents) {
        // Completion is reported by testPass/testFail so that each started test finishes exactly once.
    }

    @Override
    public void testPending(Test test, List<TestBlock> parents) {
        listener.executionSkipped(descriptorFor(test, parents), "pending");
    }

    @Override
    public void testSkip(Test test, List<TestBlock> parents) {
        listener.executionSkipped(descriptorFor(test, parents), "skipped");
    }

    @Override
    public void blockHookFail(Hook hook, List<TestBlock> parents, Throwable cause) {
        recordBlockFailure(parents, cause);
    }

    @Override
    public void testHookFail(Hook hook, List<TestBlock> hookParents, Test test, List<TestBlock> testParents,
            Throwable cause) {
        recordBlockFailure(hookParents, cause);
    }

    private void recordBlockFailure(List<TestBlock> blocksIncludingSelf, Throwable cause) {
        ReporterSupport.filterStackTrace(cause);
        TestDescriptor descriptor = blockDescriptorFor(blocksIncludingSelf);
        if (descriptor != null) {
            blockFailures.putIfAbsent(descriptor, cause);
        }
    }

    private TestDescriptor descriptorFor(Test test, List<TestBlock> parents) {
        return engineDescriptor.descriptorFor(ReporterSupport.getFullDescription(test, parents));
    }

    /**
     * Resolves the descriptor for the block that owns a hook. The hook's parent list ends with the
     * block that declares the hook, so the block's own full description is derived from that list.
     */
    private TestDescriptor blockDescriptorFor(List<TestBlock> blocksIncludingSelf) {
        TestBlock block = blocksIncludingSelf.get(blocksIncludingSelf.size() - 1);
        List<TestBlock> parents = blocksIncludingSelf.subList(0, blocksIncludingSelf.size() - 1);
        return engineDescriptor.descriptorFor(ReporterSupport.getFullDescription(block, parents));
    }
}
