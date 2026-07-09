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

import org.junit.platform.engine.TestSource;
import org.junit.platform.engine.support.descriptor.ClassSource;
import org.junit.platform.engine.support.descriptor.FilePosition;

/**
 * Builds JUnit Platform {@link TestSource}s for Cuppa tests and test blocks.
 */
final class TestSources {

    private TestSources() {
    }

    /**
     * Creates a {@link ClassSource} for the given test class, including the line number of the {@code describe},
     * {@code when} or {@code it} if one is known. When the line number is present, IDEs can navigate directly to the
     * definition site rather than to the top of the class.
     *
     * @param testClass The class the test or block was defined in. May be {@code null}.
     * @param lineNumber The line number of the definition site, if known.
     * @return A class source, or {@code null} if {@code testClass} is {@code null}.
     */
    static TestSource classSource(Class<?> testClass, OptionalInt lineNumber) {
        if (testClass == null) {
            return null;
        }
        return lineNumber.isPresent()
                ? ClassSource.from(testClass, FilePosition.from(lineNumber.getAsInt()))
                : ClassSource.from(testClass);
    }
}
