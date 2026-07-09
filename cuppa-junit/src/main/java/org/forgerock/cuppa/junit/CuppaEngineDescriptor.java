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
import java.util.Map;

import org.forgerock.cuppa.Runner;
import org.forgerock.cuppa.model.TestBlock;
import org.junit.platform.engine.TestDescriptor;
import org.junit.platform.engine.UniqueId;
import org.junit.platform.engine.support.descriptor.EngineDescriptor;

/**
 * The root {@link TestDescriptor} for a Cuppa test run. In addition to holding the discovered
 * descriptor tree, it carries the Cuppa {@link Runner} and root {@link TestBlock} produced during
 * discovery so that {@link CuppaTestEngine#execute} can reuse them, and a lookup from a test's full
 * description to its descriptor so that {@link ReportEngineAdapter} can correlate Cuppa reporter
 * events back to the exact descriptor instances in this tree.
 */
final class CuppaEngineDescriptor extends EngineDescriptor {

    private final Map<String, TestDescriptor> descriptorsByFullDescription = new HashMap<>();
    private Runner runner;
    private TestBlock rootBlock;

    CuppaEngineDescriptor(UniqueId uniqueId) {
        super(uniqueId, "Cuppa");
    }

    void registerDescriptor(String fullDescription, TestDescriptor descriptor) {
        descriptorsByFullDescription.put(fullDescription, descriptor);
    }

    TestDescriptor descriptorFor(String fullDescription) {
        return descriptorsByFullDescription.get(fullDescription);
    }

    void setRunner(Runner runner) {
        this.runner = runner;
    }

    Runner getRunner() {
        return runner;
    }

    void setRootBlock(TestBlock rootBlock) {
        this.rootBlock = rootBlock;
    }

    TestBlock getRootBlock() {
        return rootBlock;
    }
}
