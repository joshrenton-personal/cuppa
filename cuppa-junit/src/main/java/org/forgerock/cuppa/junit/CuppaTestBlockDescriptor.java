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

import java.util.OptionalInt;

import org.junit.platform.engine.TestDescriptor;
import org.junit.platform.engine.UniqueId;
import org.junit.platform.engine.support.descriptor.AbstractTestDescriptor;

/**
 * A {@link TestDescriptor} for a Cuppa test block (a {@code describe} or {@code when}). Test blocks
 * are containers: they group tests and nested blocks but are not themselves executable.
 */
final class CuppaTestBlockDescriptor extends AbstractTestDescriptor {

    CuppaTestBlockDescriptor(UniqueId uniqueId, String displayName, Class<?> testClass, OptionalInt lineNumber) {
        super(uniqueId, displayName, TestSources.classSource(testClass, lineNumber));
    }

    @Override
    public Type getType() {
        return Type.CONTAINER;
    }
}
