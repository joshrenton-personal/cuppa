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

import static java.util.Collections.singletonList;
import static java.util.stream.Collectors.toList;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.Stream;

import org.forgerock.cuppa.ReporterSupport;
import org.forgerock.cuppa.Runner;
import org.forgerock.cuppa.model.Behaviour;
import org.forgerock.cuppa.model.Options;
import org.forgerock.cuppa.model.SourceLocationOption;
import org.forgerock.cuppa.model.Test;
import org.forgerock.cuppa.model.TestBlock;
import org.junit.platform.commons.support.AnnotationSupport;
import org.junit.platform.engine.EngineDiscoveryRequest;
import org.junit.platform.engine.EngineExecutionListener;
import org.junit.platform.engine.ExecutionRequest;
import org.junit.platform.engine.TestDescriptor;
import org.junit.platform.engine.TestEngine;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.UniqueId;
import org.junit.platform.engine.discovery.ClassSelector;
import org.junit.platform.engine.discovery.UniqueIdSelector;

/**
 * A JUnit Platform {@link TestEngine} for running Cuppa tests. This is the JUnit 5 counterpart to
 * the JUnit 4 {@link CuppaRunner}, which remains available for use with {@code @RunWith}:
 * {@link #discover} builds the {@link TestDescriptor} tree (the equivalent of the runner's
 * {@code getDescription()}) and {@link #execute} runs the tests, notifying the platform via an
 * {@link EngineExecutionListener} (the equivalent of the runner's {@code run(RunNotifier)}).
 */
public final class CuppaTestEngine implements TestEngine {

    /**
     * The unique identifier of this test engine.
     */
    public static final String ENGINE_ID = "cuppa";

    private static final String SEGMENT_CLASS = "class";
    private static final String SEGMENT_BLOCK = "block";
    private static final String SEGMENT_TEST = "test";

    @Override
    public String getId() {
        return ENGINE_ID;
    }

    @Override
    public TestDescriptor discover(EngineDiscoveryRequest request, UniqueId uniqueId) {
        CuppaEngineDescriptor engineDescriptor = new CuppaEngineDescriptor(uniqueId);

        List<Class<?>> classClasses = request.getSelectorsByType(ClassSelector.class).stream()
                .map(ClassSelector::getJavaClass)
                .filter(CuppaTestEngine::isCuppaTestClass)
                .collect(toList());

        Optional<UniqueId> selectedUniqueId = request.getSelectorsByType(UniqueIdSelector.class).stream()
                .map(UniqueIdSelector::getUniqueId)
                .filter(id -> id.hasPrefix(uniqueId))
                .findFirst();

        List<Class<?>> testClasses;
        if (selectedUniqueId.isPresent()) {
            Class<?> selectedClass = classFromUniqueId(selectedUniqueId.get());
            testClasses = selectedClass != null ? Collections.singletonList(selectedClass) : classClasses;
        } else {
            testClasses = classClasses;
        }

        Runner runner = new Runner();
        TestBlock rootBlock = runner.defineTests(testClasses);

        if (selectedUniqueId.isPresent()) {
            rootBlock = markSelectedOnly(rootBlock, selectedUniqueId.get());
        }

        engineDescriptor.setRunner(runner);
        engineDescriptor.setRootBlock(rootBlock);

        TestBlock finalRootBlock = rootBlock;
        finalRootBlock.testBlocks.forEach(block ->
                addTestBlock(engineDescriptor, engineDescriptor, block, singletonList(finalRootBlock)));

        if (selectedUniqueId.isPresent()) {
            pruneToSelected(engineDescriptor, selectedUniqueId.get());
        }

        return engineDescriptor;
    }

    /**
     * Extracts the test class from a {@code [class:...]} segment in the given unique ID.
     */
    private static Class<?> classFromUniqueId(UniqueId id) {
        return id.getSegments().stream()
                .filter(s -> SEGMENT_CLASS.equals(s.getType()))
                .findFirst()
                .map(s -> {
                    try {
                        return Class.forName(s.getValue());
                    } catch (ClassNotFoundException e) {
                        return null;
                    }
                })
                .orElse(null);
    }

    /**
     * Walks the root block tree and sets the matching test or block to {@link Behaviour#ONLY} so
     * that Cuppa's built-in {@code OnlyTestBlockFilter} runs only that subtree.
     */
    private static TestBlock markSelectedOnly(TestBlock rootBlock, UniqueId selectedId) {
        List<UniqueId.Segment> segments = selectedId.getSegments();
        String selectedType = segments.get(segments.size() - 1).getType();
        String selectedValue = segments.get(segments.size() - 1).getValue();

        List<TestBlock> newTopLevel = new ArrayList<>();
        for (TestBlock topBlock : rootBlock.testBlocks) {
            newTopLevel.add(markOnlyInBlock(topBlock, singletonList(rootBlock), selectedType, selectedValue));
        }
        return rootBlock.toBuilder().setTestBlocks(newTopLevel).build();
    }

    private static TestBlock markOnlyInBlock(TestBlock block, List<TestBlock> parents,
            String selectedType, String selectedValue) {
        String fullDesc = ReporterSupport.getFullDescription(block, parents);

        if (SEGMENT_BLOCK.equals(selectedType) && fullDesc.equals(selectedValue)) {
            return block.toBuilder().setBehaviour(Behaviour.ONLY).build();
        }

        List<Test> newTests = new ArrayList<>();
        for (Test test : block.tests) {
            String testFull = ReporterSupport.getFullDescription(test, appendBlock(parents, block));
            if (SEGMENT_TEST.equals(selectedType) && testFull.equals(selectedValue)) {
                newTests.add(test.toBuilder().setBehaviour(Behaviour.ONLY).build());
            } else {
                newTests.add(test);
            }
        }

        List<TestBlock> newChildren = new ArrayList<>();
        for (TestBlock child : block.testBlocks) {
            newChildren.add(markOnlyInBlock(child, appendBlock(parents, block), selectedType, selectedValue));
        }

        return block.toBuilder().setTests(newTests).setTestBlocks(newChildren).build();
    }

    private static List<TestBlock> appendBlock(List<TestBlock> parents, TestBlock block) {
        List<TestBlock> result = new ArrayList<>(parents);
        result.add(block);
        return result;
    }

    /**
     * Removes descriptors from the engine tree that are not the selected node or its ancestors/descendants.
     */
    private static void pruneToSelected(CuppaEngineDescriptor engineDescriptor, UniqueId selectedId) {
        new ArrayList<>(engineDescriptor.getChildren()).forEach(child ->
                pruneDescriptor(child, selectedId));
    }

    private static void pruneDescriptor(TestDescriptor descriptor, UniqueId selectedId) {
        UniqueId id = descriptor.getUniqueId();
        boolean isAncestor = selectedId.hasPrefix(id);
        boolean isSelected = id.equals(selectedId);
        boolean isDescendant = id.hasPrefix(selectedId);

        if (!isAncestor && !isSelected && !isDescendant) {
            descriptor.removeFromHierarchy();
            return;
        }
        new ArrayList<>(descriptor.getChildren()).forEach(child -> pruneDescriptor(child, selectedId));
    }

    /**
     * Only classes annotated with {@link org.forgerock.cuppa.Test} define Cuppa tests. Filtering here means the
     * engine ignores any other selected classes (for example when a build tool selects every class on the test
     * classpath), so it coexists with other engines and never attempts to instantiate a non-Cuppa class.
     *
     * <p>{@link AnnotationSupport#isAnnotated} is used rather than {@link Class#isAnnotationPresent} so that
     * meta-annotated markers such as {@link CuppaTest} (which is itself annotated with {@code @Test}) are also
     * matched.</p>
     */
    private static boolean isCuppaTestClass(Class<?> testClass) {
        return AnnotationSupport.isAnnotated(testClass, org.forgerock.cuppa.Test.class);
    }

    private void addTestBlock(CuppaEngineDescriptor engineDescriptor, TestDescriptor parent,
            TestBlock testBlock, List<TestBlock> parents) {
        String fullDescription = ReporterSupport.getFullDescription(testBlock, parents);
        // Top-level blocks (direct children of the engine) get a [class:...] segment so that a
        // UniqueIdSelector targeting a nested block or test can be resolved back to the class name.
        UniqueId blockUniqueId = parent instanceof CuppaEngineDescriptor
                ? parent.getUniqueId()
                        .append(SEGMENT_CLASS, testBlock.testClass.getName())
                        .append(SEGMENT_BLOCK, fullDescription)
                : parent.getUniqueId().append(SEGMENT_BLOCK, fullDescription);
        CuppaTestBlockDescriptor blockDescriptor = new CuppaTestBlockDescriptor(
                blockUniqueId,
                ReporterSupport.getDescription(testBlock), testBlock.testClass, lineNumber(testBlock.options));
        parent.addChild(blockDescriptor);
        engineDescriptor.registerDescriptor(fullDescription, blockDescriptor);

        List<TestBlock> newParents = Stream.concat(parents.stream(), Stream.of(testBlock)).collect(toList());
        for (Test test : testBlock.tests) {
            String testFullDescription = ReporterSupport.getFullDescription(test, newParents);
            CuppaTestDescriptor testDescriptor = new CuppaTestDescriptor(
                    blockDescriptor.getUniqueId().append(SEGMENT_TEST, testFullDescription),
                    test.description, test.testClass, lineNumber(test.options));
            blockDescriptor.addChild(testDescriptor);
            engineDescriptor.registerDescriptor(testFullDescription, testDescriptor);
        }
        for (TestBlock nestedBlock : testBlock.testBlocks) {
            addTestBlock(engineDescriptor, blockDescriptor, nestedBlock, newParents);
        }
    }

    private static OptionalInt lineNumber(Options options) {
        return options.get(SourceLocationOption.class)
                .map(OptionalInt::of)
                .orElseGet(OptionalInt::empty);
    }

    @Override
    public void execute(ExecutionRequest request) {
        CuppaEngineDescriptor engineDescriptor = (CuppaEngineDescriptor) request.getRootTestDescriptor();
        EngineExecutionListener listener = request.getEngineExecutionListener();

        listener.executionStarted(engineDescriptor);
        engineDescriptor.getRunner().run(engineDescriptor.getRootBlock(),
                new ReportEngineAdapter(listener, engineDescriptor));
        listener.executionFinished(engineDescriptor, TestExecutionResult.successful());
    }
}
